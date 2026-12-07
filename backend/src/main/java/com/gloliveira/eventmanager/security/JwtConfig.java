package com.gloliveira.eventmanager.security;

import com.nimbusds.jose.jwk.source.ImmutableSecret;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtValidators;
import org.springframework.security.oauth2.jwt.NimbusJwtDecoder;
import org.springframework.security.oauth2.jwt.NimbusJwtEncoder;

import javax.crypto.SecretKey;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.time.Clock;

/**
 * Infraestrutura de JWT baseada no suporte nativo do Spring Security (Nimbus JOSE).
 * <p>
 * Usa assinatura simétrica <b>HS256</b>: a mesma chave assina (no login) e verifica
 * (em cada requisição). É adequado para um único serviço emissor/consumidor; em uma
 * arquitetura com vários serviços, o recomendado é migrar para chaves assimétricas (RS256)
 * ou para um Authorization Server dedicado, expondo apenas a chave pública.
 */
@Configuration
public class JwtConfig {

    private final SecretKey secretKey;
    private final String issuer;

    public JwtConfig(SecurityProperties properties) {
        this.secretKey = new SecretKeySpec(
                properties.jwt().secret().getBytes(StandardCharsets.UTF_8), "HmacSHA256");
        this.issuer = properties.jwt().issuer();
    }

    /** Assina os tokens emitidos por {@link JwtTokenService}. */
    @Bean
    public JwtEncoder jwtEncoder() {
        return new NimbusJwtEncoder(new ImmutableSecret<>(secretKey));
    }

    /**
     * Valida os tokens recebidos no header {@code Authorization: Bearer}.
     * Além da assinatura, confere expiração ({@code exp}/{@code nbf}) e o emissor ({@code iss}).
     */
    @Bean
    public JwtDecoder jwtDecoder() {
        NimbusJwtDecoder decoder = NimbusJwtDecoder.withSecretKey(secretKey)
                .macAlgorithm(MacAlgorithm.HS256)
                .build();
        decoder.setJwtValidator(JwtValidators.createDefaultWithIssuer(issuer));
        return decoder;
    }

    /** Relógio injetável para permitir testes determinísticos de emissão/expiração. */
    @Bean
    public Clock clock() {
        return Clock.systemUTC();
    }
}
