package workers;

import config.OneTick;
import entity.Bot;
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
}
