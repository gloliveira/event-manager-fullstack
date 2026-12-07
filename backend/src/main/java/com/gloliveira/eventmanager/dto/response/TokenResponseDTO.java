package com.gloliveira.eventmanager.dto.response;

import io.swagger.v3.oas.annotations.media.Schema;

import java.time.Instant;
import java.util.List;

/**
 * Resposta do login. O cliente deve enviar {@code accessToken} no header
 * {@code Authorization: <tokenType> <accessToken>} em todas as chamadas protegidas.
 *
 * @param accessToken JWT assinado
 * @param tokenType   sempre {@code Bearer}
 * @param expiresIn   tempo de vida do token em segundos
 * @param expiresAt   instante absoluto de expiração (UTC), útil para o cliente agendar o logout
 * @param username    usuário autenticado
 * @param roles       papéis concedidos
 */
@Schema(description = "Token de acesso emitido após autenticação")
public record TokenResponseDTO(
        @Schema(example = "eyJhbGciOiJIUzI1NiJ9...") String accessToken,
        @Schema(example = "Bearer") String tokenType,
        @Schema(example = "3600") long expiresIn,
        Instant expiresAt,
        @Schema(example = "admin") String username,
        List<String> roles
) {
}
