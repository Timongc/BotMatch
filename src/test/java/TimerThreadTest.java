import config.Timetable;
import org.junit.jupiter.api.Test;
import workers.TimerThread;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

public class TimerThreadTest {

    @Test
    void findTimeInIntervals_returnsEmptyList_whenThereIsNoTimeInTimetable() {
        List<String> expectedResult = List.of();

        List<String> result = TimerThread.findTimeInIntervals(
                "08:30",
                Timetable.defaultTimetable().keySet());

        assertEquals(expectedResult, result);
    }

    @Test
    void timeInInterval_supportsIntervalsThroughMidnight() {
        assertTrue(TimerThread.timeInInterval("23:30", List.of("22:00", "00:00")));
        assertTrue(TimerThread.timeInInterval("00:00", List.of("22:00", "00:00")));
        assertFalse(TimerThread.timeInInterval("21:30", List.of("22:00", "00:00")));
        assertTrue(TimerThread.timeInInterval("12:30", List.of("12:00", "12:30")));
        assertFalse(TimerThread.timeInInterval("13:00", List.of("12:00", "12:30")));
    }

    @Test
    void minutesToDayTime_showsDayAndTime() {
        assertEquals("Day 1 11:00", TimerThread.minutesToDayTime(11 * 60));
        assertEquals("Day 2 00:30", TimerThread.minutesToDayTime(24 * 60 + 30));
    }
}
