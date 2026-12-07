package com.gloliveira.eventmanager.controller;

import com.gloliveira.eventmanager.config.OpenApiConfig;
import com.gloliveira.eventmanager.dto.request.EventFilterDTO;
import com.gloliveira.eventmanager.dto.request.EventRequestDTO;
import com.gloliveira.eventmanager.dto.response.EventResponseDTO;
import com.gloliveira.eventmanager.dto.response.PageResponseDTO;
import com.gloliveira.eventmanager.exception.ErrorResponse;
import com.gloliveira.eventmanager.service.EventService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springdoc.core.annotations.ParameterObject;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

import java.net.URI;

/**
 * Endpoints REST de eventos ({@code /api/events}).
 * <p>
 * Todas as rotas exigem token JWT ({@code Authorization: Bearer <token>}), regra aplicada em
 * {@code SecurityConfig}. Respostas de sucesso:
 * <ul>
 *     <li>{@code GET /api/events} — 200 com {@link PageResponseDTO} (parâmetros {@code page}, {@code size},
 *     {@code sort} e os filtros opcionais de {@link EventFilterDTO}: {@code title}, {@code location},
 *     {@code dateFrom}, {@code dateTo});</li>
 *     <li>{@code GET /api/events/{id}} — 200;</li>
 *     <li>{@code POST /api/events} — 201 com header {@code Location} apontando para o novo recurso;</li>
 *     <li>{@code PUT /api/events/{id}} — 200;</li>
 *     <li>{@code DELETE /api/events/{id}} — 204 (soft delete).</li>
 * </ul>
 * Erros (400, 401, 404) seguem o contrato {@link ErrorResponse}.
 */
@RestController
@RequestMapping("/api/events")
@RequiredArgsConstructor
@Tag(name = "Eventos", description = "Gestão de eventos (CRUD com paginação e soft delete)")
@SecurityRequirement(name = OpenApiConfig.BEARER_SCHEME)
@ApiResponse(responseCode = "401", description = "Token ausente, inválido ou expirado",
        content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
public class EventController {

    private final EventService eventService;

    @GetMapping
    @Operation(summary = "Lista eventos ativos de forma paginada, com filtros opcionais",
            description = "Ordenação padrão por eventDateTime ascendente. Filtros opcionais (combinados com AND): "
                    + "title e location (trecho, sem diferenciar maiúsculas/minúsculas) e dateFrom/dateTo "
                    + "(intervalo de dias, inclusivo, yyyy-MM-dd). "
                    + "Ex.: ?title=angular&location=são paulo&dateFrom=2027-03-01&dateTo=2027-03-31&page=0&size=10&sort=title,asc")
    @ApiResponse(responseCode = "200", description = "Página de eventos (o total considera apenas os eventos filtrados)")
    @ApiResponse(responseCode = "400", description = "Filtro inválido (ex.: dateFrom posterior a dateTo, data mal formatada)",
            content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    public ResponseEntity<PageResponseDTO<EventResponseDTO>> findAll(
            @ParameterObject @Valid EventFilterDTO filter,
            @ParameterObject
            @PageableDefault(size = 10, sort = "eventDateTime", direction = Sort.Direction.ASC) Pageable pageable) {
        return ResponseEntity.ok(PageResponseDTO.from(eventService.findAll(filter, pageable)));
    }

    @GetMapping("/{id}")
    @Operation(summary = "Busca um evento pelo ID")
    @ApiResponse(responseCode = "200", description = "Evento encontrado")
    @ApiResponse(responseCode = "404", description = "Evento inexistente ou removido",
            content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    public ResponseEntity<EventResponseDTO> findById(@Parameter(description = "ID do evento") @PathVariable Long id) {
        return ResponseEntity.ok(eventService.findById(id));
    }

    @PostMapping
    @Operation(summary = "Cria um novo evento")
    @ApiResponse(responseCode = "201", description = "Evento criado")
    @ApiResponse(responseCode = "400", description = "Dados inválidos",
            content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    public ResponseEntity<EventResponseDTO> create(@Valid @RequestBody EventRequestDTO request) {
        EventResponseDTO created = eventService.create(request);
        URI location = ServletUriComponentsBuilder.fromCurrentRequest()
                .path("/{id}")
                .buildAndExpand(created.id())
                .toUri();
        return ResponseEntity.created(location).body(created);
    }

    @PutMapping("/{id}")
    @Operation(summary = "Atualiza um evento existente")
    @ApiResponse(responseCode = "200", description = "Evento atualizado")
    @ApiResponse(responseCode = "400", description = "Dados inválidos",
            content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    @ApiResponse(responseCode = "404", description = "Evento inexistente ou removido",
            content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    public ResponseEntity<EventResponseDTO> update(@PathVariable Long id, @Valid @RequestBody EventRequestDTO request) {
        return ResponseEntity.ok(eventService.update(id, request));
    }

    @DeleteMapping("/{id}")
    @Operation(summary = "Remove logicamente um evento (soft delete)")
    @ApiResponse(responseCode = "204", description = "Evento removido")
    @ApiResponse(responseCode = "404", description = "Evento inexistente ou já removido",
            content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    public ResponseEntity<Void> delete(@PathVariable Long id) {
        eventService.delete(id);
        return ResponseEntity.noContent().build();
    }
}
