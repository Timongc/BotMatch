package workers;

import config.OneTick;
import javafx.application.Platform;

import java.util.Arrays;
import java.util.Collection;
import java.util.List;
import java.util.concurrent.atomic.AtomicBoolean;

import static workers.LabelTextModification.setText;

public class TimerThread {
    private static String time;
    public static final AtomicBoolean isTimeActivated = new AtomicBoolean(false);
    private static final Object lock = new Object();

    public static void startTimeThread() {
        synchronized (lock) {
            try {
                while (!isTimeActivated.get()) {
                    lock.wait();
                }
            } catch (InterruptedException e) {
                System.out.println("Timer thread, something interrupted lock");
            }
        }

        if (isTimeActivated.get()) {
            Platform.runLater(() -> {
                setTime(getStringTime(addMinutesToTime(OneTick.TICK_APP_MINUTES, getIntegerTime(getTime()))));
                setText("time", getStringTime(getIntegerTime(getTime())));
            });
        }
        else {
            System.out.println("Time is frozen now, isTimeActivated is " + isTimeActivated.get());
        }
    }

    public static void reactivateTimer() {
        synchronized (lock) {
            isTimeActivated.set(true);
            lock.notifyAll();
        }
        Platform.runLater(() -> setText("timerStatus", isTimeActivated.toString()));
    }

    public static void stopTimer() {
        synchronized (lock) {
            isTimeActivated.set(false);
        }
        Platform.runLater(() -> setText("timerStatus", isTimeActivated.toString()));
    }

    public static void setTime(String toTime) {
        List<Integer> toTimeInteger = getIntegerTime(toTime);
        toTime = getStringTime(List.of(
                toTimeInteger.get(0) % 24,
                toTimeInteger.get(1)));
        time = toTime;
    }
    public static String getTime() {
        return time;
    }
    public static List<Integer> getIntegerTime(String fromTime) {
        return Arrays.stream(fromTime.split(":"))
                .map(Integer::parseInt)
                .toList();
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

    public static boolean timeInInterval(String timeToCheck, List<String> timeEdges) {
        List<Integer> timeToCheckInt = getIntegerTime(timeToCheck);
        List<List<Integer>> timeEdgesInt = List.of(
                getIntegerTime(timeEdges.get(0)),
                getIntegerTime(timeEdges.get(1))
        );
        Integer timeToCheckInMinutes = (timeToCheckInt.get(0) * 60) + timeToCheckInt.get(1);
        List<Integer> timeEdgesInMinutes = List.of(
                (timeEdgesInt.get(0).get(0) * 60) + timeEdgesInt.get(0).get(1),
                (timeEdgesInt.get(1).get(0) * 60) + timeEdgesInt.get(1).get(1)
        );
        if (timeToCheckInMinutes.compareTo(timeEdgesInMinutes.get(0)) < 0) {
            return false;
        }
        if (timeToCheckInMinutes.compareTo(timeEdgesInMinutes.get(1)) > 0) {
            return false;
        }

        return true;
    }

    public static Integer convertStringTimeToMinutes(String timeToConvert) {
        List<Integer> integerTimeToConvert = getIntegerTime(timeToConvert);
        return (integerTimeToConvert.get(0) * 60) + integerTimeToConvert.get(1);
    }

    public static List<String> findTimeInIntervals(String timeToFind, Collection<List<String>> intervals) {
        for (List<String> edges : intervals) {
            if (TimerThread.timeInInterval(timeToFind, edges)) {
                return edges;
            }
        }
        return List.of();
    }
}
