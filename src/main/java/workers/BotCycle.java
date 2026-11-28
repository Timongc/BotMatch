package workers;

import entity.Bot;

import java.time.LocalTime;
import java.time.format.DateTimeFormatter;

import static workers.LabelTextModification.setText;
import static workers.LabelTextModification.texts;

public class BotCycle {

    public static void cycle(Bot bot) {
        try {
            while (!Thread.currentThread().isInterrupted()) {
                System.out.println(bot.toString() + " :--: Bot cycle in THREAD test");

                setText(bot.getGeneratedHashForTextLabel(), bot.getName() + "'s " + LocalTime.now().format(DateTimeFormatter.ofPattern("HH:mm:ss")));

                Thread.sleep(1000);
            }
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            System.out.println("Thread " + Thread.currentThread().getName() + " for bot cycle stopped");
        }
    }
}
