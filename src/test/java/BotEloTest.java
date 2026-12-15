import entity.Bot;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

public class BotEloTest {

    @Test
    void updateElo_evaluatedGainsAndEvaluatorLoses_whenEvaluatedWasLiked() {
        Bot jake = new Bot("Jake", 1000, "");
        Bot lisa = new Bot("Lisa", 1000, "");

        Bot.updateElo(jake, lisa, true);

        assertEquals(1016, lisa.getElo());
        assertEquals(984, jake.getElo());
    }

    @Test
    void updateElo_evaluatedLoses_whenEvaluatedWasRejected() {
        Bot jake = new Bot("Jake", 1000, "");
        Bot lisa = new Bot("Lisa", 1000, "");

        Bot.updateElo(lisa, jake, false);

        assertEquals(984, jake.getElo());
        assertEquals(1016, lisa.getElo());
    }

    @Test
    void acceptedBeautyOfCandidate_usesEloTolerance() {
        Bot roze = new Bot("Roze", 1200, "");
        Bot denis = new Bot("Denis", 1200 - Bot.ELO_TOLERANCE, "");
        Bot natan = new Bot("Natan", 1200 - Bot.ELO_TOLERANCE - 1, "");

        assertTrue(roze.acceptedBeautyOfCandidate(denis));
        assertFalse(roze.acceptedBeautyOfCandidate(natan));
    }

    @Test
    void findCandidate_skipsSelfBlockedAndDatingBots() {
        Bot jake = new Bot("Jake", 1000, "");
        Bot lisa = new Bot("Lisa", 1000, "");
        Bot roze = new Bot("Roze", 1000, "");
        Bot denis = new Bot("Denis", 1000, "");
        List<Bot> bots = List.of(jake, lisa, roze, denis);

        lisa.blockedBots.add(jake);
        roze.isDating = true;

        for (int i = 0; i < 50; i++) {
            assertEquals(3, jake.findCandidate(bots));
        }

        denis.isDating = true;
        assertEquals(-1, jake.findCandidate(bots));
    }
}
