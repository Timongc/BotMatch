package entity;

// one action or notification of bot at app-time (minutes since day 1, 00:00)
public record HistoryEntry(long appMinutes, String text) {
}
