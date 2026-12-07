package com.gloliveira.eventmanager.dto.request;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/**
 * Credenciais enviadas para {@code POST /api/auth/login}.
 * <p>
 * O {@link #toString()} é sobrescrito para que a senha nunca apareça em logs.
 */
@Schema(description = "Credenciais de acesso")
public record LoginRequestDTO(

        @Schema(description = "Nome de usuário", example = "admin")
        @NotBlank(message = "O usuário é obrigatório")
        @Size(max = 100, message = "O usuário deve ter no máximo 100 caracteres")
        String username,

        @Schema(description = "Senha", example = "admin123", format = "password")
        @NotBlank(message = "A senha é obrigatória")
        @Size(max = 200, message = "A senha deve ter no máximo 200 caracteres")
        String password
) {

    @Override
    public String toString() {
        return "LoginRequestDTO[username=" + username + ", password=****]";
    }
}
