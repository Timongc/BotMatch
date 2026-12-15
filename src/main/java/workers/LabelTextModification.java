package workers;

import entity.Bot;
import javafx.application.Platform;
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

    /**
     * Saves action in history with current app-time and shows it.
     * Called from bot threads: blocks while time is stopped by user, so nothing new appears during the stop.
     */
    public static void addLastAction(Bot bot, String actionText) {
        TimerThread.runWhenTimeActivated(() ->
                History.addAction(bot, TimerThread.getAppMinutes(), actionText));
        Platform.runLater(() -> renderBot(bot));
    }

    public static void addLastNotification(Bot bot, String notificationText) {
        TimerThread.runWhenTimeActivated(() ->
                History.addNotification(bot, TimerThread.getAppMinutes(), notificationText));
        Platform.runLater(() -> renderBot(bot));
    }

    // ---------- rendering (FX thread only) ----------

    // shows actions and notifications of bot as they were at the shown moment (live or viewed past)
    public static void renderBot(Bot bot) {
        long shownMinutes = TimerThread.getShownMinutes();

        List<String> lastActions = History.lastActions(bot, shownMinutes, visibleActions);
        for (int i = 0; i < visibleActions; i++) {
            setText(Bot.getGeneratedHashForIndexedActionLabel(bot.getName(), i),
                    i < lastActions.size() ? lastActions.get(i) : "");
        }

        List<String> lastNotifications = History.lastNotifications(bot, shownMinutes, visibleNotifications);
        for (int i = 0; i < visibleNotifications; i++) {
            setText(Bot.getGeneratedHashForIndexedNotificationLabel(bot.getName(), i),
                    i < lastNotifications.size() ? lastNotifications.get(i) : "");
        }
    }

    public static void refreshStatus() {
        setText("timerStatus", TimerThread.statusText());
    }

    public static void refreshAll() {
        setText("time", TimerThread.minutesToDayTime(TimerThread.getShownMinutes()));
        refreshStatus();
        if (DatingProgram.bots != null) {
            for (Bot bot : DatingProgram.bots) {
                renderBot(bot);
            }
        }
        ChatWindow.refreshIfOpen();
    }
}
