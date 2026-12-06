package com.ecolab.config;

import io.swagger.v3.oas.annotations.OpenAPIDefinition;
import io.swagger.v3.oas.annotations.enums.SecuritySchemeType;
import io.swagger.v3.oas.annotations.info.Info;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.security.SecurityScheme;
import org.springframework.context.annotation.Configuration;

/**
 * Documentation Swagger : http://localhost:8080/swagger-ui.html
 * 1) POST /api/auth/login (admin@ecolab.dev / Admin123!)  2) copier "token"  3) bouton "Authorize".
 */
@Configuration
@OpenAPIDefinition(
        info = @Info(title = "EcoLab API", version = "v1",
                description = "Planificateur de mise en veille / arrêt des équipements de laboratoire"),
        security = @SecurityRequirement(name = "bearerAuth"))
@SecurityScheme(name = "bearerAuth", type = SecuritySchemeType.HTTP, scheme = "bearer", bearerFormat = "JWT")
public class OpenApiConfig {
}
