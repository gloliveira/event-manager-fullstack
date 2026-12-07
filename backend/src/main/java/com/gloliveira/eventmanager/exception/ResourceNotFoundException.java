package com.gloliveira.eventmanager.exception;

/**
 * Recurso inexistente ou removido logicamente. Convertida em HTTP 404 pelo {@code GlobalExceptionHandler}.
 */
public class ResourceNotFoundException extends RuntimeException {

    public ResourceNotFoundException(String message) {
        super(message);
    }

    /** Fábrica com a mensagem padrão para eventos. */
    public static ResourceNotFoundException event(Long id) {
        return new ResourceNotFoundException("Evento não encontrado com id: " + id);
    }
}
