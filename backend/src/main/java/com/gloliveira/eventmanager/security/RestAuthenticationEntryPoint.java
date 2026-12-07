package com.gloliveira.eventmanager.security;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.web.AuthenticationEntryPoint;
import org.springframework.stereotype.Component;

import java.io.IOException;

/**
 * Responde {@code 401 Unauthorized} quando uma rota protegida é acessada sem token ou com token
 * inválido/expirado.
 * <p>
 * Substitui o comportamento padrão (resposta vazia) por um JSON padronizado e mantém o header
 * {@code WWW-Authenticate: Bearer}, conforme a RFC 6750.
 */
@Component
@RequiredArgsConstructor
public class RestAuthenticationEntryPoint implements AuthenticationEntryPoint {

    private final SecurityErrorResponseWriter errorWriter;

    @Override
    public void commence(HttpServletRequest request, HttpServletResponse response,
                         AuthenticationException authException) throws IOException {
        boolean tokenSent = request.getHeader(HttpHeaders.AUTHORIZATION) != null;
        String message = tokenSent
                ? "Token inválido ou expirado. Faça login novamente."
                : "Autenticação necessária. Envie o token no header Authorization: Bearer <token>.";

        response.setHeader(HttpHeaders.WWW_AUTHENTICATE, "Bearer");
        errorWriter.write(request, response, HttpStatus.UNAUTHORIZED, message);
    }
}
