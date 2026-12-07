package com.gloliveira.eventmanager.repository;

import com.gloliveira.eventmanager.domain.entity.Event;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

/**
 * Consultas derivadas ja aplicam o filtro {@code deleted = false} via {@code @SQLRestriction} na entidade.
 */
@Repository
public interface EventRepository extends JpaRepository<Event, Long> {
}
