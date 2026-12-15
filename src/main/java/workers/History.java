package workers;

import entity.Bot;
import entity.HistoryEntry;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * All actions and notifications of bots with app-time, so ui can show how app looked at any moment.
 * Entries of every bot are in chronological order.
 */
public class History {

    private static final Map<String, List<HistoryEntry>> actions = new ConcurrentHashMap<>();
    private static final Map<String, List<HistoryEntry>> notifications = new ConcurrentHashMap<>();

    public static void addAction(Bot bot, long appMinutes, String text) {
        add(actions, bot, appMinutes, text);
    }

    public static void addNotification(Bot bot, long appMinutes, String text) {
        add(notifications, bot, appMinutes, text);
    }

    // newest first, only entries that happened not later than appMinutes
    public static List<String> lastActions(Bot bot, long appMinutes, int count) {
        return last(actions, bot, appMinutes, count);
    }

    public static List<String> lastNotifications(Bot bot, long appMinutes, int count) {
        return last(notifications, bot, appMinutes, count);
    }

    // text of the latest action or null
    public static String lastActionText(Bot bot) {
        List<HistoryEntry> entries = actions.get(bot.getName());
        if (entries == null) {
            return null;
        }
        synchronized (entries) {
            return entries.isEmpty() ? null : entries.getLast().text();
        }
    }

    private static void add(Map<String, List<HistoryEntry>> history, Bot bot, long appMinutes, String text) {
        List<HistoryEntry> entries = history.computeIfAbsent(bot.getName(), k -> new ArrayList<>());
        synchronized (entries) {
            entries.add(new HistoryEntry(appMinutes, text));
        }
    }

    private static List<String> last(Map<String, List<HistoryEntry>> history, Bot bot, long appMinutes, int count) {
        List<String> result = new ArrayList<>();
        List<HistoryEntry> entries = history.get(bot.getName());
        if (entries == null) {
            return result;
        }
        synchronized (entries) {
            for (int i = entries.size() - 1; i >= 0 && result.size() < count; i--) {
                if (entries.get(i).appMinutes() <= appMinutes) {
                    result.add(entries.get(i).text());
                }
            }
        }
        return result;
    }
}
