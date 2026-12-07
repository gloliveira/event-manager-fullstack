package com.gloliveira.eventmanager.service;

import com.gloliveira.eventmanager.domain.entity.Event;
import com.gloliveira.eventmanager.dto.request.EventFilterDTO;
import com.gloliveira.eventmanager.dto.request.EventRequestDTO;
import com.gloliveira.eventmanager.dto.response.EventResponseDTO;
import com.gloliveira.eventmanager.exception.InvalidFilterException;
import com.gloliveira.eventmanager.exception.ResourceNotFoundException;
import com.gloliveira.eventmanager.repository.EventRepository;
import com.gloliveira.eventmanager.security.CurrentUserService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.ArgumentMatchers;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
@DisplayName("EventService - testes unitarios")
class EventServiceTest {

    @Mock
    private EventRepository eventRepository;

    @Mock
    private CurrentUserService currentUserService;

    @InjectMocks
    private EventService eventService;

    private LocalDateTime futureDate;
    private Event existingEvent;

    @BeforeEach
    void setUp() {
        futureDate = LocalDateTime.now().plusDays(7).withNano(0);
        existingEvent = Event.builder()
                .id(1L)
                .title("Tech Conference")
                .description("Conferencia anual")
                .eventDateTime(futureDate)
                .location("Brasilia/DF")
                .deleted(false)
                .createdBy("tester")
                .updatedBy("tester")
                .createdAt(LocalDateTime.now().minusDays(1))
                .updatedAt(LocalDateTime.now().minusDays(1))
                .build();
        org.mockito.Mockito.lenient().when(currentUserService.requireUsername()).thenReturn("tester");
    }

    @Test
    @DisplayName("Deve criar um evento e retornar o DTO com os dados persistidos")
    void shouldCreateEvent() {
        EventRequestDTO request = new EventRequestDTO("  Tech Conference  ", "Conferencia anual", futureDate, " Brasilia/DF ");
        when(eventRepository.save(any(Event.class))).thenAnswer(invocation -> {
            Event toSave = invocation.getArgument(0);
            toSave.setId(1L);
            return toSave;
        });

        EventResponseDTO response = eventService.create(request);

        ArgumentCaptor<Event> captor = ArgumentCaptor.forClass(Event.class);
        verify(eventRepository).save(captor.capture());
        Event persisted = captor.getValue();

        assertThat(response.id()).isEqualTo(1L);
        assertThat(persisted.getTitle()).isEqualTo("Tech Conference");
        assertThat(persisted.getLocation()).isEqualTo("Brasilia/DF");
        assertThat(persisted.getEventDateTime()).isEqualTo(futureDate);
        assertThat(persisted.isDeleted()).isFalse();
        assertThat(persisted.getCreatedBy()).isEqualTo("tester");
        assertThat(persisted.getUpdatedBy()).isEqualTo("tester");
        assertThat(response.createdBy()).isEqualTo("tester");
    }

    @Test
    @DisplayName("Deve retornar o evento quando o ID existir")
    void shouldFindEventById() {
        when(eventRepository.findById(1L)).thenReturn(Optional.of(existingEvent));

        EventResponseDTO response = eventService.findById(1L);

        assertThat(response.id()).isEqualTo(1L);
        assertThat(response.title()).isEqualTo("Tech Conference");
        assertThat(response.location()).isEqualTo("Brasilia/DF");
    }

