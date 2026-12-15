package entity;

/**
 * One line of chat between two bots at app-time (minutes since day 1, 00:00).
 * sender is null for events of chat (accepted request, decisions, dating/blocking).
 */
public record ChatMessage(long appMinutes, String sender, String text) {
    public boolean isEvent() {
        return sender == null;
    }
}
