import config.DefaultBots;
import entity.Bot;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

public class BotPromptTest {

    @Test
    void aiApiInstructions_containBotPersonalityAndPartnerProfile() {
        List<Bot> bots = DefaultBots.defaultBots();
        Bot jake = bots.get(0);
        Bot lisa = bots.get(1);

        String instructions = Bot.aiApiInstructions(jake, lisa);

        assertTrue(instructions.startsWith("You are Jake,"));
        assertTrue(instructions.contains(jake.getSummaryPersonality().strip()));
        assertTrue(instructions.contains("Profile of Lisa"));
        assertTrue(instructions.contains(lisa.getSummaryPersonality().strip()));
        assertTrue(instructions.contains("text exactly like Jake would"));
    }

    @Test
    void chatPrompt_containsDialogueButNotInstructions() {
        List<Bot> bots = DefaultBots.defaultBots();
        Bot jake = bots.get(0);
        Bot lisa = bots.get(1);

        lisa.addInitialChatHistory(jake);
        lisa.chatHistory.add(List.of("Jake", "Hey, nice cameras!"));

        assertEquals(Bot.aiApiInstructions(lisa, jake), lisa.chatInstructionsForAi());
        assertEquals("Chat so far:" + System.lineSeparator()
                        + "Jake: Hey, nice cameras!" + System.lineSeparator()
                        + System.lineSeparator()
                        + "Write your next message to Jake.",
                lisa.chatPromptForAi("Write your next message to Jake."));
    }
}
