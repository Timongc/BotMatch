package workers;

import config.OneTick;
import entity.Bot;
import javafx.application.Platform;

import java.util.*;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.stream.Collectors;

/**
 * App clock.
 * <p>
 * Time moves forward by one tick (OneTick.TICK_APP_MINUTES) only when:
 * - user didn't stop time (isTimeActivated), and
 * - every active bot finished its step for the current tick (e.g. got its AI response).
 * So time never goes further while app waits for AI.
 * <p>
 * While user stopped time, bots are blocked before any visible change (see runWhenTimeActivated / checkpoint),
 * so nothing happens with bots. An AI response that arrives during the stop is shown after reactivation.
 * <p>
 * While time is stopped user can look at the past: viewedMinutes (null = live).
 */
public class TimerThread {
    // user-controlled: false - time is stopped and nothing happens with bots
    public static final AtomicBoolean isTimeActivated = new AtomicBoolean(false);
    private static final Object lock = new Object();

    // app-minutes since day 1, 00:00
    private static volatile long appMinutes;
    private static long startMinutes;
    private static long tick = 0;

    private static final Set<Bot> activeBots = new LinkedHashSet<>();
    private static final Set<Bot> finishedBots = new HashSet<>();

    // moment user is looking at while time is stopped, null - live
    private static volatile Long viewedMinutes = null;

    // ---------- clock thread ----------

    /**
     * One run of the scheduled timer: waits until time can go further and moves it by one tick.
     * Scheduled with fixed delay, so one tick lasts at least OneTick.TICK_MILLISECONDS.
     */
    public static void startTimeThread() {
        synchronized (lock) {
            try {
                while (!isTimeActivated.get() || !finishedBots.containsAll(activeBots)) {
                    lock.wait();
                }
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                System.out.println("Timer thread was interrupted");
                return;
            }
            appMinutes += OneTick.TICK_APP_MINUTES;
            tick++;
            finishedBots.clear();
            lock.notifyAll();
        }
        refreshUi();
    }

    // ---------- bots ----------

    public static void registerBot(Bot bot) {
        synchronized (lock) {
            activeBots.add(bot);
            lock.notifyAll();
        }
    }

    // bot is in finished state (dating) - time doesn't wait for it anymore
    public static void unregisterBot(Bot bot) {
        synchronized (lock) {
            activeBots.remove(bot);
            finishedBots.remove(bot);
            lock.notifyAll();
        }
        refreshStatus();
    }

    /**
     * Blocks until there is a tick newer than lastTick and time is activated. Returns that tick.
     */
    public static long awaitNextTick(long lastTick) throws InterruptedException {
        synchronized (lock) {
            while (tick <= lastTick || !isTimeActivated.get()) {
                lock.wait();
            }
            return tick;
        }
    }

    // tick bots are doing their step for now
    public static long getCurrentTick() {
        synchronized (lock) {
            return tick;
        }
    }

    public static void finishStep(Bot bot) {
        synchronized (lock) {
            finishedBots.add(bot);
            lock.notifyAll();
        }
        refreshStatus();
    }

    /**
     * Blocks while time is stopped by user.
     */
    public static void checkpoint() throws InterruptedException {
        synchronized (lock) {
            while (!isTimeActivated.get()) {
                lock.wait();
            }
        }
    }

    /**
     * Runs action only while time is activated: user can't stop time in the middle of it,
     * and nothing runs after user stopped time. Action must be short.
     */
    public static void runWhenTimeActivated(Runnable action) {
        synchronized (lock) {
            try {
                while (!isTimeActivated.get()) {
                    lock.wait();
                }
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                return;
            }
            action.run();
        }
    }

    // sleep for visual delays, bot is blocked afterwards while time is stopped
    public static void sleep(long milliseconds) throws InterruptedException {
        Thread.sleep(milliseconds);
        checkpoint();
    }

    // ---------- user controls ----------

    public static void reactivateTimer() {
        synchronized (lock) {
            viewedMinutes = null;
            isTimeActivated.set(true);
            lock.notifyAll();
        }
        refreshUi();
    }

    public static void stopTimer() {
        synchronized (lock) {
            isTimeActivated.set(false);
        }
        refreshStatus();
    }

    /**
     * Moves viewed moment while time is stopped. Can't go before start of app or after the last moment.
     */
    public static void moveViewedTime(int minutes) {
        if (isTimeActivated.get()) {
            return;
        }
        long now = appMinutes;
        long viewed = viewedMinutes == null ? now : viewedMinutes;
        long newViewed = Math.max(startMinutes, Math.min(now, viewed + minutes));

        viewedMinutes = newViewed == now ? null : newViewed;
        refreshUi();
    }

    // ---------- time ----------

    public static void setTime(String toTime) {
        appMinutes = convertStringTimeToMinutes(toTime) % (24 * 60);
        startMinutes = appMinutes;
    }

    // "HH:mm" of current app-time
    public static String getTime() {
        return minutesToTime(appMinutes);
    }

    public static long getAppMinutes() {
        return appMinutes;
    }

    // moment that has to be shown in ui
    public static long getShownMinutes() {
        Long viewed = viewedMinutes;
        return viewed == null ? appMinutes : viewed;
    }

    public static boolean isViewingPast() {
        return viewedMinutes != null;
    }

    public static String minutesToTime(long minutes) {
        long minutesOfDay = minutes % (24 * 60);
        return getStringTime(List.of((int) (minutesOfDay / 60), (int) (minutesOfDay % 60)));
    }

    // "Day 1 11:00"
    public static String minutesToDayTime(long minutes) {
        return "Day " + (minutes / (24 * 60) + 1) + " " + minutesToTime(minutes);
    }

    public static String statusText() {
        synchronized (lock) {
            StringBuilder status = new StringBuilder(isTimeActivated.get() ? "running" : "stopped");

            List<String> waitingFor = activeBots.stream()
                    .filter(b -> !finishedBots.contains(b))
                    .map(Bot::getName)
                    .collect(Collectors.toList());
            if (!waitingFor.isEmpty()) {
                status.append(" | waiting for: ").append(String.join(", ", waitingFor));
            }
            if (viewedMinutes != null) {
                status.append(" | viewing past, latest moment: ").append(minutesToDayTime(appMinutes));
            }
            return status.toString();
        }
    }

    private static void refreshStatus() {
        Platform.runLater(LabelTextModification::refreshStatus);
    }

    private static void refreshUi() {
        Platform.runLater(LabelTextModification::refreshAll);
    }

    // ---------- helpers ----------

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

    /**
     * Interval [start, end], both included. Supports intervals through midnight, e.g. 22:00-00:00.
     */
    public static boolean timeInInterval(String timeToCheck, List<String> timeEdges) {
        int time = convertStringTimeToMinutes(timeToCheck);
        int start = convertStringTimeToMinutes(timeEdges.get(0));
        int end = convertStringTimeToMinutes(timeEdges.get(1));

        if (start <= end) {
            return time >= start && time <= end;
        }
        return time >= start || time <= end;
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
