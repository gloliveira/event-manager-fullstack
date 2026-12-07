package com.gloliveira.eventmanager.exception;

/**
 * Combinação inválida de filtros de consulta (ex.: data inicial posterior à final).
 * Convertida em HTTP 400 pelo {@code GlobalExceptionHandler}.
 */
public class InvalidFilterException extends RuntimeException {

    public InvalidFilterException(String message) {
        super(message);
    }

    /** Fábrica para o intervalo de datas invertido. */
    public static InvalidFilterException invertedDateRange() {
        return new InvalidFilterException("A data final (dateTo) deve ser igual ou posterior à data inicial (dateFrom).");
    }
}
