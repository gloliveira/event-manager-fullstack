package com.gloliveira.eventmanager.domain.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.PrePersist;
import jakarta.persistence.PreUpdate;
import jakarta.persistence.Table;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import lombok.ToString;
import org.hibernate.annotations.SQLRestriction;

import java.time.LocalDateTime;
import java.util.Objects;

/**
 * Evento cadastrado no sistema (tabela {@code events}, criada em {@code V1__create_events_table.sql}).
 *
 * <h2>Soft delete</h2>
 * {@code @SQLRestriction("deleted = false")} faz o Hibernate acrescentar o filtro em <b>todas</b> as
 * consultas da entidade ({@code findAll}, {@code findById}, consultas derivadas), então registros
 * removidos ficam invisíveis para a aplicação sem que cada query precise lembrar disso.
 *
 * <h2>Auditoria</h2>
 * {@code createdAt} e {@code updatedAt} são preenchidos pelos callbacks {@link #onCreate()} e
 * {@link #onUpdate()}, independentemente do que o cliente envie.
 *
 * <h2>equals/hashCode</h2>
 * Baseados apenas no {@code id} (e hashCode constante por classe), padrão seguro para entidades JPA
 * cujo ID é gerado pelo banco: o objeto mantém o mesmo hash antes e depois de ser persistido.
 */
@Entity
@Table(name = "events")
@SQLRestriction("deleted = false")
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
@ToString
public class Event {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "title", nullable = false, length = 100)
    private String title;

    @Column(name = "description", length = 1000)
    private String description;

    @Column(name = "event_date_time", nullable = false)
    private LocalDateTime eventDateTime;

    @Column(name = "location", nullable = false, length = 200)
    private String location;

    @Builder.Default
    @Column(name = "deleted", nullable = false)
    private boolean deleted = false;

    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt;

    @Column(name = "updated_at", nullable = false)
    private LocalDateTime updatedAt;

    /** Executado pelo JPA antes do INSERT: define as duas datas de auditoria com o mesmo instante. */
    @PrePersist
    protected void onCreate() {
        LocalDateTime now = LocalDateTime.now();
        this.createdAt = now;
        this.updatedAt = now;
    }

    /** Executado pelo JPA antes de cada UPDATE (inclusive o soft delete). */
    @PreUpdate
    protected void onUpdate() {
        this.updatedAt = LocalDateTime.now();
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof Event other)) return false;
        return id != null && Objects.equals(id, other.id);
    }

    @Override
    public int hashCode() {
        return getClass().hashCode();
    }
}
