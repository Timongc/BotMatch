package workers;

import javafx.application.Platform;

import java.time.LocalTime;
import java.util.List;

import static workers.LabelTextModification.setText;

public class TimerThread {
    private static String time;

    public static void startTimeThread() {
        Platform.runLater(() -> {
            setTime(getStringTime(addMinutesToTime(5, getIntegerTime(getTime()))));
            setText("time", getStringTime(getIntegerTime(getTime())));
        });
    }

    public static void setTime(String toTime) {
        time = toTime;
    }
    public static String getTime() {
        return time;
    }
    public static List<Integer> getIntegerTime(String fromTime) {
        LocalTime parsedTime = LocalTime.parse(fromTime);

        return List.of(
                parsedTime.getHour(),
                parsedTime.getMinute()
        );
    }
    public static String getStringTime(List<Integer> fromTime) {
        return String.format("%02d:%02d", fromTime.get(0), fromTime.get(1));
    }
    public static List<Integer> addMinutesToTime(int minutesToAdd, List<Integer> timeConsumer) {
        int hours = timeConsumer.get(0);
        int minutes = timeConsumer.get(1);

        return List.of(
                hours + ((minutes + minutesToAdd) / 60),
                ((minutes + minutesToAdd) % 60));
    }
}
