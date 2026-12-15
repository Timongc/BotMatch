import config.OneTick;
import static config.Timetable.*;
import entity.Bot;
import javafx.application.Application;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Scene;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.layout.*;
import javafx.stage.Stage;
import workers.BotCycle;
import workers.DatingProgram;
import workers.TimerThread;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.*;

import static config.UIConstants.*;
import static workers.LabelTextModification.*;
import static workers.TimerThread.isTimeActivated;

public class BotMatchApplication extends Application {

    private ExecutorService executor;
    private ScheduledExecutorService timeExecutor;


    @Override
    public void start(Stage stage) {

        // Top structure
        // move through history while time is stopped
        Button button1 = new Button("-" + OneTick.TICK_APP_MINUTES + "m");
        Label time = new Label(TimerThread.minutesToDayTime(TimerThread.getAppMinutes()));
        Button button2 = new Button("+" + OneTick.TICK_APP_MINUTES + "m");

        Button continueTimeButton = new Button("continue");
        Button stopTimeButton = new Button("stop");
        Label timerStatusLabel = new Label(TimerThread.statusText());

        continueTimeButton.relocate(250, 20);
        stopTimeButton.relocate(350, 20);
        timerStatusLabel.relocate(450, 20);

        timerStatusLabel.setStyle(styleOfLabels);
        texts.put("timerStatus", timerStatusLabel);

        // Timer controls
        button1.relocate(LEFT_COLUMN_X, 20);
        time.relocate(LEFT_COLUMN_X + 70, 20);
        button2.relocate(LEFT_COLUMN_X + 170, 20);

        time.setStyle(styleOfLabels);

        texts.put("time", time);

        // Button styling
        button1.setStyle(styleOfButtons);
        button2.setStyle(styleOfButtons);
        continueTimeButton.setStyle(styleOfButtons);
        stopTimeButton.setStyle(styleOfButtons);

        // Start threads
        startThreads();

        // Add everything to Pane
        pane.getChildren().addAll(
                button1, time, button2,
                continueTimeButton, stopTimeButton, timerStatusLabel
        );

        // Scene
        Scene scene = new Scene(pane, WINDOW_WIDTH, WINDOW_HEIGHT);
        pane.setStyle("-fx-background-color: " + BACKGROUND_COLOR + ";");

        stage.setTitle("BotMatch");
        stage.setScene(scene);
        stage.show();

        // Button logic
        Runnable updateButtons = () -> {
            boolean running = isTimeActivated.get();
            button1.setDisable(running);
            button2.setDisable(running);
            continueTimeButton.setDisable(running);
            stopTimeButton.setDisable(!running);
        };
        updateButtons.run();
        refreshAll();

        button1.setOnAction(event -> TimerThread.moveViewedTime(-OneTick.TICK_APP_MINUTES));

        button2.setOnAction(event -> TimerThread.moveViewedTime(OneTick.TICK_APP_MINUTES));

        continueTimeButton.setOnAction(event -> {
            TimerThread.reactivateTimer();
            updateButtons.run();
        });

        stopTimeButton.setOnAction(event -> {
            TimerThread.stopTimer();
            updateButtons.run();
        });
    }

    @Override
    public void stop() {
        executor.shutdownNow();
        timeExecutor.shutdownNow();
    }

    /*@Override
    public void start(Stage stage) {

        // Top structure
        Button button1 = new Button("-1m");
        Label shortText = new Label(TimerThread.getTime());
        Button button2 = new Button("+1m");

        shortText.setStyle("-fx-text-fill: white;");

        HBox top = new HBox(15, button1, shortText, button2);
        top.setAlignment(Pos.CENTER);

        // Main body
        body = new VBox(15);
        body.setPadding(new Insets(20));
        body.setStyle("-fx-background-color: black;");

        // Register labels
        texts.put("time", shortText);

        startThreads();

        // Main layout
        BorderPane root = new BorderPane();
        root.setTop(top);
        root.setCenter(body);
        root.setStyle("-fx-background-color: black;");

        Scene scene = new Scene(root, 800, 600);

        stage.setTitle("BotMatch");
        stage.setScene(scene);
        stage.show();

        button1.setOnAction(event ->
                setText("time", texts.get("time").getText() + "-1"));

        button2.setOnAction(event ->
                setText("time", texts.get("time").getText() + "+1"));
    }

    @Override
    public void stop() {
        executor.shutdown();
        timeExecutor.shutdown();
    }*/

