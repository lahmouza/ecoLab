package com.ecolab.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.time.Clock;

/**
 * Horloge injectable : le code demande l'heure à ce bean plutôt qu'à Instant.now(),
 * ce qui permet aux tests de fixer l'heure (Clock.fixed). Réutilisé par le scheduler (étape 5).
 */
@Configuration
public class TimeConfig {

    @Bean
    Clock clock() {
        return Clock.systemUTC();
    }
}
