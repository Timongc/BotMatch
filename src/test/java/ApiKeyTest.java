import config.ApiKey;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

public class ApiKeyTest {

    @Test
    void clean_removesWhatGetsIntoKeyByMistake() {
        assertEquals("sk-proj-abc123", ApiKey.clean("  sk-proj-abc123\r\n"));
        assertEquals("sk-proj-abc123", ApiKey.clean("﻿sk-proj-abc123"));
        assertEquals("sk-proj-abc123", ApiKey.clean("\"sk-proj-abc123\""));
        assertEquals("sk-proj-abc123", ApiKey.clean("'sk-proj-abc123'"));
        assertEquals("sk-proj-abc123", ApiKey.clean("OPENAI_API_KEY=sk-proj-abc123"));
        assertNull(ApiKey.clean("   "));
        assertNull(ApiKey.clean(null));
    }

    @Test
    void masked_showsOnlyBeginningAndEnd() {
        assertEquals("sk-pr...wxyz", ApiKey.masked("sk-proj-1234567890abcdefwxyz"));
        assertEquals("***", ApiKey.masked("short"));
    }
}
