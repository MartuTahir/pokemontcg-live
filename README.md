# Pokémon TCG — TPI Programación III

Implementación digital del **Pokémon Trading Card Game** (set base `xy1`, XY Unlimited) como Trabajo Práctico Integrador de la materia **Programación III** de la **Tecnicatura Universitaria en Programación (UTN-FRC)**.

Dos jugadores se enfrentan en tiempo real con mazos de 60 cartas validados según las reglas oficiales del XY1 Rulebook. El backend es la única fuente de verdad; el frontend presenta el tablero interactivo con drag & drop.

## Stack

| Capa | Tecnología |
|---|---|
| Backend | Java 21 · Spring Boot 3.x · Maven |
| Frontend | Angular 21+ · TypeScript estricto · RxJS |
| Base de datos | PostgreSQL |
| Comunicación en tiempo real | WebSockets (Spring) |
| API externa | [pokemontcg.io v2](https://docs.pokemontcg.io) con caché local |
| Testing | JUnit 5 · Mockito · JaCoCo · Karma · Jasmine · Playwright |
| Docs API | Swagger / OpenAPI |

## Arquitectura (resumen)

```
┌─────────────────────────────────────────────────────────┐
│  Frontend (Angular)                                      │
│  - Lobby · Deck Builder · Tablero interactivo            │
│  - WebSocket client + REST client                        │
└────────────┬─────────────────────────────────┬──────────┘
             │ REST                            │ WebSocket
             ▼                                 ▼
┌─────────────────────────────────────────────────────────┐
│  Backend (Spring Boot)                                   │
│  Controllers (REST + WS)                                 │
│        ▼                                                 │
│  Services (Facade)                                       │
│        ▼                                                 │
│  ┌────────────────────────────────────┐  ┌────────────┐ │
│  │ Game Engine (aislado)              │  │ Repository │ │
│  │  · RuleValidator                   │  │  (JPA)     │ │
│  │  · DamageCalculator                │  └────────────┘ │
│  │  · StatusEffectManager             │        │        │
│  │  · VictoryConditionChecker         │        ▼        │
│  │  · TurnManager                     │  PostgreSQL     │
│  └────────────────────────────────────┘                 │
└─────────────────────────────────────────────────────────┘
             │
             ▼
      pokemontcg.io API (cacheada localmente)
```

→ Detalle completo en [docs/architecture.md](./docs/architecture.md).

## Cómo correrlo (desde `develop`)

`develop` es la rama de integración del proyecto (GitFlow): es el estado estable más reciente sobre el que se trabaja. Las features salen de `develop` y vuelven ahí por PR. `main` queda para releases.

### Prerequisitos

- **Java 21+**
- **Node.js 20+** y **npm**
- **Docker** + Docker Compose (para PostgreSQL; alternativamente, un PostgreSQL 16+ propio)
- Maven 3.9+ — opcional, el repo trae el wrapper `./mvnw`

### 0. Clonar y pararse en `develop`

```bash
git clone https://github.com/2026-P3-BE/tpi-pokemon-2w2-04.git
cd tpi-pokemon-2w2-04
git checkout develop
git pull
```

### 1. Base de datos (PostgreSQL)

Levantá Postgres con el `docker-compose.yml` de la raíz (DB `pokemon_tcg`, usuario/clave `pokemon`, puerto `5432`):

```bash
docker compose up -d postgres
```

> El backend (perfil `dev`, activo por defecto) ya apunta a esos valores vía variables de entorno con default, así que **no hace falta configurar nada** para correr local. Para sobreescribir: `DB_HOST`, `DB_PORT`, `DB_NAME`, `DB_USER`, `DB_PASSWORD`.

### 2. Backend (`BE/`)

```bash
cd BE
./mvnw flyway:migrate     # aplica migraciones + seed del set xy1
./mvnw spring-boot:run
```

- API en `http://localhost:8080`
- Swagger UI en `http://localhost:8080/swagger-ui.html`
- Migraciones Flyway en `BE/src/main/resources/db/migration/`

### 3. Frontend (`FE/`)

```bash
cd FE
npm install
npm start
```

App en `http://localhost:4200`.

> **Importante:** `npm install` en `FE/` activa los **hooks de pre-commit con Husky** (script `prepare`). A partir de ahí, cada `git commit` corre `ng lint --fix` sobre los `.ts/.html` staged dentro de `FE/`; si lint falla, el commit se rechaza.

### Scripts útiles del frontend

| Comando (en `FE/`) | Qué hace |
|---|---|
| `npm start` | Dev server con HMR (`ng serve`) |
| `npm run build` | Build de producción |
| `npm run lint` | ESLint/Angular lint |
| `npm test` | Tests unitarios (Karma/Jasmine) |
| `npm run e2e` | Tests end-to-end (Playwright) |
| `npm run gen:api` | Regenera el cliente TS desde el Swagger del backend |

## Documentación

| Documento | Contenido |
|---|---|
| [AGENTS.md](./AGENTS.md) | Constitución del proyecto (reglas para AI + humanos) |
| [docs/product.md](./docs/product.md) | Glosario del dominio, naming, scope |
| [docs/game-rules.md](./docs/game-rules.md) | Reglas del juego destiladas (single source of truth del motor) |
| [docs/architecture.md](./docs/architecture.md) | Capas, patrones, Game Engine |
| [docs/api-contract.md](./docs/api-contract.md) | Endpoints REST y eventos WebSocket |
| [docs/design-system.md](./docs/design-system.md) | Tokens UI Angular |
| [docs/workflow.md](./docs/workflow.md) | GitFlow, commits, code review, SDD |
| [docs/testing.md](./docs/testing.md) | Tipos de test, cobertura, herramientas |
| [docs/roadmap.md](./docs/roadmap.md) | Fases + división de tareas por rol |
| [CONTRIBUTING.md](./CONTRIBUTING.md) | Onboarding paso a paso |

## Equipo

Equipo de **7 personas** con workflow **GitFlow**. División de roles sugerida en [docs/roadmap.md](./docs/roadmap.md):

| Rol | Cantidad |
|---|---|
| Tech Lead (también revisa Game Engine) | 1 |
| Backend — Game Engine (`engine/`) | 2 |
| Backend — API REST + WebSockets + Persistencia | 1 |
| Frontend — Tablero + drag & drop | 1 |
| Frontend — Lobby + Deck Builder | 1 |
| QA / DevOps (CI, testing, cobertura, deploy) | 1 |
| **Total** | **7** |

## Licencia

CC BY-NC-ND 4.0 (uso académico, sin modificaciones ni fines comerciales).
