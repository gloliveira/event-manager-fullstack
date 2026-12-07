# Event Manager — Sistema de Gestão de Eventos

![Java](https://img.shields.io/badge/Java-21-orange?logo=openjdk)
![Spring Boot](https://img.shields.io/badge/Spring%20Boot-3.5-6DB33F?logo=springboot)
![Angular](https://img.shields.io/badge/Angular-21-DD0031?logo=angular)
![PostgreSQL](https://img.shields.io/badge/PostgreSQL-16-4169E1?logo=postgresql)
![Docker](https://img.shields.io/badge/Docker-Compose-2496ED?logo=docker)

Aplicação full-stack para cadastro e gestão de eventos, desenvolvida como entrega de um **Desafio Técnico (24h)**.
Monorepo com API REST em **Java 21 + Spring Boot 3**, SPA em **Angular 21 + Angular Material**, banco **PostgreSQL** versionado com **Flyway** e orquestração completa via **Docker Compose**.

---

## Sumário

- [Funcionalidades](#funcionalidades)
- [Stack](#stack)
- [Arquitetura](#arquitetura)
- [Como executar](#como-executar)
- [Autenticação](#autenticação)
- [API REST](#api-rest)
- [Testes](#testes)
- [Decisões técnicas](#decisões-técnicas)
- [Estratégia Git](#estratégia-git)
- [Próximos passos](#próximos-passos)

---

## Funcionalidades

- **Autenticação JWT** com Spring Security: login, rotas `/api/events` protegidas, tela `/login`, `authGuard` e interceptor de token no Angular.
- **CRUD completo de eventos** (título, descrição, data/hora e local).
- **Listagem paginada e ordenável** no servidor (`page`, `size`, `sort`), com estado refletido na URL.
- **Filtros de busca** por título, local e intervalo de datas (combinados), aplicados no servidor; a tela guarda os filtros na URL e busca automaticamente enquanto você digita.
- **Soft delete**: eventos excluídos são apenas marcados (`deleted = true`) e deixam de aparecer em todas as consultas.
- **Auditoria automática** de `createdAt` / `updatedAt` via callbacks JPA.
- **Validação em duas camadas**: Bean Validation no backend e Reactive Forms com as mesmas regras no frontend.
- **Erros padronizados** (`timestamp`, `status`, `error`, `message`, `path`, `fieldErrors`).
- **Feedback visual**: barra de progresso global, spinners, snackbars de sucesso/erro, estados vazios e de erro.
- **Documentação interativa** da API com Swagger UI.
- **Stack 100% conteinerizada**: `docker compose up` sobe banco, API e frontend.

## Stack

| Camada         | Tecnologias                                                                              |
| -------------- | ---------------------------------------------------------------------------------------- |
| Backend        | Java 21, Spring Boot 3.5 (Web, Data JPA, Validation, Actuator), Lombok, Springdoc OpenAPI |
| Segurança      | Spring Security 6, OAuth2 Resource Server (JWT HS256 via Nimbus), BCrypt                  |
| Banco de dados | PostgreSQL 16, Flyway (migrations versionadas)                                            |
| Frontend       | Angular 21 (standalone, signals, zoneless), Angular Material 3, RxJS, Reactive Forms     |
| Testes         | JUnit 5, Mockito, AssertJ, MockMvc, H2 (modo PostgreSQL)                                 |
| Infra          | Docker multi-stage, Nginx (SPA + proxy reverso), Docker Compose                          |

## Arquitetura

```mermaid
flowchart LR
    U[Browser] -->|:4200| N[Nginx<br/>Angular SPA]
    N -->|/api/* proxy reverso| B[Spring Boot API<br/>:8080]
    B -->|JPA / Flyway| D[(PostgreSQL<br/>:5432)]
```

O navegador conversa apenas com o Nginx (mesma origem): os arquivos estáticos da SPA são servidos diretamente e as chamadas `/api/*` são repassadas para o backend pela rede interna do Docker. Assim não há dependência de CORS em produção. O CORS continua configurado para o desenvolvimento local (`ng serve` na porta 4200).

### Estrutura do monorepo

```
.
├── backend/                         # API REST (Maven)
│   ├── src/main/java/com/gloliveira/eventmanager/
│   │   ├── config/                  # SecurityConfig, CORS e OpenAPI
│   │   ├── security/                # JWT (emissão/validação), respostas 401/403
│   │   ├── controller/              # AuthController (/api/auth) e EventController (/api/events)
│   │   ├── service/                 # Regras de negócio + soft delete
│   │   ├── repository/              # Spring Data JPA
│   │   ├── domain/entity/           # Entidade Event (auditoria + @SQLRestriction)
│   │   ├── dto/request|response/    # Java Records com Bean Validation
│   │   └── exception/               # GlobalExceptionHandler + ErrorResponse
│   ├── src/main/resources/db/migration/   # V1__create_events_table.sql
│   └── Dockerfile
├── frontend/                        # SPA Angular
│   ├── src/app/core/                # AuthService, guards, interceptors, EventService, modelos
│   ├── src/app/shared/              # Navbar, ConfirmDialog, LoadingSpinner, EmptyState
│   ├── src/app/features/auth/       # Tela de login
│   ├── src/app/features/events/     # Listagem, detalhes e formulário (lazy loading)
│   ├── nginx.conf
│   └── Dockerfile
├── docs/                            # Documentação
├── docker-compose.yml
└── .env.example
```

## Como executar

### Opção 1 — Docker (recomendado)

Pré-requisito: Docker com Docker Compose v2.

```bash
git clone https://github.com/gloliveira/event-manager-fullstack.git
cd event-manager-fullstack
cp .env.example .env          # opcional: o compose possui valores padrão
docker compose up -d --build
```

| Serviço      | URL                                          |
| ------------ | -------------------------------------------- |
| Frontend     | http://localhost:4200                        |
| API REST     | http://localhost:8080/api/events             |
| Swagger UI   | http://localhost:8080/swagger-ui.html        |
| OpenAPI JSON | http://localhost:8080/v3/api-docs            |
| Health check | http://localhost:8080/actuator/health        |

A ordem de subida é garantida por `healthcheck`: o backend só inicia após o PostgreSQL aceitar conexões, e o frontend só após a API responder `UP`.

```bash
docker compose logs -f backend   # acompanhar logs da API
docker compose down              # parar (mantém os dados)
docker compose down -v           # parar e apagar o volume do banco
```

### Opção 2 — Execução local

Pré-requisitos: Java 21, Maven 3.9+, Node.js 20.19+ ou 22.12+ e um PostgreSQL acessível.

```bash
# 1) Banco (pode usar apenas o serviço db do compose)
docker compose up -d db

# 2) Backend — http://localhost:8080
cd backend
mvn spring-boot:run

# 3) Frontend — http://localhost:4200 (proxy de /api para :8080 via proxy.conf.json)
cd frontend
npm install
npm start
```

### Variáveis de ambiente

| Variável               | Padrão                                  | Descrição                             |
| ---------------------- | --------------------------------------- | ------------------------------------- |
| `DB_HOST`              | `localhost` (local) / `db` (compose)    | Host do PostgreSQL                    |
| `DB_PORT`              | `5432`                                  | Porta do PostgreSQL                   |
| `DB_NAME`              | `eventdb`                               | Nome do banco                         |
| `DB_USER`              | `postgres`                              | Usuário do banco                      |
| `DB_PASSWORD`          | `postgres`                              | Senha do banco                        |
| `CORS_ALLOWED_ORIGINS` | `http://localhost:4200`                 | Origens liberadas (separadas por `,`) |
| `JWT_SECRET`           | valor de desenvolvimento                | Chave HS256 (mín. 32 caracteres)      |
| `JWT_EXPIRATION_MINUTES` | `60`                                  | Tempo de vida do token                |
| `APP_USER_USERNAME`    | `admin`                                 | Usuário seed de demonstração          |
| `APP_USER_PASSWORD`    | `admin123`                              | Senha do usuário seed                 |
| `DB_EXTERNAL_PORT`     | `5432`                                  | Porta do banco exposta no host        |
| `BACKEND_PORT`         | `8080`                                  | Porta da API exposta no host          |
| `FRONTEND_PORT`        | `4200`                                  | Porta do frontend exposta no host     |

> O arquivo `.env` está no `.gitignore` por conter credenciais; versionamos apenas o `.env.example`.

## Autenticação

Fluxo **stateless com JWT**: o login troca usuário/senha por um token assinado (HS256) que deve ser enviado em todas as chamadas a `/api/events`.

```mermaid
sequenceDiagram
    participant UI as Angular
    participant API as Spring Boot
    UI->>API: POST /api/auth/login {username, password}
    API-->>UI: 200 {accessToken, expiresIn, roles}
    UI->>API: GET /api/events (Authorization: Bearer <token>)
    API-->>UI: 200 página de eventos
    UI->>API: requisição com token expirado
    API-->>UI: 401 -> AuthService encerra a sessão e redireciona para /login?returnUrl=...
```

- **Usuário de demonstração:** `admin` / `admin123` (configurável via `APP_USER_USERNAME`/`APP_USER_PASSWORD`; senha mantida em memória apenas como hash BCrypt).
- **Rotas públicas:** `POST /api/auth/login`, Swagger (`/swagger-ui.html`, `/v3/api-docs`) e `/actuator/health`.
- **Rotas protegidas:** todas as de `/api/events` — sem token ou com token inválido/expirado retornam `401` no formato padrão de erro, com header `WWW-Authenticate: Bearer`.
- **Swagger:** execute o login em *Autenticação*, clique em **Authorize** e cole o `accessToken`.
- **Frontend:**
  - `AuthService` guarda a sessão (signals + `localStorage`) e agenda o logout automático na expiração;
  - `authGuard` protege `/events/**` e redireciona para `/login?returnUrl=...`; `guestGuard` impede voltar ao login já autenticado;
  - `authInterceptor` adiciona `Authorization: Bearer` apenas em chamadas `/api/*` e trata `401` encerrando a sessão.

```bash
# Obter token e listar eventos
TOKEN=$(curl -s -X POST http://localhost:8080/api/auth/login \
  -H "Content-Type: application/json" \
  -d '{"username":"admin","password":"admin123"}' | jq -r .accessToken)

curl -H "Authorization: Bearer $TOKEN" http://localhost:8080/api/events
```

## API REST

Base URL: `/api/events` (requer `Authorization: Bearer <token>`)

| Método   | Endpoint            | Descrição                                  | Sucesso          |
| -------- | ------------------- | ------------------------------------------ | ---------------- |
| `POST`   | `/api/auth/login`   | Autentica e retorna o token JWT (público)  | `200 OK`         |
| `GET`    | `/api/events`       | Lista paginada, com filtros opcionais      | `200 OK`         |
| `GET`    | `/api/events/{id}`  | Busca por ID                               | `200 OK`         |
| `POST`   | `/api/events`       | Cria evento (retorna header `Location`)    | `201 Created`    |
| `PUT`    | `/api/events/{id}`  | Atualiza evento                            | `200 OK`         |
| `DELETE` | `/api/events/{id}`  | Exclusão lógica (soft delete)              | `204 No Content` |

- Paginação padrão: `page=0`, `size=10`, `sort=eventDateTime,asc` (tamanho máximo: 100).
- Ordenação por qualquer atributo do evento (ex.: `title`, `eventDateTime`, `location`, `createdAt`); propriedades inexistentes retornam `400`.
- Eventos removidos retornam `404` em todas as operações.
- Sem token válido, qualquer endpoint de eventos retorna `401`.

### Filtros da listagem

Todos os parâmetros são **opcionais**, combinam-se com **AND** e valem junto com `page`, `size` e `sort`. Filtros vazios ou em branco são ignorados, e `totalElements` considera apenas os eventos filtrados.

| Parâmetro  | Tipo         | Comportamento                                                                                  |
| ---------- | ------------ | ---------------------------------------------------------------------------------------------- |
| `title`    | texto        | Contém o trecho, sem diferenciar maiúsculas de minúsculas (máx. 100 caracteres)                |
| `location` | texto        | Contém o trecho, sem diferenciar maiúsculas de minúsculas (máx. 200 caracteres)                |
| `dateFrom` | `yyyy-MM-dd` | A partir de 00:00 desse dia (inclusive)                                                        |
| `dateTo`   | `yyyy-MM-dd` | Até o fim desse dia (inclusive). Para um único dia, use a mesma data em `dateFrom` e `dateTo`  |

- `dateFrom` posterior a `dateTo`, data mal formatada ou texto acima do limite retornam `400`.
- `%` e `_` digitados na busca são tratados como texto literal (não como curingas do `LIKE`).
- A busca **não ignora acentos**: `"SÃO PAULO"` encontra `"São Paulo"`, mas `"sao paulo"` não.

### Regras de validação

| Campo           | Regras                                                  |
| --------------- | ------------------------------------------------------- |
| `title`         | obrigatório, não pode ser vazio, máximo 100 caracteres  |
| `description`   | opcional, máximo 1000 caracteres                        |
| `eventDateTime` | obrigatório, presente ou futuro (`yyyy-MM-ddTHH:mm:ss`) |
| `location`      | obrigatório, não pode ser vazio, máximo 200 caracteres  |

### Exemplos

```bash
# Criar ($TOKEN obtido no login — ver seção Autenticação)
curl -i -X POST http://localhost:8080/api/events \
  -H "Authorization: Bearer $TOKEN" \
  -H "Content-Type: application/json" \
  -d '{"title":"Tech Conference 2027","description":"Conferência anual","eventDateTime":"2027-03-15T19:00:00","location":"Brasília/DF"}'

# Listar (página 0, 5 itens, ordenado por título)
curl -H "Authorization: Bearer $TOKEN" "http://localhost:8080/api/events?page=0&size=5&sort=title,asc"

# Filtrar: título com "angular", local com "online", eventos de março de 2027
curl -H "Authorization: Bearer $TOKEN" \
  "http://localhost:8080/api/events?title=angular&location=online&dateFrom=2027-03-01&dateTo=2027-03-31"

# Apenas um dia
curl -H "Authorization: Bearer $TOKEN" "http://localhost:8080/api/events?dateFrom=2027-03-15&dateTo=2027-03-15"
```

Resposta paginada:

```json
{
  "content": [
    {
      "id": 1,
      "title": "Tech Conference 2027",
      "description": "Conferência anual",
      "eventDateTime": "2027-03-15T19:00:00",
      "location": "Brasília/DF",
      "createdAt": "2026-12-07T15:18:54.900551",
      "updatedAt": "2026-12-07T15:18:54.900551"
    }
  ],
  "page": 0,
  "size": 5,
  "totalElements": 1,
  "totalPages": 1,
  "first": true,
  "last": true
}
```

Erro de validação (`400 Bad Request`):

```json
{
  "timestamp": "2026-12-07T15:19:17.832708952Z",
  "status": 400,
  "error": "Bad Request",
  "message": "Erro de validação nos campos informados",
  "path": "/api/events",
  "fieldErrors": [
    { "field": "eventDateTime", "message": "A data e hora do evento devem estar no presente ou no futuro" },
    { "field": "title", "message": "O título é obrigatório" }
  ]
}
```

## Testes

```bash
cd backend
mvn test
```

**32 testes**, todos passando:

| Suíte                 | Tipo        | Cobertura                                                                                                   |
| --------------------- | ----------- | ----------------------------------------------------------------------------------------------------------- |
| `EventServiceTest`    | Unitário    | 10 cenários: criar, buscar por ID, 404 para inexistente e para removido, soft delete, update, ordenação padrão, intervalo de datas invertido e filtro nulo |
| `JwtTokenServiceTest` | Unitário    | Claims emitidos (sub, iss, roles, exp), rejeição de token com outra assinatura e de token expirado          |
| `AuthControllerIT`    | Integração  | Login válido, 401 genérico para credenciais inválidas, 400 de validação, rotas públicas e preflight CORS    |
| `EventControllerIT`   | Integração  | Ciclo `POST → GET → PUT → DELETE → GET (404)` autenticado com token real, 401 em **todos** os endpoints sem token e com token adulterado |
| `EventFilterIT`       | Integração  | Filtros por título, local e data (dia único, intervalo, só início/só fim), combinação com AND, curingas `%`/`_` literais, evento removido nunca listado, total filtrado e `400` para intervalo invertido ou data inválida |

O teste de integração executa as **mesmas migrations Flyway** no H2 (modo de compatibilidade PostgreSQL), validando o schema real com `ddl-auto: validate`.

## Decisões técnicas

- **JWT com o Resource Server nativo do Spring Security**: a validação do token (assinatura, `exp`, `iss`) é feita pelo framework, sem filtro customizado; o projeto só implementa a emissão (`JwtTokenService`). HS256 atende a um único serviço; com múltiplos serviços, o caminho é RS256 ou um Authorization Server.
- **Stateless e sem CSRF**: o token trafega em header (não em cookie), então o navegador não o envia automaticamente em requisições forjadas.
- **Mensagem genérica no login** (`Usuário ou senha inválidos.`) para não permitir enumeração de usuários.
- **Soft delete com `@SQLRestriction("deleted = false")`**: o filtro é aplicado pelo Hibernate em todas as consultas da entidade, eliminando o risco de algum endpoint esquecer o `WHERE deleted = false`. O service ainda valida o flag de forma defensiva e grava `deleted_at`/`deleted_by` (username do JWT), além de `created_by`/`updated_by` nas demais operações.
- **Índice composto `(deleted, event_date_time)`**: atende exatamente a consulta mais frequente, a listagem paginada de ativos ordenada por data.
- **Flyway + `ddl-auto: validate`**: o schema é versionado e auditável; o Hibernate apenas confere que o mapeamento bate com o banco.
- **DTOs com Java Records**: imutáveis, concisos e desacoplados da entidade JPA. A resposta paginada usa um `PageResponseDTO` próprio para um contrato JSON estável (sem expor a serialização interna do `PageImpl`).
- **`GlobalExceptionHandler`**: contrato de erro único para validação, recurso inexistente, JSON malformado, parâmetros inválidos e erros inesperados (sem vazar stack trace).
- **Frontend com Core / Shared / Features**: `core` contém singletons (serviços, interceptors, modelos), `shared` contém componentes de UI reutilizáveis e `features/events` é carregada sob demanda (lazy loading).
- **Signals + zoneless**: estado reativo explícito, sem Zone.js, com detecção de mudanças mais previsível e bundle menor.
- **Interceptors funcionais**: `loadingInterceptor` alimenta a barra de progresso global; `errorInterceptor` normaliza qualquer falha para o contrato `ApiError` e notifica erros de infraestrutura.
- **Estado da listagem na URL** (`?page=&size=&sort=&title=&location=&dateFrom=&dateTo=`): permite recarregar, compartilhar o link e voltar do detalhe sem perder a página nem os filtros.
- **Filtros com JPA Specifications**: cada filtro é um predicado independente (`EventSpecifications`) e só entra na consulta se foi informado; os valores vão sempre como parâmetros da query (sem concatenação de SQL), e o `@SQLRestriction` do soft delete continua valendo. A data final usa "menor que 00:00 do dia seguinte" em vez de `23:59:59`, para não perder eventos com frações de segundo.
- **Busca digitada com debounce** (400 ms) e `switchMap`: uma requisição por pausa na digitação, e respostas antigas nunca sobrescrevem as novas.
- **Imagens enxutas e seguras**: builds multi-stage, runtime JRE Alpine com usuário não-root e Nginx Alpine com gzip e cache de assets.

## Estratégia Git

Fluxo inspirado no **Git Flow** com **Conventional Commits** e commits atômicos:

```
main ─────────────────────────────────────────●── v1.0.0
                                              │
develop ──●──────●────────●────────●──────────●
          │     /        /        /          /
          │  feature/  feature/  feature/  release/
          │  backend   frontend  docker    v1.0.0
```

| Branch                     | Propósito                                      |
| -------------------------- | ---------------------------------------------- |
| `main`                     | Código de produção; recebe apenas releases     |
| `develop`                  | Integração contínua das features               |
| `feature/backend-api`      | API REST, migrations, testes (PR #1)           |
| `feature/frontend-angular` | SPA Angular modular (PR #2)                    |
| `feature/docker-setup`     | Dockerfiles, Nginx e Compose (PR #3)           |
| `feature/auth-security`    | Spring Security + JWT, login e guards no Angular |
| `feature/event-filters`    | Filtros por título, local e data na listagem   |
| `release/v1.0.0`           | Documentação final e preparação da release     |
| `release/v1.1.0`           | Versão com autenticação JWT e filtros          |
| `release/v1.1.1`           | Correção de manutenção (limpeza de arquivos)   |
| `release/v1.1.2`           | Auditoria por usuário no soft delete           |
| `feature/audit-user`       | `created_by`/`updated_by`/`deleted_by`/`deleted_at` |

Os merges usam `--no-ff` para preservar o histórico de cada feature como um Pull Request, e cada release é marcada com uma tag anotada (`v1.0.0`, `v1.1.0`, `v1.1.1`, `v1.1.2`).

## Histórico de versões

### v1.1.2

- Auditoria de usuário: `created_by`, `updated_by`, `deleted_by` e `deleted_at` (migration V2), preenchidos com o username do JWT.
- Tela de detalhes exibe quem criou e quem atualizou o evento.

### v1.1.1

- Manutenção: removidos os arquivos `package-info.java` (apenas comentários de pacote). Sem mudança de comportamento nem de API.

### v1.1.0

- **Autenticação JWT** (Spring Security): `POST /api/auth/login`, rotas `/api/events` protegidas, tela `/login`, `authGuard` e interceptor de token. ⚠️ **Mudança de comportamento:** clientes que chamavam `/api/events` sem token passam a receber `401`.
- **Filtros na listagem** por título, local e intervalo de datas (API e tela), com estado na URL.
- Documentação interna (Javadoc/TSDoc) e 32 testes automatizados.
- Ajustes: botão "Novo evento" duplicado removido da listagem; PDF de apresentação retirado do repositório.

### v1.0.0

- CRUD de eventos com paginação, soft delete, Flyway, Swagger e Docker Compose.

## Próximos passos

- Cadastro de usuários em banco, refresh token e autorização por papel (ex.: só `ADMIN` exclui); histórico completo de auditoria (Envers) além de `created_by`/`updated_by`/`deleted_by`.
- Sessão em cookie `HttpOnly` + `SameSite` no lugar do `localStorage` e rate limiting no login.
- Busca sem diferenciar acentos (extensão `unaccent` do PostgreSQL) e índice `pg_trgm` para buscas por trecho em tabelas grandes.
- Testes de frontend (Vitest/Testing Library) e E2E (Playwright).
- Testcontainers para testes de integração contra PostgreSQL real.
- Pipeline CI/CD (GitHub Actions) com build, testes, análise estática e publicação das imagens.
- Observabilidade: métricas Prometheus/Grafana e logs estruturados.
