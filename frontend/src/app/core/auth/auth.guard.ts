import { inject } from '@angular/core';
import { CanActivateFn, Router } from '@angular/router';

import { AuthService } from './auth.service';

/**
 * Protege rotas que exigem login (ex.: `/events/**`).
 *
 * Sem sessão válida, redireciona para `/login?returnUrl=<rota desejada>`; após autenticar,
 * a tela de login devolve o usuário exatamente para onde ele queria ir.
 *
 * O guard é uma barreira de **UX**: a segurança real é garantida pelo backend, que rejeita
 * com 401 qualquer chamada sem token válido.
 */
export const authGuard: CanActivateFn = (_route, state) => {
  const auth = inject(AuthService);
  const router = inject(Router);

  return auth.hasValidSession()
    ? true
    : router.createUrlTree(['/login'], { queryParams: { returnUrl: state.url } });
};

/** Impede que um usuário já autenticado volte para a tela de login (redireciona para `/events`). */
export const guestGuard: CanActivateFn = () => {
  const auth = inject(AuthService);
  const router = inject(Router);

  return auth.hasValidSession() ? router.createUrlTree(['/events']) : true;
};
