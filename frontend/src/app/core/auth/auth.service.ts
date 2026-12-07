import { HttpClient } from '@angular/common/http';
import { Injectable, computed, inject, signal } from '@angular/core';
import { Router } from '@angular/router';
import { Observable, map, tap } from 'rxjs';

import { AUTH_API_URL } from '../config/api.config';
import { AuthSession, LoginRequest, TokenResponse } from '../models';
import { NotificationService } from '../services/notification.service';

const STORAGE_KEY = 'event-manager.auth-session';

/** Considera o token expirado um pouco antes do `exp` real, evitando requisições que falhariam em trânsito. */
const EXPIRATION_SKEW_MS = 10_000;

/** Limite do `setTimeout` (~24,8 dias); acima disso o timer dispararia imediatamente. */
const MAX_TIMEOUT_MS = 2_147_483_647;

/**
 * Fonte única da verdade sobre a autenticação no frontend.
 *
 * Responsabilidades:
 * - realizar o login e guardar a sessão (token, usuário, papéis e expiração);
 * - expor o estado como *signals* (`isAuthenticated`, `username`) para a UI reagir sem subscriptions;
 * - persistir a sessão no `localStorage` para sobreviver a um F5;
 * - encerrar a sessão automaticamente quando o token expira (timer) ou quando a API responde 401.
 *
 * Sobre o armazenamento: `localStorage` é simples e suficiente para a demonstração, mas é acessível
 * via JavaScript (risco em caso de XSS). Em produção, a alternativa mais segura é um cookie
 * `HttpOnly` + `SameSite` emitido pelo backend.
 */
@Injectable({ providedIn: 'root' })
export class AuthService {
  private readonly http = inject(HttpClient);
  private readonly router = inject(Router);
  private readonly notification = inject(NotificationService);
  private readonly apiUrl = inject(AUTH_API_URL);

  private readonly session = signal<AuthSession | null>(this.restoreSession());
  private expirationTimer: ReturnType<typeof setTimeout> | undefined;

  /** `true` enquanto houver uma sessão ativa. */
  readonly isAuthenticated = computed(() => this.session() !== null);
  /** Nome do usuário logado (ou `null`). */
  readonly username = computed(() => this.session()?.username ?? null);
  /** Papéis do usuário logado (ex.: `['ADMIN']`). */
  readonly roles = computed(() => this.session()?.roles ?? []);

  constructor() {
    const restored = this.session();
    if (restored) {
      this.scheduleExpiration(restored);
    }
  }

  /**
   * Autentica no backend e inicia a sessão.
   * Erros (ex.: 401 credenciais inválidas) são propagados como `ApiError` pelo `errorInterceptor`.
   */
  login(credentials: LoginRequest): Observable<AuthSession> {
    return this.http.post<TokenResponse>(`${this.apiUrl}/login`, credentials).pipe(
      map((response) => this.toSession(response)),
      tap((session) => this.startSession(session)),
    );
  }

  /** Logout iniciado pelo usuário. */
  logout(): void {
    this.clearSession();
    this.notification.info('Sessão encerrada.');
    void this.router.navigate(['/login']);
  }

  /**
   * Encerra a sessão por expiração/invalidação do token e leva o usuário ao login,
   * preservando a página atual em `returnUrl` para retomá-la após autenticar.
   * Idempotente: várias respostas 401 simultâneas geram apenas um aviso e uma navegação.
   */
  expireSession(returnUrl?: string): void {
    const hadSession = this.session() !== null;
    this.clearSession();
    if (!hadSession) {
      return;
    }
    this.notification.info('Sua sessão expirou. Faça login novamente.');
    const queryParams = returnUrl && !returnUrl.startsWith('/login') ? { returnUrl } : {};
    void this.router.navigate(['/login'], { queryParams });
  }

  /** Token válido para o header `Authorization`, ou `null` se não houver sessão ou se ela expirou. */
  getToken(): string | null {
    const current = this.session();
    if (!current || this.isExpired(current)) {
      return null;
    }
    return current.token;
  }

  /** Usado pelos guards: considera também a expiração (não apenas a existência da sessão). */
  hasValidSession(): boolean {
    return this.getToken() !== null;
  }

  private startSession(session: AuthSession): void {
    localStorage.setItem(STORAGE_KEY, JSON.stringify(session));
    this.session.set(session);
    this.scheduleExpiration(session);
  }

  private clearSession(): void {
    clearTimeout(this.expirationTimer);
    localStorage.removeItem(STORAGE_KEY);
    this.session.set(null);
  }

  private scheduleExpiration(session: AuthSession): void {
    clearTimeout(this.expirationTimer);
    const delay = Math.min(session.expiresAt - EXPIRATION_SKEW_MS - Date.now(), MAX_TIMEOUT_MS);
    this.expirationTimer = setTimeout(() => this.expireSession(this.router.url), Math.max(delay, 0));
  }

  private isExpired(session: AuthSession): boolean {
    return Date.now() >= session.expiresAt - EXPIRATION_SKEW_MS;
  }

  /**
   * A expiração é calculada com `expiresIn` no relógio do próprio navegador, o que torna o
   * cálculo imune a diferenças de horário entre cliente e servidor.
   */
  private toSession(response: TokenResponse): AuthSession {
    return {
      token: response.accessToken,
      username: response.username,
      roles: response.roles ?? [],
      expiresAt: Date.now() + response.expiresIn * 1000,
    };
  }

  /** Restaura a sessão persistida, descartando dados corrompidos ou tokens já expirados. */
  private restoreSession(): AuthSession | null {
    try {
      const raw = localStorage.getItem(STORAGE_KEY);
      if (!raw) {
        return null;
      }
      const stored = JSON.parse(raw) as AuthSession;
      if (!stored?.token || typeof stored.expiresAt !== 'number' || this.isExpired(stored)) {
        localStorage.removeItem(STORAGE_KEY);
        return null;
      }
      return stored;
    } catch {
      localStorage.removeItem(STORAGE_KEY);
      return null;
    }
  }
}
