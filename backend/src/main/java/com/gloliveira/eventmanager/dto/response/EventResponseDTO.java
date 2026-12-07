package com.gloliveira.eventmanager.dto.response;

import com.gloliveira.eventmanager.domain.entity.Event;
import io.swagger.v3.oas.annotations.media.Schema;

import java.time.LocalDateTime;

/**
 * Representação pública de um evento. Os campos {@code deleted}/{@code deletedAt}/{@code deletedBy}
 * não são expostos, pois a API só retorna eventos ativos (soft delete).
 */
@Schema(description = "Representacao de um evento")
public record EventResponseDTO(
        Long id,
        String title,
        String description,
        LocalDateTime eventDateTime,
        String location,
        String createdBy,
        String updatedBy,
        LocalDateTime createdAt,
        LocalDateTime updatedAt
) {

    /** Converte a entidade JPA no DTO de resposta (mapeamento manual, explícito e sem reflexão). */
    public static EventResponseDTO fromEntity(Event event) {
        return new EventResponseDTO(
                event.getId(),
                event.getTitle(),
                event.getDescription(),
                event.getEventDateTime(),
                event.getLocation(),
                event.getCreatedBy(),
                event.getUpdatedBy(),
                event.getCreatedAt(),
                event.getUpdatedAt()
        );
    }
}
