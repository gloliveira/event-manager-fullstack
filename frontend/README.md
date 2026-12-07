# Frontend — Event Manager UI

SPA em **Angular 21** (standalone components, signals, zoneless) com **Angular Material**.

## Arquitetura

```
src/app/
├── core/       # Singleton: modelos, EventService (HttpClient), LoadingService, interceptors
├── shared/     # Componentes reutilizáveis: Navbar, ConfirmDialog, LoadingSpinner, EmptyState
└── features/
    └── events/ # Feature lazy-loaded: listagem paginada, detalhes e formulário reativo
```

## Scripts

| Comando         | Descrição                                                    |
| --------------- | ------------------------------------------------------------ |
| `npm start`     | Servidor de desenvolvimento em `http://localhost:4200`       |
| `npm run build` | Build de produção em `dist/event-manager-ui/browser`         |

Requer Node.js 20.19+ ou 22.12+.
