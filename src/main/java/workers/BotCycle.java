package workers;

import config.OneTick;
import entity.Bot;
import entity.MatchRequest;
import entity.MatchRequestStatus;
import javafx.application.Platform;

import java.util.List;

import static workers.LabelTextModification.setText;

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
                        setText(bot.getGeneratedHashForTextLabel(), "nothing in diary");
                    });

                    continue;
                }

                Runnable taskToExecute = taskFromString(bot, bot.timetable.get(actionInterval));

                Platform.runLater(taskToExecute);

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
        List<Bot> bots = DatingProgram.bots;
        Bot botCandidate;
        int candidateIndex = bot.findCandidate(bots);
        botCandidate = bots.get(candidateIndex);

        try {
            Thread.sleep(OneTick.TICK_MILLISECONDS);

            setText(bot.getGeneratedHashForTextLabel(), String.format("%s is analyzing %s %n",
                    bot.toString(),
                    botCandidate.toString()));

            Thread.sleep(OneTick.TICK_MILLISECONDS);

            if (bot.analyzeBeautyWhetherSendRequest(botCandidate)) {
                bots.get(candidateIndex).addRequest(
                        bot.sendRequest(botCandidate));
                setText(bot.getGeneratedHashForTextLabel(), String.format("%s sent match-request to %s %n",
                        bot.toString(),
                        botCandidate.toString()));

                Thread.sleep(OneTick.TICK_MILLISECONDS);

                String pickupLine = bot.generateResponseToTheText(String.format("""
                        You are on a dating program and you found someone you would like to talk with - write first message.
                        Your personality: %s
                        Person's personality: %s
                        
                                    Rules:
                                    - Speak naturally, like a human.
                                    - Use simple everyday language.
                                    - Keep responses relatively short.
                        """, bot.getSummaryPersonality(), botCandidate.getSummaryPersonality())).getFirst();
                setText(bot.getGeneratedHashForTextLabel(), String.format("%s texted %s with message: %s %n",
                        bot.toString(),
                        botCandidate.toString(),
                        pickupLine));
            } else {
                setText(bot.getGeneratedHashForTextLabel(), String.format("%s don't like sending match-request to %s %n",
                        bot.toString(),
                        botCandidate.toString()));
            }
        } catch (InterruptedException e) {
            System.out.println("Something interrupted sending/analyzing_send requests");
            setText(bot.getGeneratedHashForTextLabel(), "was interrupted sending/analyzing_send requests");
        }

        if (!bot.getReceivedRequestsWithSentStatus().isEmpty()) {

            for (MatchRequest request : bot.getReceivedRequestsWithSentStatus()) {

                try {
                    if (bot.acceptedBeautyOfCandidate(request.sender)) {
                        request.requestStatus = MatchRequestStatus.ACCEPTED;
                        setText(bot.getGeneratedHashForTextLabel(), String.format("%s accepted match-request from %s %n",
                                request.recipient.toString(),
                                request.sender.toString()));

                        Thread.sleep(OneTick.TICK_MILLISECONDS);
                    }
                    else {
                        request.requestStatus = MatchRequestStatus.REJECTED;
                        setText(bot.getGeneratedHashForTextLabel(), String.format("%s rejected match-request from %s %n",
                                request.recipient.toString(),
                                request.sender.toString()));

                        Thread.sleep(OneTick.TICK_MILLISECONDS);
                    }
                } catch (InterruptedException e) {
                    System.out.println("Something interrupted checking new requests");
                    setText(bot.getGeneratedHashForTextLabel(), "was interrupted checking requests");
                }
            }
        }
    }
}
