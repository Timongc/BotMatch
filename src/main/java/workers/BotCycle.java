package workers;

import config.OneTick;
import entity.Bot;
import entity.Decision;
import entity.MatchRequest;
import entity.MatchRequestStatus;

import java.util.List;
import java.util.Objects;
import java.util.concurrent.ThreadLocalRandom;

import static workers.LabelTextModification.*;

/**
 * Life of one bot. Bot does exactly one step per app-tick; time doesn't go further until every bot finished
 * its step (see TimerThread), so while bot waits for AI response time is frozen.
 * All visible changes go through addLastAction/addLastNotification, which block while user stopped time.
 */
public class BotCycle {

    // accepting request changes state of two bots, only one match can be created at a time
    private static final Object matchLock = new Object();

    public static void cycle(Bot bot) {
        long lastTick = -1;
        try {
            while (!Thread.currentThread().isInterrupted()) {
                lastTick = TimerThread.awaitNextTick(lastTick);

                try {
                    step(bot);
                } catch (RuntimeException e) {
                    // f.e. AI api error: step is repeated next tick, time must not get stuck
                    System.out.println(bot.getName() + " step failed: " + e);
                    addLastAction(bot, "something went wrong: " + shortErrorText(e) + " - will try again");
                } finally {
                    TimerThread.finishStep(bot);
                }

                if (bot.isDating) {
                    // finished state: nothing happens with bot after that
                    addLastAction(bot, "dating " + (bot.matchedBot == null ? "" : bot.matchedBot.getName()));
                    break;
                }
            }
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            System.out.println("Thread " + Thread.currentThread().getName() + " for bot cycle stopped");
        } finally {
            TimerThread.unregisterBot(bot);
        }
    }

    // f.e. "OpenAI API key is not set (OPENAI_API_KEY), see README.md"
    private static String shortErrorText(RuntimeException e) {
        String text = e.getMessage() == null ? e.getClass().getSimpleName() : e.getMessage().replaceAll("\\R+", " ");
        return text.length() > 120 ? text.substring(0, 120) + "..." : text;
    }

    private static void step(Bot bot) throws InterruptedException {
        if (bot.isDating) {
            return;
        }

        if (bot.foundMatch) {
            chattingWithAnotherBotCommand(bot);
            return;
        }

        decayIdealCandidateEloThroughTime(bot);

        String currentTime = TimerThread.getTime();
        List<String> actionInterval = TimerThread.findTimeInIntervals(currentTime, bot.timetable.keySet());

        if (actionInterval.isEmpty()) {
            String lastAction = History.lastActionText(bot);
            if (!Objects.equals(lastAction, "++ nothing in diary")) {
                addLastAction(bot, Objects.equals(lastAction, "nothing in diary")
                        ? "++ nothing in diary"
                        : "nothing in diary");
            }
            return;
        }

        String commandName = bot.timetable.get(actionInterval);
        if (commandName.equals("checking dating program")) {
            checkingDatingProgramCommand(bot);
        } else {
            System.out.println("Unknown command: " + commandName);
        }
    }

    // ideal candidate elo falls for every app-minute that passed since bot checked time last
    private static void decayIdealCandidateEloThroughTime(Bot bot) {
        long now = TimerThread.getAppMinutes();
        if (bot.lastSeenAppMinutes >= 0 && now > bot.lastSeenAppMinutes) {
            bot.decayIdealCandidateElo((int) (now - bot.lastSeenAppMinutes));
        }
        bot.lastSeenAppMinutes = now;
    }

    /**
     * Every time bot is in dating program it checks notifications first: someone could already be interested in it.
     * Only if no chat started, bot looks for a candidate and sends match-request.
     */
    private static void checkingDatingProgramCommand(Bot bot) throws InterruptedException {
        checkingReceivedRequestsCommand(bot);

        if (!bot.foundMatch) {
            sendingMatchRequestCommand(bot);
        }
    }