    @Test
    @DisplayName("Deve lancar ResourceNotFoundException quando o ID nao existir")
    void shouldThrowNotFoundWhenIdDoesNotExist() {
        when(eventRepository.findById(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> eventService.findById(99L))
                .isInstanceOf(ResourceNotFoundException.class)
                .hasMessageContaining("99");
    }

    @Test
    @DisplayName("Deve lancar ResourceNotFoundException quando o evento estiver removido logicamente")
    void shouldThrowNotFoundWhenEventIsDeleted() {
        existingEvent.setDeleted(true);
        when(eventRepository.findById(1L)).thenReturn(Optional.of(existingEvent));

        assertThatThrownBy(() -> eventService.findById(1L))
                .isInstanceOf(ResourceNotFoundException.class);
    }

    @Test
    @DisplayName("Deve aplicar soft delete com deletedAt/deletedBy do usuario autenticado")
    void shouldSoftDeleteEvent() {
        when(eventRepository.findById(1L)).thenReturn(Optional.of(existingEvent));

        eventService.delete(1L);

        ArgumentCaptor<Event> captor = ArgumentCaptor.forClass(Event.class);
        verify(eventRepository).save(captor.capture());
        Event deleted = captor.getValue();
        assertThat(deleted.isDeleted()).isTrue();
        assertThat(deleted.getDeletedAt()).isNotNull();
        assertThat(deleted.getDeletedBy()).isEqualTo("tester");
        assertThat(deleted.getUpdatedBy()).isEqualTo("tester");
        verify(eventRepository, never()).delete(any(Event.class));
        verify(eventRepository, never()).deleteById(any());
    }

    @Test
    @DisplayName("Deve lancar ResourceNotFoundException ao excluir evento inexistente")
    void shouldThrowNotFoundWhenDeletingMissingEvent() {
        when(eventRepository.findById(42L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> eventService.delete(42L))
                .isInstanceOf(ResourceNotFoundException.class);
        verify(eventRepository, never()).save(any(Event.class));
    }

    @Test
    @DisplayName("Deve atualizar os campos do evento existente")
    void shouldUpdateEvent() {
        LocalDateTime newDate = futureDate.plusDays(3);
        EventRequestDTO request = new EventRequestDTO("Novo titulo", "", newDate, "Sao Paulo/SP");
        when(eventRepository.findById(1L)).thenReturn(Optional.of(existingEvent));
        when(eventRepository.saveAndFlush(any(Event.class))).thenAnswer(invocation -> invocation.getArgument(0));

        EventResponseDTO response = eventService.update(1L, request);

        assertThat(response.title()).isEqualTo("Novo titulo");
        assertThat(response.description()).isNull();
        assertThat(response.eventDateTime()).isEqualTo(newDate);
        assertThat(response.location()).isEqualTo("Sao Paulo/SP");
        assertThat(response.updatedBy()).isEqualTo("tester");
    }

    @Test
    @DisplayName("Deve aplicar ordenacao padrao por eventDateTime quando nenhuma ordenacao for informada")
    void shouldApplyDefaultSortWhenUnsorted() {
        Pageable unsorted = PageRequest.of(0, 10);
        when(eventRepository.findAll(ArgumentMatchers.<Specification<Event>>any(), any(Pageable.class)))
                .thenReturn(new PageImpl<>(List.of(existingEvent), PageRequest.of(0, 10, EventService.DEFAULT_SORT), 1));

        Page<EventResponseDTO> page = eventService.findAll(unsorted);

        ArgumentCaptor<Pageable> captor = ArgumentCaptor.forClass(Pageable.class);
        verify(eventRepository).findAll(ArgumentMatchers.<Specification<Event>>any(), captor.capture());
        assertThat(captor.getValue().getSort()).isEqualTo(EventService.DEFAULT_SORT);
        assertThat(page.getTotalElements()).isEqualTo(1);
        assertThat(page.getContent()).extracting(EventResponseDTO::title).containsExactly("Tech Conference");
    }

    @Test
    @DisplayName("Deve rejeitar com InvalidFilterException o intervalo de datas invertido, sem consultar o banco")
    void shouldRejectInvertedDateRange() {
        EventFilterDTO inverted = new EventFilterDTO(null, null, LocalDate.of(2027, 3, 31), LocalDate.of(2027, 3, 1));

        assertThatThrownBy(() -> eventService.findAll(inverted, PageRequest.of(0, 10)))
                .isInstanceOf(InvalidFilterException.class)
                .hasMessageContaining("dateTo");
        verifyNoInteractions(eventRepository);
    }

    @Test
    @DisplayName("Deve aceitar filtro nulo e intervalo de um unico dia (dateFrom = dateTo)")
    void shouldAcceptNullFilterAndSingleDayRange() {
        when(eventRepository.findAll(ArgumentMatchers.<Specification<Event>>any(), any(Pageable.class)))
                .thenReturn(new PageImpl<>(List.of(existingEvent)));
        LocalDate day = LocalDate.of(2027, 3, 15);

        assertThat(eventService.findAll(null, PageRequest.of(0, 10)).getContent()).hasSize(1);
        assertThat(eventService.findAll(new EventFilterDTO(null, null, day, day), PageRequest.of(0, 10)).getContent())
                .hasSize(1);
    }
}
