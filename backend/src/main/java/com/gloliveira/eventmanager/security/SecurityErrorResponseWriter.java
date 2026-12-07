package com.gloliveira.eventmanager.security;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.gloliveira.eventmanager.exception.ErrorResponse;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.time.Instant;

/**
 * Serializa erros de segurança (401/403) no mesmo contrato {@link ErrorResponse} usado pelo
 * {@code GlobalExceptionHandler}.
 * <p>
 * É necessário porque falhas de autenticação/autorização acontecem nos filtros do Spring Security,
 * <b>antes</b> de a requisição chegar ao {@code DispatcherServlet}, onde o {@code @RestControllerAdvice}
 * não atua.
 */
@Component
@RequiredArgsConstructor
public class SecurityErrorResponseWriter {

    private final ObjectMapper objectMapper;

    public void write(HttpServletRequest request, HttpServletResponse response, HttpStatus status, String message)
            throws IOException {
        ErrorResponse body = new ErrorResponse(
                Instant.now(), status.value(), status.getReasonPhrase(), message, request.getRequestURI(), null);
        response.setStatus(status.value());
        response.setContentType(MediaType.APPLICATION_JSON_VALUE);
        response.setCharacterEncoding(StandardCharsets.UTF_8.name());
        objectMapper.writeValue(response.getOutputStream(), body);
    }
}