    private static void sendingMatchRequestCommand(Bot bot) throws InterruptedException {
        List<Bot> bots = DatingProgram.bots;
        int candidateIndex = bot.findCandidate(bots);

        if (candidateIndex == -1) {
            addLastAction(bot, "no available candidates");
            return;
        }
        Bot botCandidate = bots.get(candidateIndex);

        addLastAction(bot, "analyzing candidates");
        TimerThread.sleep(OneTick.TICK_MILLISECONDS);

        addLastAction(bot, String.format("%s (looking for elo >= %d) is analyzing %s",
                bot,
                bot.getIdealCandidateElo(),
                botCandidate));
        TimerThread.sleep(OneTick.TICK_MILLISECONDS);

        if (!bot.analyzeBeautyWhetherSendRequest(botCandidate)) {
            Bot.updateElo(bot, botCandidate, false);
            addLastAction(bot, String.format("%s don't like sending match-request to %s", bot, botCandidate));
            return;
        }

        Bot.updateElo(bot, botCandidate, true);
        MatchRequest request = bot.sendRequest(botCandidate);
        addLastAction(bot, String.format("%s sent match-request to %s", bot, botCandidate));
        TimerThread.sleep(300);

        // chat history itself is created only when request is accepted (bot can send several requests)
        String instructions = Bot.aiApiInstructions(bot, botCandidate);
        String messageForAi = String.format(
                "You saw %s's profile and want to talk with them. Write your first message to start the chat.",
                botCandidate.getName());

        addLastAction(bot, "waiting for ai api response with message:");
        TimerThread.sleep(100);
        addLastAction(bot, String.format("Your personality: %s.",
                bot.getSummaryPersonality().replaceAll("\\R+", " ")));
        TimerThread.sleep(200);
        addLastAction(bot, String.format("Person's personality: %s",
                botCandidate.getSummaryPersonality().replaceAll("\\R+", " ")));

        String pickupLine = bot.generateResponseToTheText(instructions, messageForAi).getFirst();
        // response is used only when time is activated (user could stop time while waiting)
        TimerThread.checkpoint();

        // request is visible for candidate only when its first message is ready
        request.firstMessage = pickupLine;
        request.sentAtAppMinutes = TimerThread.getAppMinutes();
        botCandidate.addRequest(request);

        addLastAction(bot, String.format("%s texted %s with message: %s", bot, botCandidate, pickupLine));
        addLastNotification(botCandidate, String.format("%s texted you with message: %s", bot, pickupLine));

        TimerThread.sleep(OneTick.TICK_MILLISECONDS);
    }

    private static void checkingReceivedRequestsCommand(Bot bot) throws InterruptedException {

        addLastAction(bot, "checking notifications");

        if (bot.getReceivedRequestsWithSentStatus().isEmpty()) {
            addLastAction(bot, "no new match-requests");
            return;
        }
        TimerThread.sleep(300);

        for (MatchRequest request : bot.getReceivedRequestsWithSentStatus()) {
            if (!bot.isAvailableFor(request.sender)) {
                // sender is blocked or already dating
                request.requestStatus = MatchRequestStatus.INVALID;
                continue;
            }
            if (!bot.acceptedBeautyOfCandidate(request.sender)) {
                Bot.updateElo(bot, request.sender, false);
                request.requestStatus = MatchRequestStatus.REJECTED;
                addLastAction(bot, String.format("%s rejected match-request from %s",
                        request.recipient, request.sender));
                TimerThread.sleep(OneTick.TICK_MILLISECONDS);
                continue;
            }

            if (!startChat(request)) {
                if (bot.foundMatch) {
                    // bot itself was matched meanwhile (its own request was accepted), request waits
                    break;
                }
                request.requestStatus = MatchRequestStatus.INVALID;
                addLastAction(bot, String.format("%s is busy now, match-request is invalid", request.sender));
                continue;
            }
            Bot.updateElo(bot, request.sender, true);
            ChatLog.startChat(request.sender, request.recipient, request.sentAtAppMinutes, request.firstMessage);
            addLastAction(bot, String.format("%s accepted match-request from %s", request.recipient, request.sender));
            addLastNotification(request.sender, String.format("%s accepted your match-request", request.recipient));

            TimerThread.sleep(OneTick.TICK_MILLISECONDS);
            // bot is chatting now, other requests wait until chat is finished
            break;
        }
    }

    /**
     * Creates chat between sender and recipient of accepted request.
     * Returns false if one of the bots is already in another chat (or dating), then request is invalid.
     */
    private static boolean startChat(MatchRequest request) {
        Bot sender = request.sender;
        Bot recipient = request.recipient;
        long tick = TimerThread.getCurrentTick();

        synchronized (matchLock) {
            if (sender.foundMatch || recipient.foundMatch
                    || !recipient.isAvailableFor(sender)) {
                return false;
            }

            request.requestStatus = MatchRequestStatus.ACCEPTED;

            int messagesLimit = ThreadLocalRandom.current()
                    .nextInt(Bot.minMessagesForOneBot, Bot.maxMessagesForOneBot + 1);

            sender.addInitialChatHistory(recipient);
            sender.chatHistory.add(List.of(sender.getName(), request.firstMessage));
            recipient.addInitialChatHistory(sender);
            recipient.chatHistory.add(List.of(sender.getName(), request.firstMessage));

            sender.matchedBot = recipient;
            recipient.matchedBot = sender;
            sender.messagesLimit = messagesLimit;
            recipient.messagesLimit = messagesLimit;
            sender.chatDecision = null;
            recipient.chatDecision = null;
            sender.resetIdealCandidateElo();
            recipient.resetIdealCandidateElo();

            // first message (pickup line) was already written by sender, recipient answers next tick
            sender.wroteMessages = 1;
            recipient.wroteMessages = 0;
            sender.turnToTextOverRead.set(false);
            recipient.turnReceivedAtTick = tick;
            recipient.turnToTextOverRead.set(true);

            // set last: bot cycles start chatting when they see it
            sender.foundMatch = true;
            recipient.foundMatch = true;
        }
        return true;
    }

