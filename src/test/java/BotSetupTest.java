import config.DefaultBots;
import config.Timetable;
import entity.Bot;
import org.junit.jupiter.api.Test;
import workers.BotSetupScreen;
import workers.BotSetupScreen.BotDraft;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

public class BotSetupTest {

    private static final String BIO = "Anna is 25 years old and female.";

    @Test
    void validate_acceptsCorrectBot() {
        assertNull(BotSetupScreen.validate("Anna", "1000", BIO, "12:00-12:30, 20:00-21:00", List.of("Jake")));
    }

    @Test
    void validate_returnsReadableErrors() {
        assertEquals("name is empty", BotSetupScreen.validate(" ", "1000", BIO, "12:00-12:30", List.of()));
        assertEquals("bot with name Jake already exists",
                BotSetupScreen.validate("Jake", "1000", BIO, "12:00-12:30", List.of("jake")));
        assertEquals("name can contain only letters and digits",
                BotSetupScreen.validate("An na", "1000", BIO, "12:00-12:30", List.of()));
        assertEquals("elo has to be an integer", BotSetupScreen.validate("Anna", "abc", BIO, "12:00-12:30", List.of()));
        assertEquals("elo has to be from 0 to 3000", BotSetupScreen.validate("Anna", "5000", BIO, "12:00-12:30", List.of()));
        assertEquals("bio is empty", BotSetupScreen.validate("Anna", "1000", "", "12:00-12:30", List.of()));
        assertNotNull(BotSetupScreen.validate("Anna", "1000", BIO, "25:00-26:00", List.of()));
        assertNotNull(BotSetupScreen.validate("Anna", "1000", BIO, "12:00", List.of()));
    }

    @Test
    void validate_allowsMaximumSixBots() {
        List<String> six = List.of("A", "B", "C", "D", "E", "F");
        assertEquals("maximum 6 bots", BotSetupScreen.validate("Anna", "1000", BIO, "12:00-12:30", six));
    }

    @Test
    void parseDatingProgramIntervals_normalizesTimes() {
        var timetable = Timetable.parseDatingProgramIntervals(" 9:00-9:30 ,20:00-21:00");

        assertEquals("09:00-09:30, 20:00-21:00", Timetable.formatIntervals(timetable));
        assertEquals(Timetable.DATING_PROGRAM_COMMAND, timetable.get(List.of("09:00", "09:30")));
    }

    @Test
    void draft_fromDefaultBot_createsTheSameBot() {
        Bot lisa = DefaultBots.defaultBots().get(1);

        Bot copy = BotDraft.fromBot(lisa).toBot();

        assertEquals(lisa.getName(), copy.getName());
        assertEquals(lisa.getElo(), copy.getElo());
        assertEquals(lisa.getSummaryPersonality(), copy.getSummaryPersonality());
        assertEquals(lisa.timetable, copy.timetable);
    }
}
