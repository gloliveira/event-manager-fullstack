package com.gloliveira.eventmanager.controller;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.gloliveira.eventmanager.dto.request.LoginRequestDTO;
import com.gloliveira.eventmanager.support.AuthTestSupport;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

import static org.hamcrest.Matchers.hasItem;
import static org.hamcrest.Matchers.not;
import static org.hamcrest.Matchers.emptyString;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.options;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Testes de integração do fluxo de autenticação e das rotas públicas da configuração de segurança.
 */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@DisplayName("AuthController - teste de integracao do login JWT")
class AuthControllerIT {

    private static final String LOGIN_URL = "/api/auth/login";

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Test
    @DisplayName("Deve autenticar o usuario seed e retornar um token Bearer valido para /api/events")
    void shouldLoginAndAccessProtectedEndpoint() throws Exception {
        mockMvc.perform(post(LOGIN_URL)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(new LoginRequestDTO(AuthTestSupport.USERNAME, AuthTestSupport.PASSWORD))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.accessToken", not(emptyString())))
                .andExpect(jsonPath("$.tokenType").value("Bearer"))
                .andExpect(jsonPath("$.expiresIn").value(15 * 60))
                .andExpect(jsonPath("$.expiresAt").exists())
                .andExpect(jsonPath("$.username").value(AuthTestSupport.USERNAME))
                .andExpect(jsonPath("$.roles", hasItem("ADMIN")));

        String bearer = AuthTestSupport.bearerToken(mockMvc, objectMapper);
        mockMvc.perform(get("/api/events").header(HttpHeaders.AUTHORIZATION, bearer))
                .andExpect(status().isOk());
    }

    @Test
    @DisplayName("Deve retornar 401 com mensagem generica para senha incorreta ou usuario inexistente")
    void shouldRejectInvalidCredentials() throws Exception {
        for (LoginRequestDTO invalid : new LoginRequestDTO[]{
                new LoginRequestDTO(AuthTestSupport.USERNAME, "senha-errada"),
                new LoginRequestDTO("nao-existe", "qualquer")}) {
            mockMvc.perform(post(LOGIN_URL).contentType(MediaType.APPLICATION_JSON).content(json(invalid)))
                    .andExpect(status().isUnauthorized())
                    .andExpect(jsonPath("$.status").value(401))
                    .andExpect(jsonPath("$.message").value("Usuário ou senha inválidos."));
        }
    }

    @Test
    @DisplayName("Deve retornar 400 com fieldErrors quando usuario e senha estiverem vazios")
    void shouldValidateLoginPayload() throws Exception {
        mockMvc.perform(post(LOGIN_URL).contentType(MediaType.APPLICATION_JSON).content(json(new LoginRequestDTO("", " "))))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fieldErrors[*].field", hasItem("username")))
                .andExpect(jsonPath("$.fieldErrors[*].field", hasItem("password")));
    }

    @Test
    @DisplayName("Documentacao OpenAPI e health check devem permanecer publicos")
    void shouldKeepPublicEndpointsOpen() throws Exception {
        mockMvc.perform(get("/v3/api-docs"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.components.securitySchemes.bearerAuth.scheme").value("bearer"));
        mockMvc.perform(get("/actuator/health"))
                .andExpect(status().isOk());
    }

    @Test
    @DisplayName("Preflight CORS da origem do frontend deve ser aceito sem token")
    void shouldAllowCorsPreflight() throws Exception {
        mockMvc.perform(options("/api/events")
                        .header(HttpHeaders.ORIGIN, "http://localhost:4200")
                        .header(HttpHeaders.ACCESS_CONTROL_REQUEST_METHOD, "GET")
                        .header(HttpHeaders.ACCESS_CONTROL_REQUEST_HEADERS, "authorization"))
                .andExpect(status().isOk())
                .andExpect(header().string(HttpHeaders.ACCESS_CONTROL_ALLOW_ORIGIN, "http://localhost:4200"));
    }

    private String json(Object value) throws Exception {
        return objectMapper.writeValueAsString(value);
    }
}
