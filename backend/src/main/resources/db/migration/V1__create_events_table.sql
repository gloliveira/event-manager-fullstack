CREATE TABLE events (
    id              BIGSERIAL       PRIMARY KEY,
    title           VARCHAR(100)    NOT NULL,
    description     VARCHAR(1000),
    event_date_time TIMESTAMP       NOT NULL,
    location        VARCHAR(200)    NOT NULL,
    deleted         BOOLEAN         NOT NULL DEFAULT FALSE,
    created_at      TIMESTAMP       NOT NULL,
    updated_at      TIMESTAMP       NOT NULL
);

-- Indice composto para a listagem paginada padrao: WHERE deleted = false ORDER BY event_date_time
CREATE INDEX idx_events_deleted_event_date_time ON events (deleted, event_date_time);
