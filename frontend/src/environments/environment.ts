/**
 * Configuração de desenvolvimento (`ng serve`). Substituída por `environment.prod.ts`
 * no build de produção via `fileReplacements` do `angular.json`.
 *
 * As URLs são relativas: em desenvolvimento o `proxy.conf.json` encaminha `/api` para
 * `http://localhost:8080`; em produção o Nginx faz o mesmo papel.
 */
export const environment = {
  production: false,
  apiUrl: '/api/events',
  authApiUrl: '/api/auth',
  /** Exibe/preenche as credenciais do usuário seed na tela de login (apenas para demonstração). */
  demoCredentials: { username: 'admin', password: 'admin123' } as { username: string; password: string } | null,
};
