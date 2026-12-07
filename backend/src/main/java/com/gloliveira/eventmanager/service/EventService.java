package com.gloliveira.eventmanager.service;

import com.gloliveira.eventmanager.domain.entity.Event;
import com.gloliveira.eventmanager.dto.request.EventRequestDTO;
import com.gloliveira.eventmanager.dto.response.EventResponseDTO;
import com.gloliveira.eventmanager.exception.ResourceNotFoundException;
import com.gloliveira.eventmanager.repository.EventRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

@Slf4j
@Service
@RequiredArgsConstructor
public class EventService {

    static final Sort DEFAULT_SORT = Sort.by(Sort.Direction.ASC, "eventDateTime");

    private final EventRepository eventRepository;

    @Transactional(readOnly = true)
    public Page<EventResponseDTO> findAll(Pageable pageable) {
        Pageable effective = pageable.getSort().isSorted()
                ? pageable
                : PageRequest.of(pageable.getPageNumber(), pageable.getPageSize(), DEFAULT_SORT);
        return eventRepository.findAll(effective).map(EventResponseDTO::fromEntity);
    }

    @Transactional(readOnly = true)
    public EventResponseDTO findById(Long id) {
        return EventResponseDTO.fromEntity(getActiveEvent(id));
    }

    @Transactional
    public EventResponseDTO create(EventRequestDTO request) {
        Event event = new Event();
        applyRequest(event, request);
        Event saved = eventRepository.save(event);
        log.info("Evento criado: id={}", saved.getId());
        return EventResponseDTO.fromEntity(saved);
    }

    @Transactional
    public EventResponseDTO update(Long id, EventRequestDTO request) {
        Event event = getActiveEvent(id);
        applyRequest(event, request);
        Event saved = eventRepository.saveAndFlush(event);
        log.info("Evento atualizado: id={}", saved.getId());
        return EventResponseDTO.fromEntity(saved);
    }

    @Transactional
    public void delete(Long id) {
        Event event = getActiveEvent(id);
        event.setDeleted(true);
        eventRepository.save(event);
        log.info("Evento removido logicamente (soft delete): id={}", id);
    }

    private Event getActiveEvent(Long id) {
        return eventRepository.findById(id)
                .filter(event -> !event.isDeleted())
                .orElseThrow(() -> ResourceNotFoundException.event(id));
    }

    private void applyRequest(Event event, EventRequestDTO request) {
        event.setTitle(request.title().trim());
        event.setDescription(StringUtils.hasText(request.description()) ? request.description().trim() : null);
        event.setEventDateTime(request.eventDateTime());
        event.setLocation(request.location().trim());
    }
}
