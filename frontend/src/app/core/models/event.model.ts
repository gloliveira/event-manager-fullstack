/**
 * Evento retornado pela API (`EventResponseDTO`).
 * Datas chegam como `LocalDateTime` ISO sem fuso (ex.: `2027-03-15T19:00:00`) e são tratadas
 * como horário local pelo `DatePipe`.
 */
export interface Event {
  id: number;
  title: string;
  description?: string | null;
  eventDateTime: string;
  location: string;
  /** Username (JWT) de quem criou. Pode ser nulo em registros antigos. */
  createdBy?: string | null;
  /** Username da última alteração. */
  updatedBy?: string | null;
  createdAt: string;
  updatedAt: string;
}

/** Payload de criação/edição (`EventRequestDTO`). Limites: título 100, descrição 1000, local 200. */
export interface EventRequest {
  title: string;
  description?: string | null;
  /** Formato `yyyy-MM-ddTHH:mm:ss`. */
  eventDateTime: string;
  location: string;
}

/**
 * Filtros opcionais da listagem (query params de `GET /api/events`). Campos ausentes ou vazios são
 * ignorados; todos os preenchidos se combinam com AND.
 */
export interface EventFilter {
  /** Trecho do título, sem diferenciar maiúsculas/minúsculas (até 100 caracteres). */
  title?: string;
  /** Trecho do local, sem diferenciar maiúsculas/minúsculas (até 200 caracteres). */
  location?: string;
  /** Primeiro dia do intervalo, inclusive (`yyyy-MM-dd`). */
  dateFrom?: string;
  /** Último dia do intervalo, inclusive (`yyyy-MM-dd`). */
  dateTo?: string;
}
