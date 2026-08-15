package com.example.studentmarketplace;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.core.env.Environment;

@SpringBootApplication
public class StudentMarketPlaceApplication {

    public static void main(String[] args) {

        SpringApplication app =
                new SpringApplication(StudentMarketPlaceApplication.class);

        app.addListeners(event -> {

            if (event instanceof org.springframework.boot.context.event.ApplicationEnvironmentPreparedEvent envEvent) {

                Environment env = envEvent.getEnvironment();

                String mongoUri = env.getProperty("MONGODB_URI");

                if (mongoUri == null || mongoUri.isBlank()) {
                    System.out.println(">>> MONGODB_URI = MISSING");
                } else {
                    System.out.println(">>> MONGODB_URI = SET");
                }
            }
        });

        app.run(args);
    }
}