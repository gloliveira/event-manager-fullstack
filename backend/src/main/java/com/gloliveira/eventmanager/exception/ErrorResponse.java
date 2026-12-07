package com.gloliveira.eventmanager.exception;

import com.fasterxml.jackson.annotation.JsonInclude;
import io.swagger.v3.oas.annotations.media.Schema;

import java.time.Instant;
import java.util.List;

/**
 * Contrato único de erro da API, usado tanto pelo {@code GlobalExceptionHandler} quanto pelos
 * handlers de segurança (401/403). Campos vazios ({@code fieldErrors}) são omitidos do JSON.
 *
 * @param timestamp   instante do erro (UTC)
 * @param status      código HTTP
 * @param error       descrição padrão do status (ex.: "Bad Request")
 * @param message     mensagem amigável em português
 * @param path        URI requisitada
 * @param fieldErrors erros por campo em falhas de validação
 */
@Schema(description = "Formato padrão de resposta de erro da API")
@JsonInclude(JsonInclude.Include.NON_EMPTY)
public record ErrorResponse(
        Instant timestamp,
        int status,
        String error,
        String message,
        String path,
        List<FieldError> fieldErrors
) {

    /** Erro de validação de um campo específico do payload. */
    public record FieldError(String field, String message) {
    }
}
