package com.gloliveira.eventmanager.config;

import io.swagger.v3.oas.models.Components;
import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Contact;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.info.License;
import io.swagger.v3.oas.models.security.SecurityScheme;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * Metadados da documentação OpenAPI exibida no Swagger UI ({@code /swagger-ui.html}).
 * <p>
 * Registra o esquema de segurança {@value #BEARER_SCHEME}: no Swagger, faça o login em
 * {@code POST /api/auth/login}, clique em <i>Authorize</i> e cole o {@code accessToken}
 * para testar os endpoints protegidos.
 */
@Configuration
public class OpenApiConfig {

    /** Nome do esquema referenciado por {@code @SecurityRequirement} nos controllers protegidos. */
    public static final String BEARER_SCHEME = "bearerAuth";

    @Bean
    public OpenAPI eventManagerOpenAPI() {
        return new OpenAPI()
                .info(new Info()
                        .title("Event Manager API")
                        .description("API REST do Sistema de Gestão de Eventos — CRUD paginado com soft delete "
                                + "e autenticação JWT.")
                        .version("v1.1.1")
                        .contact(new Contact()
                                .name("Gabriel Oliveira")
                                .url("https://github.com/gloliveira/event-manager-fullstack"))
                        .license(new License().name("MIT")))
                .components(new Components()
                        .addSecuritySchemes(BEARER_SCHEME, new SecurityScheme()
                                .type(SecurityScheme.Type.HTTP)
                                .scheme("bearer")
                                .bearerFormat("JWT")
                                .description("Token obtido em POST /api/auth/login")));
    }
}
