package com.gloliveira.eventmanager.dto.response;

import io.swagger.v3.oas.annotations.media.Schema;
import org.springframework.data.domain.Page;

import java.util.List;

/**
 * Envelope de paginação com contrato JSON estável, consumido diretamente pelo {@code mat-paginator}
 * do frontend. Evita serializar o {@code PageImpl} do Spring Data, cujo formato é interno e pode mudar
 * entre versões.
 *
 * @param content       itens da página atual
 * @param page          índice da página (base 0)
 * @param size          tamanho de página solicitado
 * @param totalElements total de registros ativos
 * @param totalPages    total de páginas
 * @param first         indica se é a primeira página
 * @param last          indica se é a última página
 * @param <T>           tipo dos itens
 */
@Schema(description = "Envelope de resposta paginada")
public record PageResponseDTO<T>(
        List<T> content,
        int page,
        int size,
        long totalElements,
        int totalPages,
        boolean first,
        boolean last
) {

    public static <T> PageResponseDTO<T> from(Page<T> page) {
        return new PageResponseDTO<>(
                page.getContent(),
                page.getNumber(),
                page.getSize(),
                page.getTotalElements(),
                page.getTotalPages(),
                page.isFirst(),
                page.isLast()
        );
    }
}
