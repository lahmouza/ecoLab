package com.ecolab.config;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

import java.time.Duration;

/** Propriétés ecolab.jwt.* (application.yml), typées et validées au démarrage. */
@Validated
@ConfigurationProperties(prefix = "ecolab.jwt")
public record JwtProperties(
        @NotBlank String secret,   // Base64, >= 256 bits
        @NotNull Duration ttl,     // "1h" → Duration.ofHours(1)
        @NotBlank String issuer) {
}
