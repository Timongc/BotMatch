package config;

import java.io.FileInputStream;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.Properties;

public class ApiKey {
    public static String getApiKey() {
        /*
        Properties properties = new Properties();

        try (FileInputStream input = new FileInputStream("src/main/resources/application.yaml")) {
            properties.load(input);
        } catch (IOException e) {
            e.printStackTrace();
        }

        return properties.getProperty("OPENAI_API_KEY");
        */

        Path path = Paths.get("../sensitiveDate/BotMatch/OpenAIApiKey.txt");

        try {
            return Files.readString(path);
        } catch (IOException e) {
            System.out.println("OpenAIApiKey is not found");
        }
        return null;
    }
}
