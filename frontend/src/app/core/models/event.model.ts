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
