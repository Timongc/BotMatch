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
    private static volatile String cachedSource;

    public static String getApiKey() {
        if (cachedKey != null) {
            return cachedKey;
        }

        String source = "environment variable " + ENV_VARIABLE;
        String key = clean(System.getenv(ENV_VARIABLE));
        if (key == null) {
            source = "file " + KEY_FILE.toAbsolutePath().normalize();
            key = clean(readKeyFile());
        }
        if (key == null) {
            throw new IllegalStateException("OpenAI API key is not set (" + ENV_VARIABLE + "), see README.md");
        }
        if (key.contains("...") || key.contains("your key")) {
            throw new IllegalStateException("OpenAI API key from " + source
                    + " is the example from README.md, put your real key there");
        }

        cachedKey = key;
        cachedSource = source;
        System.out.println("OpenAI API key " + masked(key) + " is taken from " + source);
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

    /**
     * For the start screen, f.e. "Using OpenAI API key sk-pr...abcd from environment variable OPENAI_API_KEY"
     * or the reason why there is no key.
     */
    public static String describe() {
        try {
            String key = getApiKey();
            return "Using OpenAI API key " + masked(key) + " from " + cachedSource;
        } catch (IllegalStateException e) {
            return e.getMessage();
        }
    }

    // first 5 and last 4 symbols, enough to compare with the key on platform.openai.com
    public static String masked(String key) {
        if (key.length() <= 12) {
            return "***";
        }
        return key.substring(0, 5) + "..." + key.substring(key.length() - 4);
    }

    /**
     * Removes what often gets into the key by mistake: spaces, new lines, BOM (Notepad), quotes,
     * "OPENAI_API_KEY=" prefix. Returns null for empty key.
     */
    public static String clean(String key) {
        if (key == null) {
            return null;
        }
        String cleaned = key.replace("﻿", "").strip();
        if (cleaned.startsWith(ENV_VARIABLE + "=")) {
            cleaned = cleaned.substring(ENV_VARIABLE.length() + 1).strip();
        }
        if (cleaned.length() >= 2
                && (cleaned.startsWith("\"") && cleaned.endsWith("\"")
                || cleaned.startsWith("'") && cleaned.endsWith("'"))) {
            cleaned = cleaned.substring(1, cleaned.length() - 1).strip();
        }
        return cleaned.isEmpty() ? null : cleaned;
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
