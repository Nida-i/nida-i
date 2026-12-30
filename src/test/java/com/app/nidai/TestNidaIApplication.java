package com.app.nidai;

import org.springframework.boot.SpringApplication;

/**
 * Lance l'application en local avec un PostgreSQL éphémère (Testcontainers).
 * <p>
 * Les données de démo sont chargées.
 * Usage : {@code ./mvnw spring-boot:test-run} (Docker doit être joignable).
 */
public class TestNidaIApplication {

    public static void main(String[] args) {
        System.setProperty("app.demo-data.enabled", "true");
        SpringApplication.from(NidaIApplication::main)
                .with(TestcontainersConfiguration.class)
                .run(args);
    }
}
