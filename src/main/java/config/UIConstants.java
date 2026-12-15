package config;

public final class UIConstants {
    private UIConstants () {}

    // Window
    public static final int WINDOW_WIDTH = 1500;
    public static final int WINDOW_HEIGHT = 900;

    // General styling
    public static final String BACKGROUND_COLOR = "black";
    public static final String TEXT_COLOR = "white";

    // Bot positions
    public static final int LEFT_COLUMN_X = 10;
    public static final int RIGHT_COLUMN_X = 760;
    public static final int BOT_START_Y = 50;
    public static final int BOT_ROW_HEIGHT = 270;

    // Bot label positions
    public static final int BOT_NAME_WIDTH = 100;
    public static final int BOT_TEXT_OFFSET_X = 105;

    // Action labels
    public static final int ACTION_START_OFFSET_Y = 0;
    public static final int ACTION_LABEL_HEIGHT = 25;

    // Notification labels
    public static final int NOTIFICATION_START_OFFSET_Y = 0;
    public static final int NOTIFICATION_LABEL_HEIGHT = 25;
    public static final int NOTIFICATION_GAP = 10;

    // Label dimensions
    public static final int BOT_TEXT_WIDTH = 635;

    // Styles
    public static final String styleOfLabels = """
        -fx-font-size: 13px;
        -fx-text-fill: %s;
        """.formatted(TEXT_COLOR);

    public static final String styleOfBotNames = """
        -fx-font-size: 15px;
        -fx-font-weight: bold;
        -fx-text-fill: %s;
        """.formatted(TEXT_COLOR);

    public static final String styleOfButtons = """
            -fx-font-size: 13px;
            -fx-padding: 5px 12px;
            """;

    public static final int visibleActions = 5;

    public static final int visibleNotifications = 5;

    // Chat window
    public static final int CHAT_WINDOW_WIDTH = 650;
    public static final int CHAT_WINDOW_HEIGHT = 750;
    public static final int CHAT_BUBBLE_MAX_WIDTH = 400;
    public static final String CHAT_BACKGROUND_COLOR = "#17212b";
    public static final String CHAT_LEFT_BUBBLE_COLOR = "#2b5278";
    public static final String CHAT_RIGHT_BUBBLE_COLOR = "#3d6b47";
}
