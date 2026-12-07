package com.gloliveira.eventmanager.security;

import com.gloliveira.eventmanager.dto.response.TokenResponseDTO;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.JwsHeader;
import org.springframework.security.oauth2.jwt.JwtClaimsSet;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;
import org.springframework.stereotype.Service;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

/**
 * Emite tokens JWT de acesso para usuários já autenticados.
 * <p>
 * Claims gerados:
 * <ul>
 *     <li>{@code iss} — emissor configurado em {@code app.security.jwt.issuer};</li>
 *     <li>{@code sub} — username do usuário autenticado;</li>
 *     <li>{@code iat}/{@code exp} — emissão e expiração (TTL em {@code app.security.jwt.expiration-minutes});</li>
 *     <li>{@code jti} — identificador único do token (útil para auditoria/revogação futura);</li>
 *     <li>{@value #ROLES_CLAIM} — papéis sem o prefixo {@code ROLE_}, convertidos de volta em
 *     authorities por {@code SecurityConfig#jwtAuthenticationConverter()}.</li>
 * </ul>
 * O token é stateless: nada é armazenado no servidor, e a validade é garantida pela assinatura e pelo {@code exp}.
 */
@Service
public class JwtTokenService {

    /** Nome do claim que transporta os papéis do usuário. */
    public static final String ROLES_CLAIM = "roles";

    private static final String TOKEN_TYPE = "Bearer";
    private static final String ROLE_PREFIX = "ROLE_";

    private final JwtEncoder jwtEncoder;
    private final SecurityProperties.Jwt jwtProperties;
    private final Clock clock;

    public JwtTokenService(JwtEncoder jwtEncoder, SecurityProperties properties, Clock clock) {
        this.jwtEncoder = jwtEncoder;
        this.jwtProperties = properties.jwt();
        this.clock = clock;
    }

    /**
     * Gera o token de acesso para uma autenticação bem-sucedida.
     *
     * @param authentication resultado de {@code AuthenticationManager#authenticate} (credenciais já verificadas)
     * @return token assinado e metadados de expiração para o cliente
     */
    public TokenResponseDTO issueToken(Authentication authentication) {
        Instant issuedAt = clock.instant();
        Duration ttl = Duration.ofMinutes(jwtProperties.expirationMinutes());
        Instant expiresAt = issuedAt.plus(ttl);
        List<String> roles = extractRoles(authentication);

        JwtClaimsSet claims = JwtClaimsSet.builder()
                .issuer(jwtProperties.issuer())
                .subject(authentication.getName())
                .issuedAt(issuedAt)
                .expiresAt(expiresAt)
                .id(UUID.randomUUID().toString())
                .claim(ROLES_CLAIM, roles)
                .build();
        JwsHeader header = JwsHeader.with(MacAlgorithm.HS256).build();

        String token = jwtEncoder.encode(JwtEncoderParameters.from(header, claims)).getTokenValue();
        return new TokenResponseDTO(token, TOKEN_TYPE, ttl.toSeconds(), expiresAt, authentication.getName(), roles);
    }

    private List<String> extractRoles(Authentication authentication) {
        return authentication.getAuthorities().stream()
                .map(GrantedAuthority::getAuthority)
                .map(authority -> authority.startsWith(ROLE_PREFIX) ? authority.substring(ROLE_PREFIX.length()) : authority)
                .sorted()
                .toList();
    }
}
