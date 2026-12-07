package com.gloliveira.eventmanager.controller;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.gloliveira.eventmanager.dto.request.EventRequestDTO;
import com.gloliveira.eventmanager.support.AuthTestSupport;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

import java.time.LocalDateTime;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.hasItem;
import static org.hamcrest.Matchers.not;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Teste de integração ponta a ponta da API de eventos (contexto Spring completo + H2 + Flyway).
 * <p>
 * Todas as chamadas autenticadas usam um token real obtido em {@code POST /api/auth/login},
 * validando também a integração com o Spring Security.
 */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@DisplayName("EventController - teste de integracao ponta a ponta (H2 + JWT)")
class EventControllerIT {

    private static final String BASE_URL = "/api/events";

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    private String bearerToken;

    @BeforeEach
    void authenticate() throws Exception {
        bearerToken = AuthTestSupport.bearerToken(mockMvc, objectMapper);
    }

    /** Anexa o token JWT obtido no login ao request informado. */
    private MockHttpServletRequestBuilder authenticated(MockHttpServletRequestBuilder request) {
        return request.header(HttpHeaders.AUTHORIZATION, bearerToken);
    }

    @Test
    @DisplayName("Ciclo completo: POST -> GET -> PUT -> DELETE (soft delete) -> GET 404")
    void shouldExecuteFullEventLifecycle() throws Exception {
        LocalDateTime eventDate = LocalDateTime.now().plusDays(30).withNano(0);

        // POST
        EventRequestDTO createRequest = new EventRequestDTO(
                "Tech Conference 2027", "Conferencia anual de tecnologia", eventDate, "Centro de Convencoes");
        MvcResult createResult = mockMvc.perform(authenticated(post(BASE_URL))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(createRequest)))
                .andExpect(status().isCreated())
                .andExpect(header().exists("Location"))
                .andExpect(jsonPath("$.id").isNumber())
                .andExpect(jsonPath("$.title").value("Tech Conference 2027"))
                .andExpect(jsonPath("$.createdBy").value("tester"))
                .andExpect(jsonPath("$.updatedBy").value("tester"))
                .andExpect(jsonPath("$.createdAt").exists())
                .andExpect(jsonPath("$.updatedAt").exists())
                .andReturn();

        JsonNode created = objectMapper.readTree(createResult.getResponse().getContentAsString());
        long id = created.get("id").asLong();

        // GET por ID
        mockMvc.perform(authenticated(get(BASE_URL + "/{id}", id)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(id))
                .andExpect(jsonPath("$.location").value("Centro de Convencoes"));

        // GET paginado
        mockMvc.perform(authenticated(get(BASE_URL)).param("page", "0").param("size", "5"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.page").value(0))
                .andExpect(jsonPath("$.size").value(5))
                .andExpect(jsonPath("$.content[*].id", hasItem((int) id)));

        // PUT
        EventRequestDTO updateRequest = new EventRequestDTO(
                "Tech Conference 2027 - Edicao Especial", null, eventDate.plusDays(1), "Auditorio Principal");
        mockMvc.perform(authenticated(put(BASE_URL + "/{id}", id))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(updateRequest)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.title").value("Tech Conference 2027 - Edicao Especial"))
                .andExpect(jsonPath("$.location").value("Auditorio Principal"))
                .andExpect(jsonPath("$.description").doesNotExist());

        // DELETE (soft delete)
        mockMvc.perform(authenticated(delete(BASE_URL + "/{id}", id)))
                .andExpect(status().isNoContent());

        // GET apos exclusao -> 404 com payload de erro padronizado
        mockMvc.perform(authenticated(get(BASE_URL + "/{id}", id)))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value(404))
                .andExpect(jsonPath("$.error").value("Not Found"))
                .andExpect(jsonPath("$.message").exists())
                .andExpect(jsonPath("$.timestamp").exists());

        // Listagem nao exibe o evento removido
        mockMvc.perform(authenticated(get(BASE_URL)).param("size", "100"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[*].id", not(hasItem((int) id))));

        // Registro continua fisicamente no banco, com auditoria da exclusao
        var audit = jdbcTemplate.queryForMap(
                "SELECT deleted, deleted_at, deleted_by, updated_by FROM events WHERE id = ?", id);
        assertThat(audit.get("deleted")).isEqualTo(true);
        assertThat(audit.get("deleted_at")).isNotNull();
        assertThat(audit.get("deleted_by")).isEqualTo("tester");
        assertThat(audit.get("updated_by")).isEqualTo("tester");
    }

    @Test
    @DisplayName("Deve retornar 400 com fieldErrors quando o payload for invalido")
    void shouldReturnValidationErrors() throws Exception {
        EventRequestDTO invalid = new EventRequestDTO(
                "x".repeat(101), null, LocalDateTime.now().minusDays(1), "");

        mockMvc.perform(authenticated(post(BASE_URL))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(invalid)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.fieldErrors[*].field", hasItem("title")))
                .andExpect(jsonPath("$.fieldErrors[*].field", hasItem("eventDateTime")))
                .andExpect(jsonPath("$.fieldErrors[*].field", hasItem("location")));
    }

    @Test
    @DisplayName("Todos os endpoints de /api/events devem exigir token (401 sem Authorization)")
    void shouldRejectAllEndpointsWithoutToken() throws Exception {
        String body = objectMapper.writeValueAsString(new EventRequestDTO(
                "Evento", null, LocalDateTime.now().plusDays(1), "Local"));

        List<MockHttpServletRequestBuilder> requests = List.of(
                get(BASE_URL),
                get(BASE_URL + "/1"),
                post(BASE_URL).contentType(MediaType.APPLICATION_JSON).content(body),
                put(BASE_URL + "/1").contentType(MediaType.APPLICATION_JSON).content(body),
                delete(BASE_URL + "/1"));

        for (MockHttpServletRequestBuilder request : requests) {
            mockMvc.perform(request)
                    .andExpect(status().isUnauthorized())
                    .andExpect(header().string(HttpHeaders.WWW_AUTHENTICATE, "Bearer"))
                    .andExpect(jsonPath("$.status").value(401))
                    .andExpect(jsonPath("$.error").value("Unauthorized"))
                    .andExpect(jsonPath("$.message").exists());
        }
    }

    @Test
    @DisplayName("Deve retornar 401 para token invalido ou adulterado")
    void shouldRejectInvalidToken() throws Exception {
        mockMvc.perform(get(BASE_URL).header(HttpHeaders.AUTHORIZATION, "Bearer token.invalido.qualquer"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.message").value("Token inválido ou expirado. Faça login novamente."));

        String tampered = bearerToken.substring(0, bearerToken.length() - 4) + "abcd";
        mockMvc.perform(get(BASE_URL).header(HttpHeaders.AUTHORIZATION, tampered))
                .andExpect(status().isUnauthorized());
    }
}
