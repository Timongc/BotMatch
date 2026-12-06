package workers;

import javafx.scene.control.Label;
import javafx.scene.layout.Pane;
import javafx.scene.layout.VBox;

import java.util.HashMap;
import java.util.List;

public class LabelTextModification {

    public static final HashMap<String, Label> texts = new HashMap<>();

    public static Pane pane = new Pane();

    public static final String styleOfLabels = """
            -fx-font-size: 12px;
            -fx-text-fill: white;
            """;

    public static void addLabelBot(String nameKey,
                                   String name,
                                   String actionKey,
                                   String notsKey,
                                   int namePosX, int namePosY) {

        Label nameLabel = new Label(name);
        Label actionLabel = new Label("initial action");
        Label notsLabel = new Label("notifications are empty");

        nameLabel.setStyle(styleOfLabels);
        actionLabel.setStyle(styleOfLabels);
        notsLabel.setStyle(styleOfLabels);

        nameLabel.relocate(namePosX, namePosY);
        actionLabel.relocate(namePosX + 50, namePosY);
        notsLabel.relocate(namePosX + 50, namePosY + 80);

        actionLabel.setPrefWidth(900);
        actionLabel.setWrapText(true);
        notsLabel.setPrefWidth(900);
        notsLabel.setWrapText(true);

        texts.put(nameKey, nameLabel);
        texts.put(actionKey, actionLabel);
        texts.put(notsKey, notsLabel);

        pane.getChildren().addAll(nameLabel, actionLabel, notsLabel);
    }

    public static void setText(String name, String text) {

        Label label = texts.get(name);

        if (label != null) {
            label.setText(text);
        } else {
            System.out.println("Label not found: " + name);
        }
    }
}
