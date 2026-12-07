import { registerLocaleData } from '@angular/common';
import { provideHttpClient, withFetch, withInterceptors } from '@angular/common/http';
import localePt from '@angular/common/locales/pt';
import {
  ApplicationConfig,
  LOCALE_ID,
  provideBrowserGlobalErrorListeners,
} from '@angular/core';
import { MatPaginatorIntl } from '@angular/material/paginator';
import { provideRouter, withComponentInputBinding } from '@angular/router';

import { routes } from './app.routes';
import { PtBrPaginatorIntl } from './core/i18n/paginator-intl';
import { authInterceptor } from './core/interceptors/auth.interceptor';
import { errorInterceptor } from './core/interceptors/error.interceptor';
import { loadingInterceptor } from './core/interceptors/loading.interceptor';

registerLocaleData(localePt);

/**
 * Configuração raiz da aplicação (standalone, sem NgModules).
 *
 * Ordem dos interceptors HTTP (o primeiro é o mais externo):
 * 1. `loadingInterceptor` — liga/desliga a barra de progresso global;
 * 2. `authInterceptor`    — injeta o token JWT e trata 401 (sessão expirada);
 * 3. `errorInterceptor`   — normaliza erros para `ApiError` e notifica falhas de infraestrutura.
 *
 * `withComponentInputBinding()` permite receber parâmetros de rota e query params como `input()`
 * nos componentes (ex.: `id` em `/events/:id` e `returnUrl` em `/login`).
 */
export const appConfig: ApplicationConfig = {
  providers: [
    provideBrowserGlobalErrorListeners(),
    provideRouter(routes, withComponentInputBinding()),
    provideHttpClient(
      withFetch(),
      withInterceptors([loadingInterceptor, authInterceptor, errorInterceptor]),
    ),
    { provide: LOCALE_ID, useValue: 'pt-BR' },
    { provide: MatPaginatorIntl, useClass: PtBrPaginatorIntl },
  ],
};
