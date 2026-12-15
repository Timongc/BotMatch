package config;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class Timetable {
    public static HashMap<List<String>, String> defaultTimetable() {
        /*return new HashMap<>(Map.of(
                List.of("00:00", "06:00"), "sleeping",
                List.of("06:00", "08:00"), "morning routine",
                List.of("09:00", "10:00"), "going to X",
                List.of("10:00", "18:00"), "hard-working",
                List.of("18:00", "19:00"), "going home",
                List.of("19:30", "20:00"), "time on dating program",
                List.of("21:30", "22:00"), "preparing to sleeping",
                List.of("22:00", "00:00"), "sleeping"
        ));*/

        return new HashMap<>(Map.of(
                List.of("20:00", "21:00"), "checking dating program"
        ));
    }

    public static HashMap<List<String>, String> thirtyMinutesFromTwelve() {
        return new HashMap<>(Map.of(
                List.of("12:00", "12:30"), "checking dating program"
        ));
    }

    public static HashMap<List<String>, String> sixtyMinutesFromFifteen() {
        return new HashMap<>(Map.of(
                List.of("15:00", "16:00"), "checking dating program"
        ));
    }

    public static HashMap<List<String>, String> thirtyMinutesFromSixteen() {
        return new HashMap<>(Map.of(
                List.of("16:00", "16:30"), "checking dating program"
        ));
    }

    public static HashMap<List<String>, String> ninetyMinutesFromSeventeen() {
        return new HashMap<>(Map.of(
                List.of("17:00", "18:30"), "checking dating program"
        ));
    }

    public static final String DATING_PROGRAM_COMMAND = "checking dating program";

    /**
     * Parses intervals for checking dating program, f.e. "12:00-12:30, 20:00-21:00".
     * Throws IllegalArgumentException with readable message if text is wrong.
     */
    public static HashMap<List<String>, String> parseDatingProgramIntervals(String text) {
        HashMap<List<String>, String> timetable = new HashMap<>();
        if (text == null || text.isBlank()) {
            throw new IllegalArgumentException("timetable is empty, example: 12:00-12:30, 20:00-21:00");
        }
        for (String part : text.split(",")) {
            String[] edges = part.trim().split("-");
            if (edges.length != 2) {
                throw new IllegalArgumentException("wrong interval '" + part.trim() + "', example: 12:00-12:30");
            }
            List<String> interval = List.of(normalizeTime(edges[0]), normalizeTime(edges[1]));
            timetable.put(interval, DATING_PROGRAM_COMMAND);
        }
        return timetable;
    }

    // "12:00-12:30, 20:00-21:00", sorted by start
    public static String formatIntervals(HashMap<List<String>, String> timetable) {
        List<List<String>> intervals = new ArrayList<>(timetable.keySet());
        intervals.sort((a, b) -> a.get(0).compareTo(b.get(0)));

        List<String> parts = new ArrayList<>();
        for (List<String> interval : intervals) {
            parts.add(interval.get(0) + "-" + interval.get(1));
        }
        return String.join(", ", parts);
    }

    // "9:5" -> "09:05", checks range
    private static String normalizeTime(String time) {
        String[] parts = time.trim().split(":");
        try {
            if (parts.length != 2) {
                throw new NumberFormatException();
            }
            int hours = Integer.parseInt(parts[0].trim());
            int minutes = Integer.parseInt(parts[1].trim());
            if (hours < 0 || hours > 23 || minutes < 0 || minutes > 59) {
                throw new NumberFormatException();
            }
            return String.format("%02d:%02d", hours, minutes);
        } catch (NumberFormatException e) {
            throw new IllegalArgumentException("wrong time '" + time.trim() + "', use HH:MM (00:00 - 23:59)");
        }
    }
}
