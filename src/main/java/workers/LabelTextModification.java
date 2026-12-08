package workers;

import entity.Bot;
import javafx.scene.control.Label;
import javafx.scene.layout.Pane;
import javafx.scene.layout.VBox;

import java.util.HashMap;
import java.util.List;

public class LabelTextModification {

    public static final HashMap<String, Label> texts = new HashMap<>();

    public static Pane pane = new Pane();

    private static final Integer visibleActions = 5;

    private static final Integer visibleNotifications = 5;

    public static final String styleOfLabels = """
            -fx-font-size: 12px;
            -fx-text-fill: white;
            """;

    public static void addLabelBot(String nameKey,
                                   String name,
                                   int namePosX, int namePosY) {

        Label nameLabel = new Label(name);
        nameLabel.setStyle(styleOfLabels);
        nameLabel.relocate(namePosX, namePosY);
        texts.put(nameKey, nameLabel);
        pane.getChildren().add(nameLabel);

        for (int i = 0; i < visibleActions; i++) {
            Label label0 = new Label("action" + i);
            label0.setStyle(styleOfLabels);
            label0.relocate(namePosX + 50, namePosY + (15 * i));
            label0.setPrefWidth(900);
            label0.setWrapText(true);
            texts.put(Bot.getGeneratedHashForIndexedActionLabel(name, i), label0);
            pane.getChildren().add(label0);
        }
        for (int i = 0; i < visibleNotifications; i++) {
            Label label0 = new Label("notification" + i);
            label0.setStyle(styleOfLabels);
            label0.relocate(namePosX + 50, namePosY + 80 + (15 * i));
            label0.setPrefWidth(900);
            label0.setWrapText(true);
            texts.put(Bot.getGeneratedHashForIndexedNotificationLabel(name, i), label0);
            pane.getChildren().add(label0);
        }
    }

    public static void setText(String name, String text) {

        Label label = texts.get(name);

        if (label != null) {
            label.setText(text);
        } else {
            System.out.println("Label not found: " + name);
        }
    }

    public static void addLastAction(Bot bot, String actionText) {
        String action0 = texts.get(Bot.getGeneratedHashForIndexedActionLabel(bot.getName(), 0)).getText();
        String action1;
        setText(Bot.getGeneratedHashForIndexedActionLabel(bot.getName(), 0), actionText);
        for (int i = 1; i < visibleActions; i++) {
            action1 = texts.get(Bot.getGeneratedHashForIndexedActionLabel(bot.getName(), i)).getText();
            setText(Bot.getGeneratedHashForIndexedActionLabel(bot.getName(), i), action0);
            action0 = action1;
        }
    }

    public static void addLastNotification(Bot bot, String notificationText) {
        String notification0 = texts.get(Bot.getGeneratedHashForIndexedNotificationLabel(bot.getName(), 0)).getText();
        String notification1;
        setText(Bot.getGeneratedHashForIndexedNotificationLabel(bot.getName(), 0), notificationText);
        for (int i = 1; i < visibleActions; i++) {
            notification1 = texts.get(Bot.getGeneratedHashForIndexedNotificationLabel(bot.getName(), i)).getText();
            setText(Bot.getGeneratedHashForIndexedNotificationLabel(bot.getName(), i), notification0);
            notification0 = notification1;
        }
    }
}
