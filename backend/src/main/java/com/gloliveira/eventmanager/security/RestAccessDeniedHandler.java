package com.gloliveira.eventmanager.security;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.web.access.AccessDeniedHandler;
import org.springframework.stereotype.Component;

import java.io.IOException;

/**
 * Responde {@code 403 Forbidden} quando o usuário está autenticado, mas não possui o papel exigido.
 * <p>
 * Nesta versão todas as rotas exigem apenas autenticação; o handler já deixa o contrato pronto
 * para regras por papel (ex.: somente {@code ADMIN} pode excluir eventos).
 */
@Component
@RequiredArgsConstructor
public class RestAccessDeniedHandler implements AccessDeniedHandler {

    private final SecurityErrorResponseWriter errorWriter;

    @Override
    public void handle(HttpServletRequest request, HttpServletResponse response,
                       AccessDeniedException accessDeniedException) throws IOException {
        errorWriter.write(request, response, HttpStatus.FORBIDDEN,
                "Você não tem permissão para acessar este recurso.");
    }
}
