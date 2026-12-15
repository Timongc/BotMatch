package workers;

import entity.Bot;
import entity.ChatMessage;
import javafx.application.Platform;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * All chats between pairs of bots, to show them in ChatWindow.
 * Pair name is "sender - recipient" of the accepted match-request, f.e. "Jake - Lisa".
 * Like History, everything is saved with app-time and is added only while time is activated.
 */
public class ChatLog {

    // insertion order = order in which chats started
    private static final Map<String, List<ChatMessage>> chats = new LinkedHashMap<>();
    private static final Map<String, Long> chatStartMinutes = new LinkedHashMap<>();

    // first message was written when request was sent, chat starts when request is accepted
    public static void startChat(Bot sender, Bot recipient, long firstMessageMinutes, String firstMessage) {
        TimerThread.runWhenTimeActivated(() -> {
            synchronized (chats) {
                String pair = pairName(sender, recipient);
                List<ChatMessage> messages = new ArrayList<>();
                messages.add(new ChatMessage(firstMessageMinutes, sender.getName(), firstMessage));
                messages.add(new ChatMessage(TimerThread.getAppMinutes(), null,
                        recipient.getName() + " accepted match-request"));
                chats.put(pair, messages);
                chatStartMinutes.put(pair, TimerThread.getAppMinutes());
            }
        });
        changed();
    }

    public static void addMessage(Bot sender, Bot partner, String text) {
        add(sender, partner, sender.getName(), text);
    }

    public static void addEvent(Bot bot, Bot partner, String text) {
        add(bot, partner, null, text);
    }

    // pairs whose chat already started at appMinutes
    public static List<String> pairs(long appMinutes) {
        synchronized (chats) {
            List<String> result = new ArrayList<>();
            for (Map.Entry<String, Long> entry : chatStartMinutes.entrySet()) {
                if (entry.getValue() <= appMinutes) {
                    result.add(entry.getKey());
                }
            }
            return result;
        }
    }

    // messages of pair that were written not later than appMinutes
    public static List<ChatMessage> messages(String pair, long appMinutes) {
        synchronized (chats) {
            List<ChatMessage> messages = chats.get(pair);
            if (messages == null) {
                return List.of();
            }
            return messages.stream().filter(m -> m.appMinutes() <= appMinutes).toList();
        }
    }

    // pair name is written as in chat that exists already (Jake - Lisa and Lisa - Jake is one chat)
    private static String pairName(Bot a, Bot b) {
        String reversed = b.getName() + " - " + a.getName();
        return chats.containsKey(reversed) ? reversed : a.getName() + " - " + b.getName();
    }

    private static void add(Bot bot, Bot partner, String sender, String text) {
        TimerThread.runWhenTimeActivated(() -> {
            synchronized (chats) {
                chats.computeIfAbsent(pairName(bot, partner), k -> new ArrayList<>())
                        .add(new ChatMessage(TimerThread.getAppMinutes(), sender, text));
            }
        });
        changed();
    }

    private static void changed() {
        Platform.runLater(ChatWindow::refreshIfOpen);
    }

    // for tests
    static void clear() {
        synchronized (chats) {
            chats.clear();
            chatStartMinutes.clear();
        }
    }
}
