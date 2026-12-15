package workers;

import config.ApiKey;
import config.DefaultBots;
import config.Timetable;
import entity.Bot;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.geometry.Insets;
import javafx.scene.Parent;
import javafx.scene.control.*;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.VBox;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.function.Consumer;

import static config.UIConstants.*;

/**
 * Screen before the app starts: user takes default bots or creates own ones (DatingProgram.MIN_BOTS - MAX_BOTS).
 */
public class BotSetupScreen {

    // settings of bot before it is created
    public record BotDraft(String name, int elo, String bio, String timetable) {
        @Override
        public String toString() {
            return String.format("%s (elo %d, online %s)", name, elo, timetable);
        }

        public Bot toBot() {
            return new Bot(name, elo, bio, Timetable.parseDatingProgramIntervals(timetable));
        }

        public static BotDraft fromBot(Bot bot) {
            return new BotDraft(bot.getName(), bot.getElo(), bot.getSummaryPersonality(),
                    Timetable.formatIntervals(bot.timetable));
        }
    }

    public static final int MAX_NAME_LENGTH = 10;
    public static final int MIN_ELO = 0;
    public static final int MAX_ELO = 3000;

    private final ObservableList<BotDraft> drafts = FXCollections.observableArrayList();
    private final Consumer<List<Bot>> onStart;

    private final TextField nameField = new TextField();
    private final TextField eloField = new TextField("1000");
    private final TextField timetableField = new TextField("20:00-21:00");
    private final TextArea bioArea = new TextArea();
    private final Label errorLabel = new Label();
    private final Label countLabel = new Label();
    private final ListView<BotDraft> draftList = new ListView<>(drafts);
    private final Button addButton = new Button("Add bot");
    private final Button startButton = new Button("Start with these bots");

    public BotSetupScreen(Consumer<List<Bot>> onStart) {
        this.onStart = onStart;
    }

    public Parent create() {
        Label title = new Label("BotMatch - choose bots");
        title.setStyle(styleOfBotNames + "-fx-font-size: 20px;");

        Button defaultButton = new Button("Start with default bots");
        Button customButton = new Button("Create own bots");
        defaultButton.setStyle(styleOfButtons);
        customButton.setStyle(styleOfButtons);

        VBox editor = createEditor();
        editor.setVisible(false);
        editor.setManaged(false);

        defaultButton.setOnAction(event -> onStart.accept(DefaultBots.defaultBots()));
        customButton.setOnAction(event -> {
            editor.setVisible(true);
            editor.setManaged(true);
        });

        // without key bots can't write messages - user sees it before starting
        // shows which key is used and where it is from, so wrong key is easy to notice
        boolean keyFound = ApiKey.isConfigured();
        Label apiKeyWarning = new Label(keyFound
                ? ApiKey.describe()
                : ApiKey.describe() + ". Set environment variable " + ApiKey.ENV_VARIABLE
                        + " and restart the app. Without it bots can't write messages.");
        apiKeyWarning.setStyle(styleOfLabels + (keyFound ? "-fx-text-fill: #9aa0a6;" : "-fx-text-fill: #ffb347;"));
        apiKeyWarning.setWrapText(true);

        VBox root = new VBox(15,
                title,
                apiKeyWarning,
                new HBox(10, defaultButton, customButton),
                editor);
        root.setPadding(new Insets(20));
        root.setStyle("-fx-background-color: " + BACKGROUND_COLOR + ";");

        updateState();
        return root;
    }

