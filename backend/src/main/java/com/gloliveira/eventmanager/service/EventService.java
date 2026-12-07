package com.gloliveira.eventmanager.service;

import com.gloliveira.eventmanager.domain.entity.Event;
import com.gloliveira.eventmanager.dto.request.EventFilterDTO;
import com.gloliveira.eventmanager.dto.request.EventRequestDTO;
import com.gloliveira.eventmanager.dto.response.EventResponseDTO;
import com.gloliveira.eventmanager.exception.InvalidFilterException;
import com.gloliveira.eventmanager.exception.ResourceNotFoundException;
import com.gloliveira.eventmanager.repository.EventRepository;
import com.gloliveira.eventmanager.repository.EventSpecifications;
import com.gloliveira.eventmanager.security.CurrentUserService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.time.LocalDateTime;

/**
 * Regras de negócio do CRUD de eventos.
 * <p>
 * Pontos importantes:
 * <ul>
 *     <li><b>Soft delete</b>: {@link #delete(Long)} marca {@code deleted = true} e preenche
 *     {@code deletedAt}/{@code deletedBy} com o instante e o username do JWT; o registro permanece
 *     no banco e some das consultas pelo filtro da entidade;</li>
 *     <li><b>Auditoria de usuário</b>: {@code createdBy}/{@code updatedBy} vêm do
 *     {@link CurrentUserService} (subject do token);</li>
 *     <li><b>Somente eventos ativos</b> podem ser lidos, alterados ou excluídos; os demais geram
 *     {@link ResourceNotFoundException} (HTTP 404);</li>
 *     <li><b>Normalização</b>: textos são gravados sem espaços nas bordas e descrição vazia vira {@code null}.</li>
 * </ul>
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class EventService {

    /** Ordenação aplicada quando o cliente não informa {@code sort}: próximos eventos primeiro. */
    static final Sort DEFAULT_SORT = Sort.by(Sort.Direction.ASC, "eventDateTime");

    private final EventRepository eventRepository;
    private final CurrentUserService currentUserService;

    /**
     * Lista eventos ativos de forma paginada, sem filtros.
     *
     * @see #findAll(EventFilterDTO, Pageable)
     */
    @Transactional(readOnly = true)
    public Page<EventResponseDTO> findAll(Pageable pageable) {
        return findAll(EventFilterDTO.none(), pageable);
    }

    /**
     * Lista eventos ativos de forma paginada, aplicando os filtros informados (título, local e
     * intervalo de datas, combinados com AND; filtros vazios são ignorados).
     *
     * @param filter   filtros opcionais; {@code null} equivale a nenhum filtro
     * @param pageable página, tamanho e ordenação solicitados; sem ordenação, aplica {@link #DEFAULT_SORT}
     * @return página de eventos convertidos para DTO (o total considera apenas os eventos filtrados)
     * @throws InvalidFilterException se a data inicial for posterior à final
     */
    @Transactional(readOnly = true)
    public Page<EventResponseDTO> findAll(EventFilterDTO filter, Pageable pageable) {
        EventFilterDTO effectiveFilter = filter == null ? EventFilterDTO.none() : filter;
        if (effectiveFilter.hasInvertedDateRange()) {
            throw InvalidFilterException.invertedDateRange();
        }
        Pageable effective = pageable.getSort().isSorted()
                ? pageable
                : PageRequest.of(pageable.getPageNumber(), pageable.getPageSize(), DEFAULT_SORT);
        return eventRepository.findAll(EventSpecifications.from(effectiveFilter), effective)
                .map(EventResponseDTO::fromEntity);
    }

    /**
     * Busca um evento ativo pelo ID.
     *
     * @throws ResourceNotFoundException se o evento não existir ou tiver sido removido
     */
    @Transactional(readOnly = true)
    public EventResponseDTO findById(Long id) {
        return EventResponseDTO.fromEntity(getActiveEvent(id));
    }

    /**
     * Cria um novo evento. {@code createdAt}/{@code updatedAt} são preenchidos pela própria entidade
     * ({@code @PrePersist}).
     */
    @Transactional
    public EventResponseDTO create(EventRequestDTO request) {
        String username = currentUserService.requireUsername();
        Event event = new Event();
        applyRequest(event, request);
        event.setCreatedBy(username);
        event.setUpdatedBy(username);
        Event saved = eventRepository.save(event);
        log.info("Evento criado: id={} by={}", saved.getId(), username);
        return EventResponseDTO.fromEntity(saved);
    }

    /**
     * Atualiza todos os campos editáveis de um evento ativo (semântica de PUT).
     * O {@code saveAndFlush} força o {@code @PreUpdate}, para que o {@code updatedAt} retornado já
     * reflita a alteração.
     *
     * @throws ResourceNotFoundException se o evento não existir ou tiver sido removido
     */
    @Transactional
    public EventResponseDTO update(Long id, EventRequestDTO request) {
        String username = currentUserService.requireUsername();
        Event event = getActiveEvent(id);
        applyRequest(event, request);
        event.setUpdatedBy(username);
        Event saved = eventRepository.saveAndFlush(event);
        log.info("Evento atualizado: id={} by={}", saved.getId(), username);
        return EventResponseDTO.fromEntity(saved);
    }

    /**
     * Remove logicamente um evento (soft delete), registrando {@code deletedAt} e {@code deletedBy}.
     * Excluir duas vezes resulta em 404 na segunda chamada.
     *
     * @throws ResourceNotFoundException se o evento não existir ou já tiver sido removido
     */
    @Transactional
    public void delete(Long id) {
        String username = currentUserService.requireUsername();
        Event event = getActiveEvent(id);
        event.setDeleted(true);
        event.setDeletedAt(LocalDateTime.now());
        event.setDeletedBy(username);
        event.setUpdatedBy(username);
        eventRepository.save(event);
        log.info("Evento removido logicamente (soft delete): id={} by={}", id, username);
    }

    /**
     * Carrega um evento ativo. O filtro {@code !isDeleted()} é redundante com o {@code @SQLRestriction}
     * da entidade, mas mantido de forma defensiva caso a consulta mude no futuro.
     */
    private Event getActiveEvent(Long id) {
        return eventRepository.findById(id)
                .filter(event -> !event.isDeleted())
                .orElseThrow(() -> ResourceNotFoundException.event(id));
    }

    /** Copia os dados do DTO para a entidade aplicando a normalização dos textos. */
    private void applyRequest(Event event, EventRequestDTO request) {
        event.setTitle(request.title().trim());
        event.setDescription(StringUtils.hasText(request.description()) ? request.description().trim() : null);
        event.setEventDateTime(request.eventDateTime());
        event.setLocation(request.location().trim());
    }
}
