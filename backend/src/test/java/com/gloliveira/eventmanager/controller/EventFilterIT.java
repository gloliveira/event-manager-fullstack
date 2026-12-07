package com.gloliveira.eventmanager.controller;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.gloliveira.eventmanager.support.AuthTestSupport;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.HttpHeaders;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

import java.sql.Timestamp;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.hasItem;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Testes de integração dos filtros da listagem ({@code GET /api/events?title=&location=&dateFrom=&dateTo=}),
 * executando o SQL real gerado pelo Hibernate (H2 em modo PostgreSQL).
 * <p>
 * A massa de dados fica no ano <b>2040</b>, longe das datas usadas pelos outros testes (que compartilham o
 * mesmo banco em memória), e é recriada antes de cada teste. Inclui um evento removido logicamente para
 * garantir que ele nunca apareça, com ou sem filtro.
 */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@DisplayName("EventController - filtros por titulo, local e data (H2 + JWT)")
class EventFilterIT {

    private static final String BASE_URL = "/api/events";

    private static final String ANGULAR_WORKSHOP = "Workshop Angular 21";
    private static final String JAVA_TALK = "Palestra Java 21";
    private static final String ANGULAR_MEETUP = "Meetup ANGULAR Avancado";
    private static final String SPECIAL = "Desconto 100% Evento_Especial";
    private static final String REMOVED = "Angular Removido";

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    private String bearerToken;

    @BeforeEach
    void seed() throws Exception {
        bearerToken = AuthTestSupport.bearerToken(mockMvc, objectMapper);

        jdbcTemplate.update("DELETE FROM events WHERE event_date_time >= ?", Timestamp.valueOf("2040-01-01 00:00:00"));
        insert(ANGULAR_WORKSHOP, "Centro de Convencoes - sao paulo", LocalDateTime.of(2040, 3, 10, 9, 0), false);
        insert(JAVA_TALK, "Auditorio Rio de Janeiro", LocalDateTime.of(2040, 3, 15, 23, 30), false);
        insert(ANGULAR_MEETUP, "Online", LocalDateTime.of(2040, 4, 1, 0, 0), false);
        insert(SPECIAL, "Sala 5", LocalDateTime.of(2040, 5, 20, 10, 0), false);
        insert(REMOVED, "Online", LocalDateTime.of(2040, 3, 12, 10, 0), true);
    }

    private void insert(String title, String location, LocalDateTime dateTime, boolean deleted) {
        jdbcTemplate.update("""
                        INSERT INTO events (title, description, event_date_time, location, deleted, created_at, updated_at)
                        VALUES (?, NULL, ?, ?, ?, ?, ?)
                        """,
                title, Timestamp.valueOf(dateTime), location, deleted,
                Timestamp.valueOf(LocalDateTime.now()), Timestamp.valueOf(LocalDateTime.now()));
    }

    /** Chama a listagem autenticada com os pares chave/valor informados e devolve os títulos retornados. */
    private List<String> titlesFor(String... keyValues) throws Exception {
        JsonNode body = objectMapper.readTree(perform(keyValues).andExpect(status().isOk()).andReturn()
                .getResponse().getContentAsString());
        List<String> titles = new ArrayList<>();
        body.get("content").forEach(node -> titles.add(node.get("title").asText()));
        return titles;
    }

    private org.springframework.test.web.servlet.ResultActions perform(String... keyValues) throws Exception {
        MockHttpServletRequestBuilder request = get(BASE_URL)
                .header(HttpHeaders.AUTHORIZATION, bearerToken)
                .param("size", "100");
        for (int i = 0; i < keyValues.length; i += 2) {
            request.param(keyValues[i], keyValues[i + 1]);
        }
        return mockMvc.perform(request);
    }

    @Test
    @DisplayName("Titulo: busca por trecho sem diferenciar maiusculas e nunca retorna evento removido")
    void shouldFilterByTitleIgnoringCase() throws Exception {
        assertThat(titlesFor("title", "angular"))
                .containsExactly(ANGULAR_WORKSHOP, ANGULAR_MEETUP)
                .doesNotContain(REMOVED);
        assertThat(titlesFor("title", "ANGULAR 21")).containsExactly(ANGULAR_WORKSHOP);
    }

    @Test
    @DisplayName("Local: busca por trecho sem diferenciar maiusculas")
    void shouldFilterByLocationIgnoringCase() throws Exception {
        assertThat(titlesFor("location", "SAO PAULO")).containsExactly(ANGULAR_WORKSHOP);
        assertThat(titlesFor("location", "rio")).containsExactly(JAVA_TALK);
    }

