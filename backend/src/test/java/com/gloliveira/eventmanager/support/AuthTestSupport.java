package com.gloliveira.eventmanager.support;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.gloliveira.eventmanager.dto.request.LoginRequestDTO;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Utilitário dos testes de integração: obtém um token real pelo endpoint de login, exercitando o
 * mesmo fluxo usado pelo frontend (em vez de simular a autenticação).
 */
public final class AuthTestSupport {

    /** Credenciais do usuário seed definidas em {@code application-test.yml}. */
    public static final String USERNAME = "tester";
    public static final String PASSWORD = "tester-pass";

    private AuthTestSupport() {
    }

    /** Realiza o login e devolve o valor pronto para o header {@code Authorization}. */
    public static String bearerToken(MockMvc mockMvc, ObjectMapper objectMapper) throws Exception {
        String response = mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new LoginRequestDTO(USERNAME, PASSWORD))))
                .andExpect(status().isOk())
                .andReturn()
                .getResponse()
                .getContentAsString();
        return "Bearer " + objectMapper.readTree(response).get("accessToken").asText();
    }
}
