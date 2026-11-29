import config.Timetable;
import org.junit.jupiter.api.Test;
import workers.TimerThread;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

public class TimerThreadTest {

    @Test
    void findTimeInIntervals_returnsEmptyList_whenThereIsNoTimeInTimetable() {
        List<String> expectedResult = List.of();

        List<String> result = TimerThread.findTimeInIntervals(
                "08:30",
                Timetable.defaultTimetable().keySet());

        assertEquals(expectedResult, result);
    }
}
