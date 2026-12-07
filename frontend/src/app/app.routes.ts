import { Routes } from '@angular/router';

import { authGuard, guestGuard } from './core/auth/auth.guard';

/**
 * Rotas de primeiro nível. As features são carregadas sob demanda (lazy loading):
 * - `/login`: pública, mas bloqueada para quem já está autenticado (`guestGuard`);
 * - `/events/**`: exige sessão válida (`authGuard`), inclusive ao navegar entre rotas filhas.
 */
export const routes: Routes = [
  { path: '', pathMatch: 'full', redirectTo: 'events' },
  {
    path: 'login',
    title: 'Entrar | Event Manager',
    canActivate: [guestGuard],
    loadComponent: () =>
      import('./features/auth/pages/login/login.component').then((m) => m.LoginComponent),
  },
  {
    path: 'events',
    canActivate: [authGuard],
    canActivateChild: [authGuard],
    loadChildren: () => import('./features/events/events.routes').then((m) => m.EVENTS_ROUTES),
  },
  { path: '**', redirectTo: 'events' },
];
