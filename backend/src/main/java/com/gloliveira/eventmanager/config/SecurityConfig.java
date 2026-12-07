package com.gloliveira.eventmanager.config;

import com.gloliveira.eventmanager.security.JwtTokenService;
import com.gloliveira.eventmanager.security.RestAccessDeniedHandler;
import com.gloliveira.eventmanager.security.RestAuthenticationEntryPoint;
import com.gloliveira.eventmanager.security.SecurityProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.annotation.authentication.configuration.AuthenticationConfiguration;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.core.userdetails.User;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.crypto.factory.PasswordEncoderFactories;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationConverter;
import org.springframework.security.oauth2.server.resource.authentication.JwtGrantedAuthoritiesConverter;
import org.springframework.security.provisioning.InMemoryUserDetailsManager;
import org.springframework.security.web.SecurityFilterChain;

/**
 * Configuração central do Spring Security.
 *
 * <h2>Fluxo de autenticação</h2>
 * <ol>
 *     <li>O cliente envia usuário/senha para {@code POST /api/auth/login} (rota pública);</li>
 *     <li>o {@link AuthenticationManager} valida as credenciais contra o {@link UserDetailsService};</li>
 *     <li>o {@link JwtTokenService} emite um JWT assinado (HS256);</li>
 *     <li>nas demais chamadas, o cliente envia {@code Authorization: Bearer <token>} e o
 *     <i>resource server</i> do Spring valida assinatura, expiração e emissor antes de liberar o acesso.</li>
 * </ol>
 *
 * <h2>Decisões</h2>
 * <ul>
 *     <li><b>Stateless</b>: sem sessão HTTP; cada requisição carrega sua própria credencial;</li>
 *     <li><b>CSRF desabilitado</b>: seguro aqui porque a credencial vai em header (não em cookie),
 *     então o navegador não a anexa automaticamente em requisições forjadas;</li>
 *     <li><b>Erros em JSON</b>: 401/403 seguem o mesmo contrato do {@code GlobalExceptionHandler}.</li>
 * </ul>
 */
@Configuration
@EnableWebSecurity
public class SecurityConfig {

    /** Rotas acessíveis sem token: login, documentação OpenAPI e health check (usado pelo Docker). */
    private static final String[] PUBLIC_ENDPOINTS = {
            "/api/auth/login",
            "/swagger-ui.html",
            "/swagger-ui/**",
            "/v3/api-docs/**",
            "/actuator/health/**",
            "/actuator/info",
            "/error"
    };

    @Bean
    public SecurityFilterChain securityFilterChain(HttpSecurity http,
                                                   RestAuthenticationEntryPoint authenticationEntryPoint,
                                                   RestAccessDeniedHandler accessDeniedHandler,
                                                   JwtAuthenticationConverter jwtAuthenticationConverter) throws Exception {
        http
                .csrf(AbstractHttpConfigurer::disable)
                .cors(Customizer.withDefaults())
                .httpBasic(AbstractHttpConfigurer::disable)
                .formLogin(AbstractHttpConfigurer::disable)
                .logout(AbstractHttpConfigurer::disable)
                .sessionManagement(session -> session.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .authorizeHttpRequests(auth -> auth
                        .requestMatchers(HttpMethod.OPTIONS, "/**").permitAll()
                        .requestMatchers(PUBLIC_ENDPOINTS).permitAll()
                        .requestMatchers("/api/events/**").authenticated()
                        .anyRequest().authenticated())
                .oauth2ResourceServer(oauth2 -> oauth2
                        .jwt(jwt -> jwt.jwtAuthenticationConverter(jwtAuthenticationConverter))
                        .authenticationEntryPoint(authenticationEntryPoint)
                        .accessDeniedHandler(accessDeniedHandler))
                .exceptionHandling(exceptions -> exceptions
                        .authenticationEntryPoint(authenticationEntryPoint)
                        .accessDeniedHandler(accessDeniedHandler));
        return http.build();
    }

    /**
     * Converte o claim {@value JwtTokenService#ROLES_CLAIM} do token em authorities
     * ({@code ["ADMIN"]} vira {@code ROLE_ADMIN}), habilitando regras como {@code hasRole("ADMIN")}.
     */
    @Bean
    public JwtAuthenticationConverter jwtAuthenticationConverter() {
        JwtGrantedAuthoritiesConverter authoritiesConverter = new JwtGrantedAuthoritiesConverter();
        authoritiesConverter.setAuthoritiesClaimName(JwtTokenService.ROLES_CLAIM);
        authoritiesConverter.setAuthorityPrefix("ROLE_");

        JwtAuthenticationConverter converter = new JwtAuthenticationConverter();
        converter.setJwtGrantedAuthoritiesConverter(authoritiesConverter);
        return converter;
    }

    /** Encoder delegante: usa BCrypt por padrão e reconhece o algoritmo pelo prefixo ({@code {bcrypt}...}). */
    @Bean
    public PasswordEncoder passwordEncoder() {
        return PasswordEncoderFactories.createDelegatingPasswordEncoder();
    }

    /**
     * Usuário seed em memória para demonstração. As credenciais vêm de variáveis de ambiente
     * ({@code APP_USER_USERNAME}/{@code APP_USER_PASSWORD}) e a senha é armazenada apenas como hash.
     * <p>
     * Evolução natural: trocar por uma implementação que consulte uma tabela {@code users} via JPA,
     * sem alterar o restante do fluxo.
     */
    @Bean
    public UserDetailsService userDetailsService(SecurityProperties properties, PasswordEncoder passwordEncoder) {
        SecurityProperties.User seed = properties.user();
        return new InMemoryUserDetailsManager(User.withUsername(seed.username())
                .password(passwordEncoder.encode(seed.password()))
                .roles(seed.roles().toArray(String[]::new))
                .build());
    }

    /**
     * Expõe o {@link AuthenticationManager} montado pelo Spring Boot a partir dos beans
     * {@link UserDetailsService} e {@link PasswordEncoder}, para uso no {@code AuthController}.
     */
    @Bean
    public AuthenticationManager authenticationManager(AuthenticationConfiguration configuration) throws Exception {
        return configuration.getAuthenticationManager();
    }
}
