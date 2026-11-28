package workers;

import entity.Bot;
import javafx.application.Platform;

import static workers.LabelTextModification.setText;
import static workers.LabelTextModification.texts;

public class BotCycle {

    public static void cycle(Bot bot) {
        try {
            while (!Thread.currentThread().isInterrupted()) {
                System.out.println(bot.toString() + " :--: Bot cycle in THREAD test");

                Platform.runLater(() -> setText(bot.getGeneratedHashForTextLabel(),
                        texts.get(bot.getGeneratedHashForTextLabel()).getText()+"+1"));

                Thread.sleep(1000);
            }
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            System.out.println("Thread " + Thread.currentThread().getName() + " for bot cycle stopped");
        }
    }
}
