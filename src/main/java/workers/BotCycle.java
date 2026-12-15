package workers;

import config.OneTick;
import entity.Bot;
import entity.Decision;
import entity.MatchRequest;
import entity.MatchRequestStatus;
import javafx.application.Platform;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.concurrent.ThreadLocalRandom;

import static entity.Bot.*;
import static workers.LabelTextModification.*;
import static workers.TimerThread.isTimeActivated;

public class BotCycle {

    // accepting request changes state of two bots, only one match can be created at a time
    private static final Object matchLock = new Object();

    public static void cycle(Bot bot) {
        try {
            while (!Thread.currentThread().isInterrupted()) {
                Thread.sleep(OneTick.TICK_MILLISECONDS);

                if (bot.isDating) {
                    Platform.runLater(() -> addLastAction(bot, "dating"));
                    break;
                }

                if (bot.foundMatch) {
                    chattingWithAnotherBotCommand(bot);
                    continue;
                }

                String currentTime = TimerThread.getTime();
                decayIdealCandidateEloThroughTime(bot, currentTime);
                List<String> actionInterval = TimerThread.findTimeInIntervals(currentTime, bot.timetable.keySet());

                if (actionInterval.isEmpty()) {
                    System.out.println(bot.toString() + "nothing in diary");
                    Platform.runLater(() -> {
                        if (!Objects.equals(
                                texts.get(Bot.getGeneratedHashForIndexedActionLabel(bot.getName(), 0)).getText(),
                                "++ nothing in diary")) {
                            if (Objects.equals(
                                    texts.get(Bot.getGeneratedHashForIndexedActionLabel(bot.getName(), 0)).getText(),
                                    "nothing in diary")) {
                                addLastAction(bot, "++ nothing in diary");
                            }
                            else {
                                addLastAction(bot, "nothing in diary");
                            }
                        }
                    });

                    continue;
                }

                Runnable taskToExecute = taskFromString(bot, bot.timetable.get(actionInterval));

                if (isTimeActivated.get()) {
                    taskToExecute.run();
                } else {
                    System.out.println("task won't be executed. Task's name: " + bot.timetable.get(actionInterval));
                }

            }
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            System.out.println("Thread " + Thread.currentThread().getName() + " for bot cycle stopped");
        }
    }

    // ideal candidate elo falls for every app-minute that passed since bot checked time last
    private static void decayIdealCandidateEloThroughTime(Bot bot, String currentTime) {
        if (currentTime == null || currentTime.equals(bot.lastSeenTime)) {
            return;
        }
        if (bot.lastSeenTime != null) {
            int minutesPassed = Math.floorMod(
                    TimerThread.convertStringTimeToMinutes(currentTime)
                            - TimerThread.convertStringTimeToMinutes(bot.lastSeenTime),
                    24 * 60);
            bot.decayIdealCandidateElo(minutesPassed);
        }
        bot.lastSeenTime = currentTime;
    }

    private static Runnable taskFromString(Bot bot, String commandName) {
        if (commandName.equals("checking dating program")) {
            return () -> checkingDatingProgramCommand(bot);
        }
        return () -> System.out.println("Unknown command");
    }

    private static void checkingDatingProgramCommand(Bot bot) {
        if (bot.sendingRequestOverChecking) {
            sendingMatchRequestCommand(bot);
        }
        else {
            checkingReceivedRequestsCommand(bot);
        }
    }

