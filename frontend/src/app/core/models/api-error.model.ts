/** Erro de validação de um campo (`ErrorResponse.FieldError` no backend). */
export interface FieldError {
  field: string;
  message: string;
}

/**
 * Contrato de erro único da API. O `errorInterceptor` garante que **todo** erro HTTP chegue
 * aos componentes neste formato, inclusive falhas de rede (status 0).
 */
export interface ApiError {
  timestamp: string;
  status: number;
  error: string;
  message: string;
  path?: string;
  fieldErrors?: FieldError[];
}
