import { HttpErrorResponse, HttpInterceptorFn } from '@angular/common/http';
import { inject } from '@angular/core';
import { catchError, throwError } from 'rxjs';

import { ApiError } from '../models';
import { NotificationService } from '../services/notification.service';

const DEFAULT_MESSAGES: Record<number, string> = {
  0: 'Não foi possível conectar ao servidor. Verifique se a API está em execução.',
  400: 'Requisição inválida. Verifique os dados informados.',
  404: 'Recurso não encontrado.',
  500: 'Erro interno no servidor. Tente novamente mais tarde.',
};

/**
 * Converte um `HttpErrorResponse` no contrato `ApiError`. Se o backend já respondeu no formato
 * padrão, o corpo é reaproveitado; caso contrário (rede, proxy, HTML de erro), gera uma mensagem
 * amigável a partir do status.
 */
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

/**
 * Normaliza qualquer falha HTTP para o contrato {@link ApiError} exposto pelo backend.
 * Falhas de infraestrutura (sem conexão / 5xx) são notificadas globalmente; erros de negócio
 * (400/404) ficam a cargo de cada tela, que exibe a mensagem no contexto adequado.
 */
export const errorInterceptor: HttpInterceptorFn = (req, next) => {
  const notification = inject(NotificationService);

  return next(req).pipe(
    catchError((error: unknown) => {
      if (!(error instanceof HttpErrorResponse)) {
        return throwError(() => error);
      }
      const apiError = toApiError(error);
      if (apiError.status === 0 || apiError.status >= 500) {
        notification.error(apiError.message);
      }
      console.error(`[HTTP ${apiError.status}] ${req.method} ${req.url}: ${apiError.message}`);
      return throwError(() => apiError);
    }),
  );
};
