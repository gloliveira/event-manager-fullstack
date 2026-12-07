/** Payload de `POST /api/auth/login`. */
export interface LoginRequest {
  username: string;
  password: string;
}

/** Resposta do login emitida pelo backend (`TokenResponseDTO`). */
export interface TokenResponse {
  accessToken: string;
  tokenType: 'Bearer';
  /** Tempo de vida do token em segundos. */
  expiresIn: number;
  /** Instante de expiração (ISO-8601, UTC). */
  expiresAt: string;
  username: string;
  roles: string[];
}

/** Sessão autenticada mantida no cliente (memória + `localStorage`). */
export interface AuthSession {
  token: string;
  username: string;
  roles: string[];
  /** Expiração em epoch millis, calculada no relógio do cliente a partir de `expiresIn`. */
  expiresAt: number;
}
