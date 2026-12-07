package com.gloliveira.eventmanager.repository;

import com.gloliveira.eventmanager.domain.entity.Event;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.stereotype.Repository;

/**
 * Repositório de eventos. Os métodos herdados de {@link JpaRepository} (inclusive paginação com
 * {@code findAll(Pageable)}) já aplicam o filtro {@code deleted = false} via {@code @SQLRestriction}
 * na entidade; a consulta paginada padrão é atendida pelo índice {@code (deleted, event_date_time)}.
 * <p>
 * {@link JpaSpecificationExecutor} adiciona {@code findAll(Specification, Pageable)}, usado na busca com
 * filtros por título, local e data (ver {@link EventSpecifications}).
 */
@Repository
public interface EventRepository extends JpaRepository<Event, Long>, JpaSpecificationExecutor<Event> {
}
