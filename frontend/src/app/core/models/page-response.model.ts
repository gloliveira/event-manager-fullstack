/** Envelope de paginação retornado pela API (`PageResponseDTO`). */
export interface PageResponse<T> {
  content: T[];
  /** Índice da página atual (base 0, mesmo padrão do `mat-paginator`). */
  page: number;
  size: number;
  totalElements: number;
  totalPages: number;
  first: boolean;
  last: boolean;
}

/** Parâmetros de consulta paginada enviados como query string. */
export interface PageQuery {
  page: number;
  size: number;
  /** `campo,direcao`, ex.: `eventDateTime,asc`. */
  sort?: string;
}
