package com.ecolab.config;

import jakarta.validation.constraints.NotEmpty;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

import java.util.List;

/** Propriétés ecolab.cors.* : origines autorisées à appeler l'API depuis un navigateur. */
@Validated
@ConfigurationProperties(prefix = "ecolab.cors")
public record CorsProperties(@NotEmpty List<String> allowedOrigins) {
}
