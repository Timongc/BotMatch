import entity.Bot;
import javafx.application.Application;
import javafx.application.Platform;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Scene;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.VBox;
import javafx.stage.Stage;
import workers.BotCycle;

import java.time.LocalTime;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.concurrent.*;

import static workers.LabelTextModification.*;

public class BotMatchApplication extends Application {

    private ExecutorService executor;

    private static String time;
    public static List<Integer> getTime() {
        LocalTime parsedTime = LocalTime.parse(time);

        return List.of(
                parsedTime.getHour(),
                parsedTime.getMinute()
        );
    }
    public static String getTimeString(List<Integer> time) {
        return String.format("%02d:%02d", time.get(0), time.get(1));
    }
    private List<Integer> addMinutesToTime(int minutesToAdd, List<Integer> timeToAdd) {
        int hours = timeToAdd.get(0);
        int minutes = timeToAdd.get(1);

        return List.of(
                hours + ((minutes + minutesToAdd) / 60),
                ((minutes + minutesToAdd) % 60));
    }

    @Override
    public void start(Stage stage) {

        // Top structure
        Button button1 = new Button("-1m");
        Label shortText = new Label(time);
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
    public void stop() throws Exception {
        executor.shutdown();
    }

    public static void main(String[] args) {

        time = "06:00";

        launch(args);

/*        int a=4;
        Bot botCandidate;
        while (a>0) {
            a--;
            for (Bot bot : bots) {
                int candidateIndex = bot.findCandidate(bots);
                botCandidate = bots.get(candidateIndex);

                System.out.printf("%s is analyzing %s %n",
                        bot.toString(),
                        botCandidate.toString());

                if (bot.analyzeBeautyWhetherSendRequest(botCandidate)) {
                    bots.get(candidateIndex).addRequest(
                            bot.sendRequest(botCandidate));
                    System.out.printf("%s sent match-request to %s %n",
                            bot.toString(),
                            botCandidate.toString());
                    String pickupLine = bot.generateResponseToTheText(String.format("""
                            You are on a dating program and you found someone you would like to talk with - write first message.
                            Your personality: %s
                            Person's personality: %s
                            
                                        Rules:
                                        - Speak naturally, like a human.
                                        - Use simple everyday language.
                                        - Keep responses relatively short.
                            """, bot.getSummaryPersonality(), botCandidate.getSummaryPersonality())).getFirst();
                    System.out.printf("%s texted %s with message: %s %n",
                            bot.toString(),
                            botCandidate.toString(),
                            pickupLine);
                }
                else {
                    System.out.printf("%s don't like sending match-request to %s %n",
                            bot.toString(),
                            botCandidate.toString());
                }

                if (!bot.getReceivedRequestsWithSentStatus().isEmpty()) {
                    for (MatchRequest request : bot.getReceivedRequestsWithSentStatus()) {
                        if (bot.acceptedBeautyOfCandidate(request.sender)) {
                            request.requestStatus = MatchRequestStatus.ACCEPTED;
                            System.out.printf("%s accepted match-request from %s %n",
                                    request.recipient.toString(),
                                    request.sender.toString());
                        }
                        else {
                            request.requestStatus = MatchRequestStatus.REJECTED;
                            System.out.printf("%s rejected match-request from %s %n",
                                    request.recipient.toString(),
                                    request.sender.toString());
                        }
                    }
                }
                System.out.println();
            }
            System.out.println("--------------------------------------\n");
        }*/
    }

    private void startThreads() {
        List<Bot> initialBots = initializeBots();

        addInitialBotsToLabels(initialBots);

        ///
        executor = new ThreadPoolExecutor(0,
                Integer.MAX_VALUE,
                0L,
                TimeUnit.MILLISECONDS,
                new SynchronousQueue<>());

        List<Future<?>> threads = new ArrayList<>();

        Future<?> timerThread = executor.submit(() -> {
            try {
                while (!Thread.currentThread().isInterrupted()) {
                    Thread.sleep(1000);

                    Platform.runLater(() -> {
                        time = getTimeString(addMinutesToTime(5, getTime()));

                        setText("time", getTimeString(getTime()));
                    });
                }
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                System.out.println("Thread " + Thread.currentThread().getName() + " for timer stopped");
            }

        });

        for (Bot bot : initialBots) {
            Future<?> future = executor.submit(() -> BotCycle.cycle(bot));

            threads.add(future);
        }
        ///
    }

    private static List<Bot> initializeBots() {
        Bot jake = new Bot("Jake", List.of(4, 4, 2, 1), """
        Jake is 21 years old and male.
        He doesn't really have any profession, he just hangs out with friends.
        He likes active sports, mostly ping-pong.
        He doesn't have much money, generally earning it from part-time jobs.
        Currently, he works as a pizza delivery guy.""");

        Bot lisa = new Bot("Lisa", List.of(2, 2, 3, 4), """
        Lisa is 24 years old and female.
        She is a graphic designer, mostly enjoying drawing and photography.
        She has an average income, working remotely for a small design studio and occasionally taking freelance projects.
        She also has a small collection of vintage cameras.""");

        Bot natan = new Bot("Natan", List.of(1, 1, 2, 1), """
        Natan is 19 years old and male.
        He is a student, mostly enjoying gaming and basketball.
        He doesn't have a stable income, occasionally earning money by helping his parents and doing small online jobs.
        He loves competitive games.""");

        Bot roze = new Bot("Roze", List.of(3, 2, 3, 4), """
        Roze is 27 years old and female.
        She is a bartender, mostly enjoying traveling and socializing.
        She has a modest but stable income, mostly spending it on experiences and going out.
        She also has a pet cat named Milo.""");

        Bot denis = new Bot("Denis", List.of(2, 2, 3, 1), """
        Denis is 30 years old and male.
        He is a mechanic, mostly enjoying cars and fishing.
        He earns decent money working at a local garage, but he doesn't save much.
        He also enjoys fixing old motorcycles.""");

        return List.of(jake, lisa, natan, roze, denis);
    }

    private void addInitialBotsToLabels(List<Bot> bots) {
        for (Bot bot : bots) {
            addText(bot.getGeneratedHashForNameLabel(), bot.getName());
            addText(bot.getGeneratedHashForTextLabel(), "initial command of " + bot.getName());
        }
    }
}
