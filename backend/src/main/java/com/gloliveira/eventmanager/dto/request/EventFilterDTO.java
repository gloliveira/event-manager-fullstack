package com.gloliveira.eventmanager.dto.request;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Size;
import org.springframework.format.annotation.DateTimeFormat;

import java.time.LocalDate;

/**
 * Filtros opcionais da listagem de eventos ({@code GET /api/events}), recebidos como query params.
 * <p>
 * Todos os campos são opcionais e se combinam com <b>AND</b>; sem nenhum filtro a listagem retorna
 * todos os eventos ativos. Campos nulos ou em branco são ignorados.
 *
 * <ul>
 *     <li>{@code title} e {@code location}: busca por <i>trecho</i>, sem diferenciar maiúsculas de
 *     minúsculas ({@code "angular"} encontra {@code "Workshop Angular 21"});</li>
 *     <li>{@code dateFrom} e {@code dateTo}: intervalo de <b>dias</b>, ambos inclusivos. Para filtrar
 *     um único dia, informe a mesma data nos dois campos.</li>
 * </ul>
 * Regras de consistência (ex.: {@code dateFrom} posterior a {@code dateTo}) são verificadas em
 * {@code EventService} e resultam em HTTP 400.
 *
 * @param title    trecho do título (até 100 caracteres, o mesmo limite da coluna)
 * @param location trecho do local (até 200 caracteres, o mesmo limite da coluna)
 * @param dateFrom primeiro dia do intervalo (inclusive), formato {@code yyyy-MM-dd}
 * @param dateTo   último dia do intervalo (inclusive), formato {@code yyyy-MM-dd}
 */
@Schema(description = "Filtros opcionais da listagem de eventos (combinados com AND)")
public record EventFilterDTO(

        @Schema(description = "Trecho do título (sem diferenciar maiúsculas/minúsculas)", example = "angular")
        @Size(max = 100, message = "O filtro de título deve ter no máximo 100 caracteres")
        String title,

        @Schema(description = "Trecho do local (sem diferenciar maiúsculas/minúsculas)", example = "são paulo")
        @Size(max = 200, message = "O filtro de local deve ter no máximo 200 caracteres")
        String location,

        @Schema(description = "Eventos a partir deste dia, inclusive (yyyy-MM-dd)", example = "2027-03-01")
        @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
        LocalDate dateFrom,

        @Schema(description = "Eventos até este dia, inclusive (yyyy-MM-dd)", example = "2027-03-31")
        @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
        LocalDate dateTo
) {

    /** Filtro vazio: equivale a listar todos os eventos ativos. */
    public static EventFilterDTO none() {
        return new EventFilterDTO(null, null, null, null);
    }

    /** {@code true} quando o intervalo de datas está invertido ({@code dateFrom} depois de {@code dateTo}). */
    public boolean hasInvertedDateRange() {
        return dateFrom != null && dateTo != null && dateFrom.isAfter(dateTo);
    }
}
