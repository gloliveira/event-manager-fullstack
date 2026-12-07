package com.gloliveira.eventmanager;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.ConfigurationPropertiesScan;

/**
 * Ponto de entrada da API do Sistema de Gestão de Eventos.
 * <p>
 * {@link ConfigurationPropertiesScan} registra automaticamente os records anotados com
 * {@code @ConfigurationProperties} (ex.: {@code SecurityProperties}).
 */
@SpringBootApplication
@ConfigurationPropertiesScan
public class EventManagerApplication {

    public static void main(String[] args) {
        SpringApplication.run(EventManagerApplication.class, args);
    }
}
