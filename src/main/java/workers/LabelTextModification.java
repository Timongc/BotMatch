package workers;

import javafx.scene.control.Label;
import javafx.scene.layout.VBox;

import java.util.HashMap;

public class LabelTextModification {

    public static final HashMap<String, Label> texts = new HashMap<>();

    public static VBox body;

    public static void addText(String name, String text) {

        Label label = new Label(text);

        label.setStyle("""
            -fx-font-size: 18px;
            -fx-text-fill: white;
            """);

        texts.put(name, label);
        body.getChildren().add(label);
    }

    public static void setText(String name, String text) {

        Label label = texts.get(name);

        if (label != null) {
            label.setText(text);
        } else {
            System.out.println("Label not found: " + name);
        }
    }

    public static void removeText(String name) {

        Label label = texts.remove(name);

        if (label != null) {
            body.getChildren().remove(label);
        }
    }
}
