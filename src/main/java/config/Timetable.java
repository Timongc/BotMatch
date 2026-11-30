package config;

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
}
