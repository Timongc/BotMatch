package workers;

import config.OneTick;
import entity.Bot;
import entity.MatchRequest;
import entity.MatchRequestStatus;
import javafx.application.Platform;

import java.util.List;

import static workers.LabelTextModification.setText;
import static workers.TimerThread.isTimeActivated;

public class BotCycle {

    public static void cycle(Bot bot) {
        try {
            while (!Thread.currentThread().isInterrupted()) {
                Thread.sleep(OneTick.TICK_MILLISECONDS);

                //System.out.println(bot.toString() + " :--: Bot cycle in THREAD test");

                String currentTime = TimerThread.getTime();
                List<String> actionInterval = TimerThread.findTimeInIntervals(currentTime, bot.timetable.keySet());

                if (actionInterval.isEmpty()) {
                    System.out.println(bot.toString() + "nothing in diary");
                    Platform.runLater(() -> {
                        setText(bot.getGeneratedHashForTextLabel(), "PRESENT TEXT: " + "nothing in diary");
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

        Platform.runLater(() -> setText(bot.getGeneratedHashForTextLabel(),
                "PRESENT TEXT: " + "checking notifications"));
        bot.sendingRequestOverChecking = false;

        try {
            TimerThread.stopTimer();

            Thread.sleep(OneTick.TICK_MILLISECONDS);

            Platform.runLater(() -> setText(bot.getGeneratedHashForTextLabel(), "PRESENT TEXT: " + String.format("%s is analyzing %s %n",
                    bot.toString(),
                    botCandidate.toString())));

            Thread.sleep(OneTick.TICK_MILLISECONDS);

            if (bot.analyzeBeautyWhetherSendRequest(botCandidate)) {
                bots.get(candidateIndex).addRequest(
                        bot.sendRequest(botCandidate));
                Platform.runLater(() -> setText(bot.getGeneratedHashForTextLabel(), "PRESENT TEXT: " + String.format("%s sent match-request to %s %n",
                        bot.toString(),
                        botCandidate.toString())));

                Thread.sleep(OneTick.TICK_MILLISECONDS);

                Platform.runLater(() ->
                        setText(bot.getGeneratedHashForTextLabel(),
                                "PRESENT TEXT: " + "waiting for ai api response"));

                String pickupLine = bot.generateResponseToTheText(String.format("""
                        You are on a dating program and you found someone you would like to talk with - write first message.
                        Your personality: %s
                        Person's personality: %s
                        
                                    Rules:
                                    - Speak naturally, like a human.
                                    - Keep responses very short and simple, maximum 7 words.
                        """, bot.getSummaryPersonality(), botCandidate.getSummaryPersonality())).getFirst();
                Platform.runLater(() -> setText(bot.getGeneratedHashForAftertasteTextLabel(),
                        "AFTERTASTE TEXT: " + String.format("%s texted %s with message: %s %n",
                                bot.toString(),
                                botCandidate.toString(),
                                pickupLine)));
            } else {
                Platform.runLater(() -> setText(bot.getGeneratedHashForTextLabel(), "PRESENT TEXT: " + String.format("%s don't like sending match-request to %s %n",
                        bot.toString(),
                        botCandidate.toString())));
            }

            Thread.sleep(5000);

        } catch (InterruptedException e) {
            System.out.println("Something interrupted sending/analyzing_send requests");
            Platform.runLater(() ->
                    setText(bot.getGeneratedHashForTextLabel(),
                            "was interrupted sending/analyzing_send requests"));
        } finally {
            TimerThread.reactivateTimer();
        }
    }

    private static void checkingReceivedRequestsCommand(Bot bot) {

        Platform.runLater(() -> setText(bot.getGeneratedHashForTextLabel(),
                "PRESENT TEXT: " + "checking notifications"));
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
                        Platform.runLater(() -> setText(bot.getGeneratedHashForTextLabel(),
                                "PRESENT TEXT: " + String.format("%s accepted match-request from %s %n",
                                        request.recipient.toString(),
                                        request.sender.toString())));

                        Thread.sleep(OneTick.TICK_MILLISECONDS);
                    }
                    else {
                        request.requestStatus = MatchRequestStatus.REJECTED;
                        Platform.runLater(() -> setText(bot.getGeneratedHashForTextLabel(),
                                "PRESENT TEXT: " + String.format("%s rejected match-request from %s %n",
                                        request.recipient.toString(),
                                        request.sender.toString())));

                        Thread.sleep(OneTick.TICK_MILLISECONDS);
                    }
                } catch (InterruptedException e) {
                    System.out.println("Something interrupted checking new requests");
                    Platform.runLater(() ->
                            setText(bot.getGeneratedHashForTextLabel(),
                                    "was interrupted checking requests"));
                }
            }

            TimerThread.reactivateTimer();
        }
    }
}
