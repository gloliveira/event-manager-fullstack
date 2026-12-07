package com.gloliveira.eventmanager.security;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

import java.util.List;

/**
 * Configurações de segurança vinculadas ao prefixo {@code app.security} do {@code application.yml}.
 * <p>
 * Os valores são validados na inicialização: a aplicação não sobe com segredo JWT curto
 * ou usuário seed incompleto, evitando falhas silenciosas em tempo de execução.
 *
 * @param jwt  parâmetros de emissão e validação do token
 * @param user usuário de demonstração mantido em memória
 */
@Validated
@ConfigurationProperties(prefix = "app.security")
public record SecurityProperties(@Valid @NotNull Jwt jwt, @Valid @NotNull User user) {

    /**
     * @param secret            chave HMAC compartilhada para assinar/verificar tokens HS256 (mínimo de 32 bytes)
     * @param expirationMinutes tempo de vida do token de acesso
     * @param issuer            valor do claim {@code iss}, conferido na validação de cada requisição
     */
    public record Jwt(
            @NotBlank @Size(min = 32, message = "O segredo JWT deve ter no mínimo 32 caracteres") String secret,
            @Positive long expirationMinutes,
            @NotBlank String issuer
    ) {
    }

    /**
     * @param username login do usuário seed
     * @param password senha em texto puro lida do ambiente; é codificada com BCrypt antes de ir para memória
     * @param roles    papéis concedidos (sem o prefixo {@code ROLE_})
     */
    public record User(
            @NotBlank String username,
            @NotBlank String password,
            @NotEmpty List<String> roles
    ) {
    }
}
