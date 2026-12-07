# Frontend — Event Manager UI

SPA em **Angular 21** (standalone components, signals, zoneless) com **Angular Material**.

## Arquitetura

```
src/app/
├── core/                 # Singletons da aplicação
│   ├── auth/             # AuthService (sessão JWT), authGuard / guestGuard
│   ├── interceptors/     # loading -> auth (token + 401) -> error (normaliza ApiError)
│   ├── services/         # EventService (HttpClient), LoadingService, NotificationService
│   ├── models/           # Contratos da API (Event, PageResponse, ApiError, auth)
│   └── config/           # Tokens de injeção com as URLs da API
├── shared/               # Componentes reutilizáveis: Navbar, ConfirmDialog, LoadingSpinner, EmptyState
└── features/
    ├── auth/             # Tela /login
    └── events/           # Listagem paginada, detalhes e formulário reativo (lazy loading)
```

## Autenticação

- `/login` autentica em `POST /api/auth/login` e guarda a sessão (token, usuário, expiração).
- `authGuard` protege `/events/**`; sem sessão válida redireciona para `/login?returnUrl=...`.
- `authInterceptor` envia `Authorization: Bearer <token>` somente para `/api/*` e, ao receber 401,
  encerra a sessão e volta ao login preservando a página atual.
- Usuário de demonstração: `admin` / `admin123` (botão **Preencher** na tela de login).

## Scripts

| Comando         | Descrição                                                    |
| --------------- | ------------------------------------------------------------ |
| `npm start`     | Servidor de desenvolvimento em `http://localhost:4200`       |
| `npm run build` | Build de produção em `dist/event-manager-ui/browser`         |

Requer Node.js 20.19+ ou 22.12+. Em desenvolvimento, `/api` é encaminhado para `http://localhost:8080` via `proxy.conf.json`.
