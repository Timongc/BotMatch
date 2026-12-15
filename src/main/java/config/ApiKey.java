package config;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;

/**
 * OpenAI api key. Searched in this order:
 * 1. environment variable OPENAI_API_KEY (recommended, see README.md)
 * 2. file ../sensitiveDate/BotMatch/OpenAIApiKey.txt (relative to the folder app is started from)
 * Key is never stored inside the project, so it can't be committed by mistake.
 */
public class ApiKey {
    public static final String ENV_VARIABLE = "OPENAI_API_KEY";
    public static final Path KEY_FILE = Paths.get("../sensitiveDate/BotMatch/OpenAIApiKey.txt");

    private static volatile String cachedKey;

    public static String getApiKey() {
        if (cachedKey != null) {
            return cachedKey;
        }

        String key = System.getenv(ENV_VARIABLE);
        if (key == null || key.isBlank()) {
            key = readKeyFile();
        }
        if (key == null || key.isBlank()) {
            throw new IllegalStateException("OpenAI API key is not set (" + ENV_VARIABLE + "), see README.md");
        }

        cachedKey = key.strip();
        return cachedKey;
    }

    public static boolean isConfigured() {
        try {
            getApiKey();
            return true;
        } catch (IllegalStateException e) {
            return false;
        }
    }

    private static String readKeyFile() {
        if (!Files.exists(KEY_FILE)) {
            return null;
        }
        try {
            return Files.readString(KEY_FILE);
        } catch (IOException e) {
            System.out.println("OpenAI api key file can't be read: " + KEY_FILE.toAbsolutePath());
            return null;
        }
    }
}