    private static void sendingMatchRequestCommand(Bot bot) {
        List<Bot> bots = DatingProgram.bots;
        Bot botCandidate;
        int candidateIndex = bot.findCandidate(bots);
        bot.sendingRequestOverChecking = false;

        if (candidateIndex == -1) {
            Platform.runLater(() -> addLastAction(bot, "no available candidates"));
            return;
        }
        botCandidate = bots.get(candidateIndex);

        Platform.runLater(() -> addLastAction(bot, "analyzing candidates"));

        try {
            TimerThread.stopTimer();

            Thread.sleep(OneTick.TICK_MILLISECONDS);

            Platform.runLater(() -> addLastAction(bot, String.format("%s (looking for elo >= %d) is analyzing %s %n",
                    bot.toString(),
                    bot.getIdealCandidateElo(),
                    botCandidate.toString())));

            Thread.sleep(OneTick.TICK_MILLISECONDS);

            if (bot.analyzeBeautyWhetherSendRequest(botCandidate)) {
                Bot.updateElo(bot, botCandidate, true);
                MatchRequest request = bot.sendRequest(botCandidate);
                Platform.runLater(() -> addLastAction(bot, String.format("%s sent match-request to %s",
                        bot.toString(),
                        botCandidate.toString())));

                Thread.sleep(300);

                System.out.println("initial chat is almost ready");

                // chat history itself is created only when request is accepted (bot can send several requests)
                String initialChat = Bot.initialChatText(bot.getSummaryPersonality(),
                        botCandidate.getSummaryPersonality());
                System.out.println("initial chat is ready");
                System.out.println("initial chat: " + initialChat);

                String messageForAi = initialChat
                        + System.lineSeparator()
                        + "You found someone you would like to talk with - write first message.";

                Platform.runLater(() -> addLastAction(bot, "waiting for ai api response with message:"));
                Thread.sleep(100);
                Platform.runLater(() -> addLastAction(bot, String.format("Your personality: %s.",
                                bot.getSummaryPersonality().replaceAll("\\R+", " "))));
                Thread.sleep(200);
                Platform.runLater(() -> addLastAction(bot, String.format("Person's personality: %s",
                        botCandidate.getSummaryPersonality().replaceAll("\\R+", " "))));

                String pickupLine = bot.generateResponseToTheText(messageForAi).getFirst();

                // request is visible for candidate only when its first message is ready
                request.firstMessage = pickupLine;
                botCandidate.addRequest(request);

                Platform.runLater(() ->
                        addLastAction(bot,
                                String.format("%s texted %s with message: %s %n",
                                        bot.toString(),
                                        botCandidate.toString(),
                                        pickupLine)));
                Platform.runLater(() ->
                        addLastNotification(botCandidate,
                                String.format("%s texted you with message: %s %n",
                                        bot.toString(),
                                        pickupLine)));
            } else {
                Bot.updateElo(bot, botCandidate, false);
                Platform.runLater(() -> addLastAction(bot, String.format("%s don't like sending match-request to %s %n",
                        bot.toString(),
                        botCandidate.toString())));
            }

            Thread.sleep(5000);

        } catch (InterruptedException e) {
            System.out.println("Something interrupted sending/analyzing_send requests");
            Platform.runLater(() -> addLastAction(bot, "was interrupted sending/analyzing_send requests"));
        } finally {
            TimerThread.reactivateTimer();
        }
    }