    private VBox createEditor() {
        nameField.setPromptText("Name, f.e. Anna");
        eloField.setPromptText(MIN_ELO + " - " + MAX_ELO);
        timetableField.setPromptText("12:00-12:30, 20:00-21:00");
        bioArea.setPromptText("Bio: age, gender, profession, hobbies, income...");
        bioArea.setWrapText(true);
        bioArea.setPrefRowCount(5);

        GridPane form = new GridPane();
        form.setHgap(10);
        form.setVgap(8);
        form.addRow(0, label("Name"), nameField);
        form.addRow(1, label("Elo"), eloField);
        form.addRow(2, label("Online (checking dating program)"), timetableField);
        form.addRow(3, label("Bio"), bioArea);
        nameField.setPrefWidth(500);

        errorLabel.setStyle(styleOfLabels + "-fx-text-fill: #ff6b6b;");

        Button editButton = new Button("Edit selected");
        Button removeButton = new Button("Remove selected");
        Button fillDefaultButton = new Button("Fill with default bots");
        for (Button button : List.of(addButton, editButton, removeButton, fillDefaultButton, startButton)) {
            button.setStyle(styleOfButtons);
        }

        addButton.setOnAction(event -> addBot());

        // selected bot goes back to the form, "Add bot" saves it again
        editButton.setOnAction(event -> {
            BotDraft selected = draftList.getSelectionModel().getSelectedItem();
            if (selected == null) {
                return;
            }
            drafts.remove(selected);
            nameField.setText(selected.name());
            eloField.setText(String.valueOf(selected.elo()));
            timetableField.setText(selected.timetable());
            bioArea.setText(selected.bio());
            updateState();
        });

        removeButton.setOnAction(event -> {
            drafts.remove(draftList.getSelectionModel().getSelectedItem());
            updateState();
        });

        fillDefaultButton.setOnAction(event -> {
            drafts.clear();
            for (Bot bot : DefaultBots.defaultBots()) {
                drafts.add(BotDraft.fromBot(bot));
            }
            updateState();
        });

        startButton.setOnAction(event -> {
            List<Bot> bots = new ArrayList<>();
            for (BotDraft draft : drafts) {
                bots.add(draft.toBot());
            }
            onStart.accept(bots);
        });

        draftList.setPrefHeight(170);
        countLabel.setStyle(styleOfLabels);

        return new VBox(10,
                form,
                new HBox(10, addButton, errorLabel),
                countLabel,
                draftList,
                new HBox(10, editButton, removeButton, fillDefaultButton),
                startButton);
    }

    private void addBot() {
        List<String> names = drafts.stream().map(BotDraft::name).toList();
        String error = validate(nameField.getText(), eloField.getText(), bioArea.getText(),
                timetableField.getText(), names);

        if (error != null) {
            errorLabel.setText(error);
            return;
        }
        drafts.add(new BotDraft(
                nameField.getText().trim(),
                Integer.parseInt(eloField.getText().trim()),
                bioArea.getText().trim(),
                Timetable.formatIntervals(Timetable.parseDatingProgramIntervals(timetableField.getText()))));

        nameField.clear();
        bioArea.clear();
        updateState();
    }

    private void updateState() {
        errorLabel.setText("");
        countLabel.setText(String.format("Bots: %d / %d (at least %d to start)",
                drafts.size(), DatingProgram.MAX_BOTS, DatingProgram.MIN_BOTS));
        addButton.setDisable(drafts.size() >= DatingProgram.MAX_BOTS);
        startButton.setDisable(drafts.size() < DatingProgram.MIN_BOTS);
    }

    private static Label label(String text) {
        Label label = new Label(text);
        label.setStyle(styleOfLabels);
        return label;
    }

    /**
     * Returns readable error or null if settings of new bot are correct.
     */
    public static String validate(String name, String eloText, String bio, String timetable,
                                  Collection<String> existingNames) {
        if (existingNames.size() >= DatingProgram.MAX_BOTS) {
            return "maximum " + DatingProgram.MAX_BOTS + " bots";
        }

        String trimmedName = name == null ? "" : name.trim();
        if (trimmedName.isEmpty()) {
            return "name is empty";
        }
        if (trimmedName.length() > MAX_NAME_LENGTH) {
            return "name is longer than " + MAX_NAME_LENGTH + " letters";
        }
        if (!trimmedName.matches("[\\p{L}\\p{N}]+")) {
            return "name can contain only letters and digits";
        }
        for (String existing : existingNames) {
            if (existing.equalsIgnoreCase(trimmedName)) {
                return "bot with name " + trimmedName + " already exists";
            }
        }

        try {
            int elo = Integer.parseInt(eloText == null ? "" : eloText.trim());
            if (elo < MIN_ELO || elo > MAX_ELO) {
                return "elo has to be from " + MIN_ELO + " to " + MAX_ELO;
            }
        } catch (NumberFormatException e) {
            return "elo has to be an integer";
        }

        if (bio == null || bio.isBlank()) {
            return "bio is empty";
        }

        try {
            Timetable.parseDatingProgramIntervals(timetable);
        } catch (IllegalArgumentException e) {
            return e.getMessage();
        }
        return null;
    }
}
