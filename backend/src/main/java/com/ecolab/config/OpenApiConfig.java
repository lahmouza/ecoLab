package com.ecolab.config;

import io.swagger.v3.oas.annotations.OpenAPIDefinition;
import io.swagger.v3.oas.annotations.enums.SecuritySchemeType;
import io.swagger.v3.oas.annotations.info.Info;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.security.SecurityScheme;
import org.springframework.context.annotation.Configuration;

/**
 * Documentation Swagger : http://localhost:8080/swagger-ui.html
 * Bouton "Authorize" → dev / dev (HTTP Basic, deviendra "Bearer JWT" à l'étape 2).
 */
@Configuration
@OpenAPIDefinition(
        info = @Info(title = "EcoLab API", version = "v1",
                description = "Planificateur de mise en veille / arrêt des équipements de laboratoire"),
        security = @SecurityRequirement(name = "basicAuth"))
@SecurityScheme(name = "basicAuth", type = SecuritySchemeType.HTTP, scheme = "basic")
public class OpenApiConfig {
}
