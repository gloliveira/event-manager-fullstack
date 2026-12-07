package com.gloliveira.eventmanager.dto.request;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.FutureOrPresent;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.time.LocalDateTime;

/**
 * Payload de criação ({@code POST}) e atualização ({@code PUT}) de eventos.
 * <p>
 * As restrições espelham as colunas da migration V1 (100/1000/200 caracteres) e são replicadas no
 * Reactive Form do frontend. Campos de controle ({@code id}, {@code deleted}, auditoria) não fazem
 * parte do DTO, impedindo que o cliente os altere (proteção contra <i>mass assignment</i>).
 *
 * @param title         título (obrigatório, até 100 caracteres)
 * @param description   descrição opcional (até 1000 caracteres)
 * @param eventDateTime data/hora local do evento, no presente ou futuro
 * @param location      local (obrigatório, até 200 caracteres)
 */
@Schema(description = "Dados para criação/atualização de um evento")
public record EventRequestDTO(

        @Schema(description = "Título do evento", example = "Tech Conference 2027", maxLength = 100)
        @NotBlank(message = "O título é obrigatório")
        @Size(max = 100, message = "O título deve ter no máximo 100 caracteres")
        String title,

        @Schema(description = "Descrição do evento", example = "Conferência anual de tecnologia", maxLength = 1000)
        @Size(max = 1000, message = "A descrição deve ter no máximo 1000 caracteres")
        String description,

        @Schema(description = "Data e hora do evento (ISO-8601)", example = "2027-03-15T19:00:00")
        @NotNull(message = "A data e hora do evento são obrigatórias")
        @FutureOrPresent(message = "A data e hora do evento devem estar no presente ou no futuro")
        LocalDateTime eventDateTime,

        @Schema(description = "Local do evento", example = "Centro de Convenções - Brasília/DF", maxLength = 200)
        @NotBlank(message = "O local é obrigatório")
        @Size(max = 200, message = "O local deve ter no máximo 200 caracteres")
        String location
) {
}
