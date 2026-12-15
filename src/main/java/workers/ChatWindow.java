package workers;

import entity.ChatMessage;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Scene;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.ScrollPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;
import javafx.stage.Stage;

import java.util.List;

import static config.UIConstants.*;

/**
 * Window with chat of chosen pair of bots, messenger style: first bot of pair on the left, second on the right.
 * Shows chat as it was at the shown moment (live or viewed past while time is stopped).
 * FX thread only.
 */
public class ChatWindow {

    private static ChatWindow instance;

    private final Stage stage = new Stage();
    private final ComboBox<String> pairChooser = new ComboBox<>();
    private final VBox messagesBox = new VBox(8);
    private final ScrollPane scrollPane = new ScrollPane(messagesBox);
    private final Label emptyLabel = new Label("No chats yet - bots have to accept match-request first");

    // to scroll down only when something new appeared
    private String shownPair;
    private int shownMessagesCount = -1;

    public static void open() {
        if (instance == null) {
            instance = new ChatWindow();
        }
        instance.refresh();
        instance.stage.show();
        instance.stage.toFront();
    }

    public static void refreshIfOpen() {
        if (instance != null && instance.stage.isShowing()) {
            instance.refresh();
        }
    }

    private ChatWindow() {
        Label chooseLabel = new Label("Chat:");
        chooseLabel.setStyle(styleOfBotNames);
        pairChooser.setPrefWidth(250);
        pairChooser.setOnAction(event -> refreshMessages());

        HBox top = new HBox(10, chooseLabel, pairChooser);
        top.setAlignment(Pos.CENTER_LEFT);
        top.setPadding(new Insets(10));

        messagesBox.setPadding(new Insets(10));
        messagesBox.setStyle("-fx-background-color: " + CHAT_BACKGROUND_COLOR + ";");
        messagesBox.setFillWidth(true);

        scrollPane.setFitToWidth(true);
        scrollPane.setStyle("-fx-background: " + CHAT_BACKGROUND_COLOR + "; -fx-background-color: "
                + CHAT_BACKGROUND_COLOR + ";");
        VBox.setVgrow(scrollPane, Priority.ALWAYS);

        emptyLabel.setStyle(styleOfLabels);
        emptyLabel.setPadding(new Insets(0, 10, 0, 10));

        VBox root = new VBox(top, emptyLabel, scrollPane);
        root.setStyle("-fx-background-color: " + BACKGROUND_COLOR + ";");

        stage.setTitle("BotMatch - chats");
        stage.setScene(new Scene(root, CHAT_WINDOW_WIDTH, CHAT_WINDOW_HEIGHT));
    }

    private void refresh() {
        List<String> pairs = ChatLog.pairs(TimerThread.getShownMinutes());
        String selected = pairChooser.getValue();

        if (!pairs.equals(pairChooser.getItems())) {
            pairChooser.getItems().setAll(pairs);
        }
        if (selected != null && pairs.contains(selected)) {
            pairChooser.setValue(selected);
        } else if (!pairs.isEmpty()) {
            pairChooser.setValue(pairs.getLast());
        } else {
            pairChooser.setValue(null);
        }

        emptyLabel.setVisible(pairs.isEmpty());
        emptyLabel.setManaged(pairs.isEmpty());
        refreshMessages();
    }

    private void refreshMessages() {
        String pair = pairChooser.getValue();
        messagesBox.getChildren().clear();
        if (pair == null) {
            shownPair = null;
            return;
        }

        String leftBot = pair.split(" - ")[0];
        List<ChatMessage> messages = ChatLog.messages(pair, TimerThread.getShownMinutes());

        for (ChatMessage message : messages) {
            messagesBox.getChildren().add(message.isEvent()
                    ? eventRow(message)
                    : messageRow(message, message.sender().equals(leftBot)));
        }

        // new messages - scroll down, like in messenger
        if (!pair.equals(shownPair) || messages.size() != shownMessagesCount) {
            messagesBox.layout();
            scrollPane.layout();
            scrollPane.setVvalue(1.0);
        }
        shownPair = pair;
        shownMessagesCount = messages.size();
    }

    private static HBox messageRow(ChatMessage message, boolean left) {
        Label info = new Label(message.sender() + " · " + TimerThread.minutesToDayTime(message.appMinutes()));
        info.setStyle("-fx-font-size: 11px; -fx-text-fill: #9aa0a6;");

        Label text = new Label(message.text().trim());
        text.setWrapText(true);
        text.setMaxWidth(CHAT_BUBBLE_MAX_WIDTH);
        text.setPadding(new Insets(8, 12, 8, 12));
        text.setStyle(String.format("""
                -fx-font-size: 14px;
                -fx-text-fill: white;
                -fx-background-color: %s;
                -fx-background-radius: 14;
                """, left ? CHAT_LEFT_BUBBLE_COLOR : CHAT_RIGHT_BUBBLE_COLOR));

        VBox bubble = new VBox(3, info, text);
        bubble.setAlignment(left ? Pos.CENTER_LEFT : Pos.CENTER_RIGHT);

        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);

        HBox row = left ? new HBox(bubble, spacer) : new HBox(spacer, bubble);
        row.setAlignment(Pos.CENTER);
        return row;
    }

    private static HBox eventRow(ChatMessage message) {
        Label text = new Label(message.text() + " · " + TimerThread.minutesToDayTime(message.appMinutes()));
        text.setWrapText(true);
        text.setStyle("-fx-font-size: 12px; -fx-font-style: italic; -fx-text-fill: #9aa0a6;");

        HBox row = new HBox(text);
        row.setAlignment(Pos.CENTER);
        row.setPadding(new Insets(4, 0, 4, 0));
        return row;
    }
}
