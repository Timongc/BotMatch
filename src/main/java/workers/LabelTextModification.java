package workers;

import entity.Bot;
import javafx.scene.control.Label;
import javafx.scene.layout.Pane;
import javafx.scene.layout.VBox;

import java.util.HashMap;
import java.util.List;
import static config.UIConstants.*;

public class LabelTextModification {

    public static final HashMap<String, Label> texts = new HashMap<>();

    public static Pane pane = new Pane();

    public static void addLabelBot(String nameKey,
                                   String name,
                                   int namePosX, int namePosY) {

        // Bot name
        Label nameLabel = new Label(name);

        nameLabel.setStyle(styleOfBotNames);
        nameLabel.setPrefWidth(BOT_NAME_WIDTH);

        nameLabel.relocate(namePosX, namePosY);

        texts.put(nameKey, nameLabel);
        pane.getChildren().add(nameLabel);


        // Actions
        for (int i = 0; i < visibleActions; i++) {

            Label label0 = new Label("action" + i);

            label0.setStyle(styleOfLabels);

            label0.setPrefWidth(BOT_TEXT_WIDTH);
            label0.setPrefHeight(ACTION_LABEL_HEIGHT);

            label0.setWrapText(true);

            label0.relocate(
                    namePosX + BOT_TEXT_OFFSET_X,
                    namePosY + ACTION_START_OFFSET_Y + (ACTION_LABEL_HEIGHT * i)
            );

            texts.put(Bot.getGeneratedHashForIndexedActionLabel(name, i), label0);

            pane.getChildren().add(label0);
        }


        // Notifications
        for (int i = 0; i < visibleNotifications; i++) {

            Label label0 = new Label("notification" + i);

            label0.setStyle(styleOfLabels);

            label0.setPrefWidth(BOT_TEXT_WIDTH);
            label0.setPrefHeight(NOTIFICATION_LABEL_HEIGHT);

            label0.setWrapText(true);

            int notificationStartY =
                    ACTION_START_OFFSET_Y
                            + (ACTION_LABEL_HEIGHT * visibleActions)
                            + NOTIFICATION_GAP;

            label0.relocate(
                    namePosX + BOT_TEXT_OFFSET_X,
                    namePosY + NOTIFICATION_START_OFFSET_Y
                            + notificationStartY
                            + (NOTIFICATION_LABEL_HEIGHT * i)
            );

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
