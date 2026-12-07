import { HttpErrorResponse, HttpInterceptorFn } from '@angular/common/http';
import { inject } from '@angular/core';
import { Router } from '@angular/router';
import { catchError, throwError } from 'rxjs';

import { AuthService } from '../auth/auth.service';
import { API_PREFIX, AUTH_API_URL } from '../config/api.config';
import { ApiError } from '../models';

/**
 * Anexa o token JWT (`Authorization: Bearer <token>`) às chamadas da API e trata respostas 401.
 *
 * Regras:
 * - o header só é enviado para URLs da própria API (`/api/...`), nunca para domínios externos;
 * - o endpoint de login não recebe token nem dispara logout em caso de 401 (credencial inválida
 *   é tratada na própria tela de login);
 * - qualquer outro 401 significa token ausente/expirado/inválido: a sessão é encerrada e o usuário
 *   é levado ao login, mantendo a URL atual em `returnUrl`.
 *
 * Ordem na cadeia (ver `app.config.ts`): este interceptor fica **antes** do `errorInterceptor`;
 * por isso, na volta, o erro já chega normalizado como {@link ApiError}.
 */
export const authInterceptor: HttpInterceptorFn = (req, next) => {
  const auth = inject(AuthService);
  const router = inject(Router);
  const authApiUrl = inject(AUTH_API_URL);

  const isApiRequest = req.url.startsWith(API_PREFIX);
  const isAuthRequest = req.url.startsWith(authApiUrl);
  const token = isApiRequest && !isAuthRequest ? auth.getToken() : null;

  const request = token ? req.clone({ setHeaders: { Authorization: `Bearer ${token}` } }) : req;

  return next(request).pipe(
    catchError((error: unknown) => {
      if (isApiRequest && !isAuthRequest && statusOf(error) === 401) {
        auth.expireSession(router.url);
      }
      return throwError(() => error);
    }),
  );
};

function statusOf(error: unknown): number | undefined {
  if (error instanceof HttpErrorResponse) {
    return error.status;
  }
  return (error as ApiError | undefined)?.status;
}
