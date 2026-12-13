package workers;

import config.OneTick;
import entity.Bot;
import entity.MatchRequest;
import entity.MatchRequestStatus;
import javafx.application.Platform;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

import static entity.Bot.*;
import static workers.LabelTextModification.*;
import static workers.TimerThread.isTimeActivated;

public class BotCycle {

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
        botCandidate = bots.get(candidateIndex);

        Platform.runLater(() -> addLastAction(bot, "analyzing candidates"));
        bot.sendingRequestOverChecking = false;

        try {
            TimerThread.stopTimer();

            Thread.sleep(OneTick.TICK_MILLISECONDS);

            Platform.runLater(() -> addLastAction(bot, String.format("%s is analyzing %s %n",
                    bot.toString(),
                    botCandidate.toString())));

            Thread.sleep(OneTick.TICK_MILLISECONDS);

            if (bot.analyzeBeautyWhetherSendRequest(botCandidate)) {
                bots.get(candidateIndex).addRequest(
                        bot.sendRequest(botCandidate));
                Platform.runLater(() -> addLastAction(bot, String.format("%s sent match-request to %s",
                        bot.toString(),
                        botCandidate.toString())));

                Thread.sleep(300);

                System.out.println("initial chat is almost ready");

                String initialChat = bot.addInitialChatHistory(bot.getSummaryPersonality(),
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

                bot.chatHistory.add(List.of(bot.getName(), pickupLine));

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
                    if (bot.acceptedBeautyOfCandidate(request.sender)) {
                        request.requestStatus = MatchRequestStatus.ACCEPTED;
                        Platform.runLater(() -> addLastAction(bot,
                                String.format("%s accepted match-request from %s %n",
                                request.recipient.toString(),
                                request.sender.toString())));

                        Thread.sleep(OneTick.TICK_MILLISECONDS);
                    }
                    else {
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

    private static void sendMessageInChat(Bot bot) {
        bot.turnToTextOverRead.set(true);

        Platform.runLater(() -> addLastAction(bot, "writing message to " + bot.matchedBot.toString()));

        try {
            Thread.sleep(OneTick.TICK_MILLISECONDS);

            Platform.runLater(() -> addLastAction(bot, "waiting for ai api response"));

            String nextPhrase = bot.generateResponseToTheText(
                    bot.chatHistory
                            + System.lineSeparator()
                            + "Continue dialogue").getFirst();

            bot.chatHistory.add(List.of(bot.getName(), nextPhrase));
            Platform.runLater(() -> addLastAction(bot, "sent " + nextPhrase));
            bot.matchedBot.chatHistory.add(List.of(bot.getName(), nextPhrase));
            Platform.runLater(() -> addLastNotification(bot.matchedBot, bot.getName() + ": " + nextPhrase));
        } catch (InterruptedException e) {
            System.out.println(bot.getName() + " was interrupted sending message");
        }
    }

    private static void readMessageInChat(Bot bot) {

    }

    private static void chattingWithAnotherBotCommand(Bot bot) {
        if (bot.wroteMessages == 0) {
            bot.matchedBot.turnToTextOverRead.set(false);
            bot.turnToTextOverRead.set(true);
        }
        if (bot.turnToTextOverRead.get()) {
            sendMessageInChat(bot);
        }
        else if (!bot.turnToTextOverRead.get()) {
            readMessageInChat(bot);
        }
    }
}