    private static void checkingReceivedRequestsCommand(Bot bot) {

        Platform.runLater(() -> addLastNotification(bot, "checking notifications"));
        bot.sendingRequestOverChecking = true;

        if (!bot.getReceivedRequestsWithSentStatus().isEmpty()) {

            TimerThread.stopTimer();

            try {
                Thread.sleep(300);
            } catch (InterruptedException e) {
                System.out.println("interrupted somehow");
            }

            for (MatchRequest request : bot.getReceivedRequestsWithSentStatus()) {

                try {
                    if (!bot.isAvailableFor(request.sender)) {
                        // sender is blocked or already dating
                        request.requestStatus = MatchRequestStatus.INVALID;
                        continue;
                    }
                    if (bot.acceptedBeautyOfCandidate(request.sender)) {
                        if (!startChat(request)) {
                            if (bot.foundMatch) {
                                // bot itself was matched meanwhile (its own request was accepted), request waits
                                break;
                            }
                            request.requestStatus = MatchRequestStatus.INVALID;
                            Platform.runLater(() -> addLastAction(bot,
                                    String.format("%s is busy now, match-request is invalid %n",
                                            request.sender.toString())));
                            continue;
                        }
                        Bot.updateElo(bot, request.sender, true);
                        Platform.runLater(() -> addLastAction(bot,
                                String.format("%s accepted match-request from %s %n",
                                request.recipient.toString(),
                                request.sender.toString())));
                        Platform.runLater(() -> addLastNotification(request.sender,
                                String.format("%s accepted your match-request %n",
                                        request.recipient.toString())));

                        Thread.sleep(OneTick.TICK_MILLISECONDS);
                        // bot is chatting now, other requests wait until chat is finished
                        break;
                    }
                    else {
                        Bot.updateElo(bot, request.sender, false);
                        request.requestStatus = MatchRequestStatus.REJECTED;
                        Platform.runLater(() -> addLastAction(bot,
                                String.format("%s rejected match-request from %s %n",
                                request.recipient.toString(),
                                request.sender.toString())));

                        Thread.sleep(OneTick.TICK_MILLISECONDS);
                    }
                } catch (InterruptedException e) {
                    System.out.println("Something interrupted checking new requests");
                    Platform.runLater(() -> addLastAction(bot, "was interrupted checking requests"));
                }
            }

            TimerThread.reactivateTimer();
        }
    }

    /**
     * Creates chat between sender and recipient of accepted request.
     * Returns false if one of the bots is already in another chat (or dating), then request is invalid.
     */
    private static boolean startChat(MatchRequest request) {
        Bot sender = request.sender;
        Bot recipient = request.recipient;

        synchronized (matchLock) {
            if (sender.foundMatch || recipient.foundMatch
                    || !recipient.isAvailableFor(sender)) {
                return false;
            }

            request.requestStatus = MatchRequestStatus.ACCEPTED;

            int messagesLimit = ThreadLocalRandom.current()
                    .nextInt(Bot.minMessagesForOneBot, Bot.maxMessagesForOneBot + 1);

            sender.addInitialChatHistory(sender.getSummaryPersonality(), recipient.getSummaryPersonality());
            sender.chatHistory.add(List.of(sender.getName(), request.firstMessage));
            recipient.addInitialChatHistory(recipient.getSummaryPersonality(), sender.getSummaryPersonality());
            recipient.chatHistory.add(List.of(sender.getName(), request.firstMessage));

            sender.matchedBot = recipient;
            recipient.matchedBot = sender;
            sender.messagesLimit = messagesLimit;
            recipient.messagesLimit = messagesLimit;
            sender.chatDecision = null;
            recipient.chatDecision = null;
            sender.resetIdealCandidateElo();
            recipient.resetIdealCandidateElo();

            // first message (pickup line) was already written by sender, recipient answers
            sender.wroteMessages = 1;
            recipient.wroteMessages = 0;
            sender.turnToTextOverRead.set(false);
            recipient.turnToTextOverRead.set(true);

            // set last: bot cycles start chatting when they see it
            sender.foundMatch = true;
            recipient.foundMatch = true;
        }
        return true;
    }

    private static void sendMessageInChat(Bot bot) {
        Bot partner = bot.matchedBot;

        Platform.runLater(() -> addLastAction(bot, "writing message to " + partner.toString()));

        try {
            Thread.sleep(OneTick.TICK_MILLISECONDS);

            Platform.runLater(() -> addLastAction(bot, "waiting for ai api response"));

            String task = String.format("Continue the dialogue: write your next message to %s. Write only text of message.",
                    partner.getName());
            if (bot.wroteMessages + 1 >= bot.messagesLimit) {
                task += " It is your last message in this chat.";
            }

            String nextPhrase = bot.generateResponseToTheText(bot.chatPromptForAi(task)).getFirst();

            bot.chatHistory.add(List.of(bot.getName(), nextPhrase));
            Platform.runLater(() -> addLastAction(bot, "sent " + nextPhrase));
            partner.chatHistory.add(List.of(bot.getName(), nextPhrase));
            Platform.runLater(() -> addLastNotification(partner, bot.getName() + ": " + nextPhrase));

            bot.wroteMessages++;
            passTurn(bot, partner);
        } catch (InterruptedException e) {
            System.out.println(bot.getName() + " was interrupted sending message");
            Thread.currentThread().interrupt();
        }
    }

