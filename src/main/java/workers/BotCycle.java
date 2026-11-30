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

                Runnable taskToExecute = taskFromString(bot.timetable.get(actionInterval));

                Platform.runLater(() -> {
                    System.out.println(bot.toString() + bot.timetable.get(actionInterval));
                    setText(bot.getGeneratedHashForTextLabel(), bot.timetable.get(actionInterval));
                });

            }
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            System.out.println("Thread " + Thread.currentThread().getName() + " for bot cycle stopped");
        }
    }

    private static Runnable taskFromString(Bot bot, String commandName) {
        switch (commandName) {
            case "checking dating program" -> {
                return BotCycle::checkingDatingProgramCommand(bot);
            }
            default -> {
                return () -> System.out.println("Unknown command");
            }
        }
    }

    private static void checkingDatingProgramCommand(Bot bot) {
        List<Bot> bots = DatingProgram.bots;
        Bot botCandidate;
        int candidateIndex = bot.findCandidate(bots);
        botCandidate = bots.get(candidateIndex);

        System.out.printf("%s is analyzing %s %n",
                bot.toString(),
                botCandidate.toString());

        if (bot.analyzeBeautyWhetherSendRequest(botCandidate)) {
            bots.get(candidateIndex).addRequest(
                    bot.sendRequest(botCandidate));
            System.out.printf("%s sent match-request to %s %n",
                    bot.toString(),
                    botCandidate.toString());
            String pickupLine = bot.generateResponseToTheText(String.format("""
                    You are on a dating program and you found someone you would like to talk with - write first message.
                    Your personality: %s
                    Person's personality: %s
                    
                                Rules:
                                - Speak naturally, like a human.
                                - Use simple everyday language.
                                - Keep responses relatively short.
                    """, bot.getSummaryPersonality(), botCandidate.getSummaryPersonality())).getFirst();
            System.out.printf("%s texted %s with message: %s %n",
                    bot.toString(),
                    botCandidate.toString(),
                    pickupLine);
        } else {
            System.out.printf("%s don't like sending match-request to %s %n",
                    bot.toString(),
                    botCandidate.toString());
        }

        if (!bot.getReceivedRequestsWithSentStatus().isEmpty()) {
            for (MatchRequest request : bot.getReceivedRequestsWithSentStatus()) {
                if (bot.acceptedBeautyOfCandidate(request.sender)) {
                    request.requestStatus = MatchRequestStatus.ACCEPTED;
                    System.out.printf("%s accepted match-request from %s %n",
                            request.recipient.toString(),
                            request.sender.toString());
                } else {
                    request.requestStatus = MatchRequestStatus.REJECTED;
                    System.out.printf("%s rejected match-request from %s %n",
                            request.recipient.toString(),
                            request.sender.toString());
                }
            }
        }
        System.out.println();
    }
}