    @Test
    @DisplayName("Data: um unico dia (dateFrom = dateTo) inclui eventos ate 23:59 do dia")
    void shouldFilterBySingleDayIncludingEndOfDay() throws Exception {
        assertThat(titlesFor("dateFrom", "2040-03-15", "dateTo", "2040-03-15")).containsExactly(JAVA_TALK);
        // O evento das 00:00 do dia 01/04 pertence ao dia 01/04, e nao ao dia 31/03.
        assertThat(titlesFor("dateFrom", "2040-04-01", "dateTo", "2040-04-01")).containsExactly(ANGULAR_MEETUP);
        assertThat(titlesFor("dateFrom", "2040-03-31", "dateTo", "2040-03-31")).isEmpty();
    }

    @Test
    @DisplayName("Data: intervalo inclusivo e apenas dateFrom ou apenas dateTo")
    void shouldFilterByDateRange() throws Exception {
        assertThat(titlesFor("dateFrom", "2040-03-10", "dateTo", "2040-03-31"))
                .containsExactly(ANGULAR_WORKSHOP, JAVA_TALK);

        assertThat(titlesFor("dateFrom", "2040-04-01")).containsExactly(ANGULAR_MEETUP, SPECIAL);

        assertThat(titlesFor("dateTo", "2040-03-10"))
                .contains(ANGULAR_WORKSHOP)
                .doesNotContain(JAVA_TALK, ANGULAR_MEETUP, SPECIAL);
    }

    @Test
    @DisplayName("Combinados: os filtros se aplicam em conjunto (AND)")
    void shouldCombineFiltersWithAnd() throws Exception {
        assertThat(titlesFor("title", "angular", "dateFrom", "2040-03-01", "dateTo", "2040-03-31"))
                .containsExactly(ANGULAR_WORKSHOP);
        assertThat(titlesFor("title", "angular", "location", "online")).containsExactly(ANGULAR_MEETUP);
        assertThat(titlesFor("title", "java", "location", "online")).isEmpty();
    }

    @Test
    @DisplayName("Curingas do LIKE (% e _) digitados pelo usuario sao tratados como texto literal")
    void shouldTreatLikeWildcardsLiterally() throws Exception {
        assertThat(titlesFor("title", "100%")).containsExactly(SPECIAL);
        assertThat(titlesFor("title", "%")).containsExactly(SPECIAL);
        assertThat(titlesFor("title", "o_e")).containsExactly(SPECIAL);
        assertThat(titlesFor("title", "\\")).isEmpty();
    }

    @Test
    @DisplayName("Filtros vazios ou em branco sao ignorados e o total reflete apenas o resultado filtrado")
    void shouldIgnoreBlankFiltersAndReportFilteredTotal() throws Exception {
        assertThat(titlesFor("title", "   ", "location", "", "dateFrom", ""))
                .contains(ANGULAR_WORKSHOP, JAVA_TALK, ANGULAR_MEETUP, SPECIAL)
                .doesNotContain(REMOVED);

        perform("title", "angular")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalElements").value(2))
                .andExpect(jsonPath("$.totalPages").value(1))
                .andExpect(jsonPath("$.content[*].title", hasItem(ANGULAR_WORKSHOP)))
                .andExpect(jsonPath("$.content[*].title", hasItem(ANGULAR_MEETUP)));
    }

    @Test
    @DisplayName("Intervalo de datas invertido retorna 400 com mensagem explicativa")
    void shouldRejectInvertedDateRange() throws Exception {
        perform("dateFrom", "2040-03-31", "dateTo", "2040-03-01")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.message").value(
                        "A data final (dateTo) deve ser igual ou posterior à data inicial (dateFrom)."));
    }

    @Test
    @DisplayName("Data mal formatada ou filtro acima do limite de tamanho retornam 400")
    void shouldRejectMalformedFilters() throws Exception {
        perform("dateFrom", "15/03/2040").andExpect(status().isBadRequest());
        perform("dateTo", "nao-e-data").andExpect(status().isBadRequest());

        perform("title", "x".repeat(101))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fieldErrors[*].field", hasItem("title")));
    }

    @Test
    @DisplayName("Filtros nao burlam a autenticacao: sem token a listagem filtrada retorna 401")
    void shouldStillRequireTokenWhenFiltering() throws Exception {
        mockMvc.perform(get(BASE_URL).param("title", "angular"))
                .andExpect(status().isUnauthorized());
    }
}
