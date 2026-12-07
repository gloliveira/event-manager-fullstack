import { HttpErrorResponse, HttpInterceptorFn } from '@angular/common/http';
import { catchError, throwError } from 'rxjs';

import { ApiError } from '../models';

const DEFAULT_MESSAGES: Record<number, string> = {
  0: 'Não foi possível conectar ao servidor. Verifique se a API está em execução.',
  400: 'Requisição inválida. Verifique os dados informados.',
  404: 'Recurso não encontrado.',
  500: 'Erro interno no servidor. Tente novamente mais tarde.',
};

export function toApiError(error: HttpErrorResponse): ApiError {
  const body = error.error;
  if (body && typeof body === 'object' && 'message' in body) {
    return body as ApiError;
  }
  return {
    timestamp: new Date().toISOString(),
    status: error.status,
    error: error.statusText || 'Erro',
    message: DEFAULT_MESSAGES[error.status] ?? 'Ocorreu um erro inesperado.',
    path: error.url ?? undefined,
  };
}

/** Normaliza qualquer falha HTTP para o contrato {@link ApiError} exposto pelo backend. */
export const errorInterceptor: HttpInterceptorFn = (req, next) =>
  next(req).pipe(
    catchError((error: unknown) => {
      if (!(error instanceof HttpErrorResponse)) {
        return throwError(() => error);
      }
      const apiError = toApiError(error);
      console.error(`[HTTP ${apiError.status}] ${req.method} ${req.url}: ${apiError.message}`);
      return throwError(() => apiError);
    }),
  );
