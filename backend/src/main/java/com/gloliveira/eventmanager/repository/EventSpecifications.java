package com.gloliveira.eventmanager.repository;

import com.gloliveira.eventmanager.domain.entity.Event;
import com.gloliveira.eventmanager.dto.request.EventFilterDTO;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.util.StringUtils;

import java.time.LocalDate;
import java.util.Locale;

/**
 * Monta a consulta dinâmica da listagem de eventos a partir de um {@link EventFilterDTO}.
 * <p>
 * Cada filtro vira um predicado (<i>Specification</i>) independente; só entram na consulta os filtros
 * informados, combinados com AND. Os valores sempre vão como <b>parâmetros</b> da query (nunca
 * concatenados em SQL), então não há risco de SQL injection. O filtro de soft delete continua sendo
 * aplicado pelo {@code @SQLRestriction} da entidade.
 */
public final class EventSpecifications {

    /** Caractere de escape usado nos {@code LIKE} (ver {@link #escapeLike(String)}). */
    private static final char LIKE_ESCAPE = '\\';

    private EventSpecifications() {
    }

    /** Combina todos os filtros informados; sem filtros, devolve uma especificação que não restringe nada. */
    public static Specification<Event> from(EventFilterDTO filter) {
        EventFilterDTO safe = filter == null ? EventFilterDTO.none() : filter;
        return Specification.allOf(
                titleContains(safe.title()),
                locationContains(safe.location()),
                dateFrom(safe.dateFrom()),
                dateTo(safe.dateTo()));
    }

    /** Título contém o trecho, ignorando maiúsculas/minúsculas. Nulo ou em branco não filtra. */
    static Specification<Event> titleContains(String text) {
        return containsIgnoreCase("title", text);
    }

    /** Local contém o trecho, ignorando maiúsculas/minúsculas. Nulo ou em branco não filtra. */
    static Specification<Event> locationContains(String text) {
        return containsIgnoreCase("location", text);
    }

    /** Eventos a partir de 00:00 do dia informado (inclusive). */
    static Specification<Event> dateFrom(LocalDate day) {
        if (day == null) {
            return null;
        }
        return (root, query, cb) -> cb.greaterThanOrEqualTo(root.get("eventDateTime"), day.atStartOfDay());
    }

    /**
     * Eventos até o fim do dia informado (inclusive). Usa "menor que 00:00 do dia seguinte" em vez de
     * 23:59:59, para não perder eventos com frações de segundo.
     */
    static Specification<Event> dateTo(LocalDate day) {
        if (day == null) {
            return null;
        }
        return (root, query, cb) -> cb.lessThan(root.get("eventDateTime"), day.plusDays(1).atStartOfDay());
    }

    private static Specification<Event> containsIgnoreCase(String attribute, String text) {
        if (!StringUtils.hasText(text)) {
            return null; // null é ignorado por Specification.allOf
        }
        String pattern = "%" + escapeLike(text.trim().toLowerCase(Locale.ROOT)) + "%";
        return (root, query, cb) -> cb.like(cb.lower(root.get(attribute)), pattern, LIKE_ESCAPE);
    }

    /**
     * Neutraliza os curingas do LIKE ({@code %} e {@code _}) e o próprio escape digitados pelo usuário,
     * para que "100%" busque literalmente "100%" em vez de casar qualquer coisa.
     */
    static String escapeLike(String text) {
        return text
                .replace("\\", "\\\\")
                .replace("%", "\\%")
                .replace("_", "\\_");
    }
}
