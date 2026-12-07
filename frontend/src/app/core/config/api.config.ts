import { InjectionToken } from '@angular/core';

import { environment } from '../../../environments/environment';

/**
 * Base URL da API de eventos. Exposta como token de injeção (em vez de importar o `environment`
 * diretamente nos serviços) para permitir substituição simples em testes.
 */
export const EVENTS_API_URL = new InjectionToken<string>('EVENTS_API_URL', {
  providedIn: 'root',
  factory: () => environment.apiUrl,
});

/** Base URL da API de autenticação (`POST {AUTH_API_URL}/login`). */
export const AUTH_API_URL = new InjectionToken<string>('AUTH_API_URL', {
  providedIn: 'root',
  factory: () => environment.authApiUrl,
});

/** Prefixo das rotas da API que recebem o header `Authorization` (evita vazar o token para terceiros). */
export const API_PREFIX = '/api/';
