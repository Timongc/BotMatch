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
    void acceptedBeautyOfCandidate_comparesWithIdealCandidateElo_whichFallsThroughTime() {
        Bot roze = new Bot("Roze", 1200, "");
        Bot natan = new Bot("Natan", 800, "");

        assertFalse(roze.acceptedBeautyOfCandidate(natan));

        // 400 elo at 30 per hour -> after 13h20m Roze accepts Natan
        roze.decayIdealCandidateElo(13 * 60);
        assertFalse(roze.acceptedBeautyOfCandidate(natan));
        roze.decayIdealCandidateElo(20);
        assertTrue(roze.acceptedBeautyOfCandidate(natan));

        roze.resetIdealCandidateElo();
        assertEquals(1200, roze.getIdealCandidateElo());
    }

    @Test
    void decayIdealCandidateElo_doesNotFallBelowMinimum() {
        Bot natan = new Bot("Natan", 100, "");

        natan.decayIdealCandidateElo(24 * 60);

        assertEquals(Bot.MIN_IDEAL_ELO, natan.getIdealCandidateElo());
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
