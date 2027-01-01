package com.suivi.operations;

import io.github.cdimascio.dotenv.Dotenv;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

@SpringBootApplication
public class SuiviOperationsApplication {

    public static void main(String[] args) {
        loadLocalEnvironment();
        SpringApplication.run(SuiviOperationsApplication.class, args);
    }

    /**
     * Charge .env uniquement pour le développement local.
     * En production, les variables doivent être configurées dans la plateforme
     * d'hébergement ou injectées par Docker.
     */
    private static void loadLocalEnvironment() {
        Dotenv dotenv = Dotenv.configure()
                .ignoreIfMissing()
                .ignoreIfMalformed()
                .load();

        dotenv.entries().forEach(entry -> {
            if (System.getenv(entry.getKey()) == null) {
                System.setProperty(entry.getKey(), entry.getValue());
            }
        });
    }
}
