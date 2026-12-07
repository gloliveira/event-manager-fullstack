import { Routes } from '@angular/router';

/**
 * Rotas da feature de eventos (carregadas sob demanda a partir de `/events`, já protegidas pelo
 * `authGuard` no nível superior). Cada página também é um chunk separado (`loadComponent`).
 *
 * A rota `new` vem antes de `:id` para não ser interpretada como um ID.
 */
export const EVENTS_ROUTES: Routes = [
  {
    path: '',
    title: 'Eventos | Event Manager',
    loadComponent: () =>
      import('./pages/event-list/event-list.component').then((m) => m.EventListComponent),
  },
  {
    path: 'new',
    title: 'Novo evento | Event Manager',
    loadComponent: () =>
      import('./pages/event-form/event-form.component').then((m) => m.EventFormComponent),
  },
  {
    path: ':id/edit',
    title: 'Editar evento | Event Manager',
    loadComponent: () =>
      import('./pages/event-form/event-form.component').then((m) => m.EventFormComponent),
  },
  {
    path: ':id',
    title: 'Detalhes do evento | Event Manager',
    loadComponent: () =>
      import('./pages/event-detail/event-detail.component').then((m) => m.EventDetailComponent),
  },
];