    private static void sendMessageInChat(Bot bot) throws InterruptedException {
        Bot partner = bot.matchedBot;

        addLastAction(bot, "writing message to " + partner);
        TimerThread.sleep(OneTick.TICK_MILLISECONDS);
        addLastAction(bot, "waiting for ai api response");

        String task = String.format("Write your next message to %s.", partner.getName());
        if (bot.wroteMessages + 1 >= bot.messagesLimit) {
            task += " It is your last message in this chat.";
        }

        String nextPhrase = bot.generateResponseToTheText(bot.chatInstructionsForAi(), bot.chatPromptForAi(task)).getFirst();
        TimerThread.checkpoint();

        bot.chatHistory.add(List.of(bot.getName(), nextPhrase));
        partner.chatHistory.add(List.of(bot.getName(), nextPhrase));
        addLastAction(bot, "sent " + nextPhrase);
        addLastNotification(partner, bot.getName() + ": " + nextPhrase);
        ChatLog.addMessage(bot, partner, nextPhrase);

        bot.wroteMessages++;
        passTurn(bot, partner);
    }

    private static void readMessageInChat(Bot bot) {
        Bot partner = bot.matchedBot;
        if (partner == null) {
            return;
        }
        String waitingText = "waiting for message from " + partner.getName();

        if (!Objects.equals(History.lastActionText(bot), waitingText)) {
            addLastAction(bot, waitingText);
        }
    }

    // turn goes to partner: set own turn first, partner starts acting only after that (next tick)
    private static void passTurn(Bot bot, Bot partner) {
        bot.turnToTextOverRead.set(false);
        partner.turnReceivedAtTick = TimerThread.getCurrentTick();
        partner.turnToTextOverRead.set(true);
    }

    /**
     * Both bots wrote all their messages. Bot decides whether it wants to date partner.
     * The bot that decides second finishes the chat for both.
     * Turns make it safe: only one bot of chat acts at a time.
     */
    private static void decideAfterChat(Bot bot) throws InterruptedException {
        Bot partner = bot.matchedBot;

        if (bot.chatDecision == null) {
            addLastAction(bot, "thinking about dating " + partner);

            String task = String.format("""
                    The chat is over. Decide as %1$s, based on your personality, %2$s's profile and how the chat went.
                    Answer ACCEPT if you want to start dating %2$s, or REJECT if you want to stop talking.""",
                    bot.getName(),
                    partner.getName());

            Decision decision = bot.generateAcceptance(bot.chatInstructionsForAi(), bot.chatPromptForAi(task));
            TimerThread.checkpoint();
            bot.chatDecision = decision;

            addLastAction(bot, decision == Decision.ACCEPT
                    ? "wants to date " + partner.getName()
                    : "doesn't want to talk with " + partner.getName() + " anymore");
            ChatLog.addEvent(bot, partner, decision == Decision.ACCEPT
                    ? bot.getName() + " wants to date " + partner.getName()
                    : bot.getName() + " wants to stop talking");
        }

        if (partner.chatDecision == null) {
            passTurn(bot, partner);
            return;
        }

        finishChat(bot, partner);
    }

    private static void finishChat(Bot bot, Bot partner) {
        if (bot.chatDecision == Decision.ACCEPT && partner.chatDecision == Decision.ACCEPT) {
            addLastNotification(bot, "started dating " + partner.getName());
            addLastNotification(partner, "started dating " + bot.getName());
            ChatLog.addEvent(bot, partner, "❤ " + bot.getName() + " and " + partner.getName() + " started dating");
            // finished state: bot cycles of both bots stop
            bot.isDating = true;
            partner.isDating = true;
            System.out.println(bot.getName() + " and " + partner.getName() + " are dating now");
        }
        else {
            bot.blockedBots.add(partner);
            partner.blockedBots.add(bot);

            addLastNotification(bot, "stopped talking with " + partner.getName() + " (blocked)");
            addLastNotification(partner, "stopped talking with " + bot.getName() + " (blocked)");
            ChatLog.addEvent(bot, partner, bot.getName() + " and " + partner.getName() + " stopped talking and blocked each other");

            bot.resetChat();
            partner.resetChat();
            // set last: bots return to dating program
            bot.foundMatch = false;
            partner.foundMatch = false;
            System.out.println(bot.getName() + " and " + partner.getName() + " stopped talking");
        }
    }

    private static void chattingWithAnotherBotCommand(Bot bot) throws InterruptedException {
        Bot partner = bot.matchedBot;
        if (partner == null) {
            return;
        }
        // own turn, received not in this tick
        if (!bot.turnToTextOverRead.get() || bot.turnReceivedAtTick >= TimerThread.getCurrentTick()) {
            readMessageInChat(bot);
            return;
        }

        if (bot.wroteMessages < bot.messagesLimit) {
            sendMessageInChat(bot);
        }
        else if (partner.wroteMessages >= partner.messagesLimit) {
            decideAfterChat(bot);
        }
        else {
            // bot wrote all messages, but partner didn't
            passTurn(bot, partner);
        }
    }
}
