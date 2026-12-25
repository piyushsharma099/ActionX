package com.actionx;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.data.jpa.repository.config.EnableJpaAuditing;
import java.io.File;
import java.nio.file.Files;
import java.util.List;

import org.springframework.boot.autoconfigure.domain.EntityScan;
import org.springframework.data.jpa.repository.config.EnableJpaRepositories;

@SpringBootApplication
@EnableJpaAuditing
@EntityScan(basePackages = "com.actionx")
@EnableJpaRepositories(basePackages = "com.actionx")
public class ActionXApplication {
    private static final Logger log = LoggerFactory.getLogger(ActionXApplication.class);

    public static void main(String[] args) {
        loadDotEnv();
        SpringApplication.run(ActionXApplication.class, args);
    }

    private static void loadDotEnv() {
        File envFile = new File(".env");
        if (!envFile.exists()) {
            envFile = new File("../.env");
        }
        if (envFile.exists() && !envFile.getName().endsWith(".example")) {
            try {
                int loadedCount = 0;
                List<String> lines = Files.readAllLines(envFile.toPath());
                for (String line : lines) {
                    line = line.trim();
                    if (line.isEmpty() || line.startsWith("#")) continue;
                    int eqIdx = line.indexOf('=');
                    if (eqIdx > 0) {
                        String key = line.substring(0, eqIdx).trim();
                        String val = line.substring(eqIdx + 1).trim();
                        if (System.getProperty(key) == null && System.getenv(key) == null && !val.isEmpty()) {
                            System.setProperty(key, val);
                            loadedCount++;
                        }
                    }
                }
                log.info("Successfully loaded {} runtime environment properties from {}", loadedCount, envFile.getAbsolutePath());
            } catch (Exception e) {
                log.warn("Could not load .env file: {}", e.getMessage());
            }
        } else {
            log.info("No runtime .env file found (.env.example is ignored as template). Relying on system environment variables.");
        }
    }
}
