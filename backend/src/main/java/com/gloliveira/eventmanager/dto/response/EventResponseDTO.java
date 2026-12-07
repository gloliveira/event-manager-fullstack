package com.gloliveira.eventmanager.dto.response;

import com.gloliveira.eventmanager.domain.entity.Event;
import io.swagger.v3.oas.annotations.media.Schema;

import java.time.LocalDateTime;

@Schema(description = "Representacao de um evento")
public record EventResponseDTO(
        Long id,
        String title,
        String description,
        LocalDateTime eventDateTime,
        String location,
        LocalDateTime createdAt,
        LocalDateTime updatedAt
) {

    public static EventResponseDTO fromEntity(Event event) {
        return new EventResponseDTO(
                event.getId(),
                event.getTitle(),
                event.getDescription(),
                event.getEventDateTime(),
                event.getLocation(),
                event.getCreatedAt(),
                event.getUpdatedAt()
        );
    }
}
