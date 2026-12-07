package com.gloliveira.eventmanager.config;

import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Contact;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.info.License;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class OpenApiConfig {

    @Bean
    public OpenAPI eventManagerOpenAPI() {
        return new OpenAPI()
                .info(new Info()
                        .title("Event Manager API")
                        .description("API REST do Sistema de Gestão de Eventos — CRUD paginado com soft delete.")
                        .version("v1.0.0")
                        .contact(new Contact()
                                .name("Gabriel Oliveira")
                                .url("https://github.com/gloliveira/event-manager-fullstack"))
                        .license(new License().name("MIT")));
    }
}