    /*@Override
    public void start(Stage stage) {
        Pane pane = new Pane();

        int leftX = 20;
        int rightX = 150;
        int startY = 20;
        int rowHeight = 200;

// First entry
        Label shortText = new Label("Jake:");
        shortText.relocate(leftX, startY);

        Label mediumText = new Label("checking notifications");
        mediumText.relocate(rightX, startY);

        Label longText = new Label("""
                        You are on a dating program and you found someone you would like to talk with - write first message.
                        Your personality: %s
                        Person's personality: %s
                        
                                    Rules:
                                    - Speak naturally, like a human.
                                    - Keep responses very short and simple, maximum 7 words.
                        """);
        longText.setPrefWidth(600);
        longText.setWrapText(true);
        longText.relocate(rightX, startY + 25);

// Second entry
        Label shortText2 = new Label("Lisa:");
        shortText2.relocate(leftX, startY + rowHeight);

        Label mediumText2 = new Label("sending request to Roze");
        mediumText2.relocate(rightX, startY + rowHeight);

        Label longText2 = new Label("she thinks about new novel she noticed in book store near her house but couldn't buy it there because of long queue but description of book was so good that she can't stop thinking about it");
        longText2.setPrefWidth(600);
        longText2.setWrapText(true);
        longText2.relocate(rightX, startY + rowHeight + 25);

        pane.getChildren().addAll(
                shortText, mediumText, longText,
                shortText2, mediumText2, longText2
        );

        Scene scene = new Scene(pane, 800, 600);

        stage.setTitle("BotMatch");
        stage.setScene(scene);
        stage.show();
    }*/

    public static void main(String[] args) {

        TimerThread.setTime("11:00");

        launch(args);
    }

    private void startThreads() {
        List<Bot> initialBots = initializeBots();

        addInitialBotsToLabels(initialBots);

        DatingProgram.bots = initialBots;

        List<Future<?>> threads = new ArrayList<>();

        timeExecutor = Executors.newScheduledThreadPool(1);

        Future<?> timerThread = timeExecutor.scheduleWithFixedDelay(
                TimerThread::startTimeThread,
                OneTick.TICK_MILLISECONDS,
                OneTick.TICK_MILLISECONDS,
                TimeUnit.MILLISECONDS);

        threads.add(timerThread);

        ///
        executor = new ThreadPoolExecutor(0,
                Integer.MAX_VALUE,
                0L,
                TimeUnit.MILLISECONDS,
                new SynchronousQueue<>());

        for (Bot bot : initialBots) {
            // registered before bot thread starts, so time never goes further without bot's first step
            TimerThread.registerBot(bot);
            Future<?> future = executor.submit(() -> BotCycle.cycle(bot));

            threads.add(future);
        }
        ///
    }

    private static List<Bot> initializeBots() {
        Bot jake = new Bot("Jake", 1100, """
                Jake is 21 years old and male.
                He doesn't really have any profession, he just hangs out with friends.
                He likes active sports, mostly ping-pong.
                He doesn't have much money, generally earning it from part-time jobs.
                Currently, he works as a pizza delivery guy.""",
                defaultTimetable());

        Bot lisa = new Bot("Lisa", 1100, """
                Lisa is 24 years old and female.
                She is a graphic designer, mostly enjoying drawing and photography.
                She has an average income, working remotely for a small design studio and occasionally taking freelance projects.
                She also has a small collection of vintage cameras.""",
                thirtyMinutesFromTwelve());

        Bot natan = new Bot("Natan", 800, """
                Natan is 19 years old and male.
                He is a student, mostly enjoying gaming and basketball.
                He doesn't have a stable income, occasionally earning money by helping his parents and doing small online jobs.
                He loves competitive games.""",
                sixtyMinutesFromFifteen());

        Bot roze = new Bot("Roze", 1200, """
                Roze is 27 years old and female.
                She is a bartender, mostly enjoying traveling and socializing.
                She has a modest but stable income, mostly spending it on experiences and going out.
                She also has a pet cat named Milo.""",
                thirtyMinutesFromSixteen());

        Bot denis = new Bot("Denis", 950, """
                Denis is 30 years old and male.
                He is a mechanic, mostly enjoying cars and fishing.
                He earns decent money working at a local garage, but he doesn't save much.
                He also enjoys fixing old motorcycles.""",
                ninetyMinutesFromSeventeen());

        return List.of(jake, lisa, natan, roze, denis);
    }

    private void addInitialBotsToLabels(List<Bot> bots) {

        int i = 0;

        for (Bot bot : bots) {

            int initialX = (i % 2 == 0)
                    ? LEFT_COLUMN_X
                    : RIGHT_COLUMN_X;

            int initialY = BOT_START_Y + (i / 2 * BOT_ROW_HEIGHT);

            addLabelBot(
                    bot.getGeneratedHashForNameLabel(),
                    bot.getName(),
                    initialX,
                    initialY
            );

            i++;
        }
    }
}
