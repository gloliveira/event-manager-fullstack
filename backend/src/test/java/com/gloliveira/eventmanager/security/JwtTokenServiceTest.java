package com.gloliveira.eventmanager.security;

import com.gloliveira.eventmanager.dto.response.TokenResponseDTO;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.jwt.JwtException;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneOffset;
import java.time.temporal.ChronoUnit;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/**
 * Testes unitários da emissão/validação de JWT, usando os mesmos beans de {@link JwtConfig}
 * sem subir o contexto Spring.
 */
@DisplayName("JwtTokenService - testes unitarios")
class JwtTokenServiceTest {

    private static final String SECRET = "unit-test-secret-key-with-more-than-32-bytes";
    private static final String ISSUER = "event-manager-api-test";

    private Authentication authentication;

    @BeforeEach
    void setUp() {
        authentication = UsernamePasswordAuthenticationToken.authenticated(
                "admin", null, List.of(new SimpleGrantedAuthority("ROLE_ADMIN")));
    }

    private static SecurityProperties properties(String secret, long expirationMinutes) {
        return new SecurityProperties(
                new SecurityProperties.Jwt(secret, expirationMinutes, ISSUER),
                new SecurityProperties.User("admin", "admin123", List.of("ADMIN")));
    }

    private static JwtTokenService tokenService(SecurityProperties properties, Clock clock) {
        return new JwtTokenService(new JwtConfig(properties).jwtEncoder(), properties, clock);
    }

    @Test
    @DisplayName("Deve emitir token com subject, issuer, roles e expiracao configurada")
    void shouldIssueTokenWithExpectedClaims() {
        Instant now = Instant.now().truncatedTo(ChronoUnit.SECONDS);
        SecurityProperties props = properties(SECRET, 30);
        TokenResponseDTO response = tokenService(props, Clock.fixed(now, ZoneOffset.UTC)).issueToken(authentication);

        Jwt jwt = new JwtConfig(props).jwtDecoder().decode(response.accessToken());

        assertThat(response.tokenType()).isEqualTo("Bearer");
        assertThat(response.expiresIn()).isEqualTo(Duration.ofMinutes(30).toSeconds());
        assertThat(response.roles()).containsExactly("ADMIN");
        assertThat(jwt.getSubject()).isEqualTo("admin");
        assertThat(jwt.getClaimAsString("iss")).isEqualTo(ISSUER);
        assertThat(jwt.getClaimAsStringList(JwtTokenService.ROLES_CLAIM)).containsExactly("ADMIN");
        assertThat(jwt.getId()).isNotBlank();
        assertThat(jwt.getExpiresAt()).isEqualTo(now.plus(Duration.ofMinutes(30)));
    }

    @Test
    @DisplayName("Deve rejeitar token assinado com outro segredo")
    void shouldRejectTokenSignedWithDifferentSecret() {
        String foreignToken = tokenService(properties("another-secret-key-with-more-than-32-bytes!", 30), Clock.systemUTC())
                .issueToken(authentication).accessToken();
        JwtDecoder decoder = new JwtConfig(properties(SECRET, 30)).jwtDecoder();

        assertThatThrownBy(() -> decoder.decode(foreignToken)).isInstanceOf(JwtException.class);
    }

    @Test
    @DisplayName("Deve rejeitar token expirado")
    void shouldRejectExpiredToken() {
        SecurityProperties props = properties(SECRET, 5);
        Clock twoHoursAgo = Clock.fixed(Instant.now().minus(Duration.ofHours(2)), ZoneOffset.UTC);
        String expiredToken = tokenService(props, twoHoursAgo).issueToken(authentication).accessToken();

        assertThatThrownBy(() -> new JwtConfig(props).jwtDecoder().decode(expiredToken))
                .isInstanceOf(JwtException.class)
                .hasMessageContaining("expired");
    }
}
