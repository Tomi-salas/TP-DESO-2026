package com.deso.api.common.config;

import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Info;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * Configuración de documentación interactiva OpenAPI / Swagger UI.
 */
@Configuration
public class OpenApiConfig {

    @Bean
    public OpenAPI capitalHumanoOpenAPI() {
        return new OpenAPI()
                .info(new Info()
                        .title("Capit@l Humano — API de Gestión de Evaluaciones de Perfiles")
                        .version("1.0.0")
                        .description("API REST del TP Desarrollo de Software 2026 (Spring Boot + PostgreSQL)"));
    }
}