    private static void readMessageInChat(Bot bot) {
        Bot partner = bot.matchedBot;
        if (partner == null) {
            return;
        }
        String waitingText = "waiting for message from " + partner.getName();

        Platform.runLater(() -> {
            if (!Objects.equals(
                    texts.get(Bot.getGeneratedHashForIndexedActionLabel(bot.getName(), 0)).getText(),
                    waitingText)) {
                addLastAction(bot, waitingText);
            }
        });
    }

    // turn goes to partner: set own turn first, partner starts acting only after that
    private static void passTurn(Bot bot, Bot partner) {
        bot.turnToTextOverRead.set(false);
        partner.turnToTextOverRead.set(true);
    }

    /**
     * Both bots wrote all their messages. Bot decides whether it wants to date partner.
     * The bot that decides second finishes the chat for both.
     * Turns make it safe: only one bot of chat acts at a time.
     */
    private static void decideAfterChat(Bot bot) {
        Bot partner = bot.matchedBot;

        if (bot.chatDecision == null) {
            Platform.runLater(() -> addLastAction(bot, "thinking about dating " + partner.toString()));

            String task = String.format("""
                    The chat is over.
                    Answer ACCEPT if you want to start dating %s, or REJECT if you want to stop talking.""",
                    partner.getName());

            Decision decision = bot.generateAcceptance(bot.chatPromptForAi(task));
            bot.chatDecision = decision;

            Platform.runLater(() -> addLastAction(bot, decision == Decision.ACCEPT
                    ? "wants to date " + partner.getName()
                    : "doesn't want to talk with " + partner.getName() + " anymore"));
        }

        if (partner.chatDecision == null) {
            passTurn(bot, partner);
            return;
        }

        finishChat(bot, partner);
    }

    private static void finishChat(Bot bot, Bot partner) {
        if (bot.chatDecision == Decision.ACCEPT && partner.chatDecision == Decision.ACCEPT) {
            // finished state: bot cycles of both bots stop
            Platform.runLater(() -> {
                addLastNotification(bot, "started dating " + partner.getName());
                addLastNotification(partner, "started dating " + bot.getName());
            });
            bot.isDating = true;
            partner.isDating = true;
            System.out.println(bot.getName() + " and " + partner.getName() + " are dating now");
        }
        else {
            bot.blockedBots.add(partner);
            partner.blockedBots.add(bot);

            Platform.runLater(() -> {
                addLastNotification(bot, "stopped talking with " + partner.getName() + " (blocked)");
                addLastNotification(partner, "stopped talking with " + bot.getName() + " (blocked)");
            });

            bot.resetChat();
            partner.resetChat();
            // set last: bots return to dating program
            bot.foundMatch = false;
            partner.foundMatch = false;
            System.out.println(bot.getName() + " and " + partner.getName() + " stopped talking");
        }
    }

    private static void chattingWithAnotherBotCommand(Bot bot) {
        if (!bot.turnToTextOverRead.get()) {
            readMessageInChat(bot);
            return;
        }
        if (bot.matchedBot == null) {
            return;
        }

        if (bot.wroteMessages < bot.messagesLimit) {
            sendMessageInChat(bot);
        }
        else if (bot.matchedBot.wroteMessages >= bot.matchedBot.messagesLimit) {
            decideAfterChat(bot);
        }
        else {
            // bot wrote all messages, but partner didn't
            passTurn(bot, bot.matchedBot);
        }
    }
}
