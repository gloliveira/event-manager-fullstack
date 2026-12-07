package com.gloliveira.eventmanager.exception;

public class ResourceNotFoundException extends RuntimeException {

    public ResourceNotFoundException(String message) {
        super(message);
    }

    public static ResourceNotFoundException event(Long id) {
        return new ResourceNotFoundException("Evento não encontrado com id: " + id);
    }
}
