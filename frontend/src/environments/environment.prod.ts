/**
 * Configuração do build de produção (imagem Docker servida pelo Nginx).
 */
export const environment = {
  production: true,
  apiUrl: '/api/events',
  authApiUrl: '/api/auth',
  /**
   * Mantido para facilitar a avaliação do desafio. Em um ambiente real, defina como `null`
   * para não expor credenciais na interface.
   */
  demoCredentials: { username: 'admin', password: 'admin123' } as { username: string; password: string } | null,
};
