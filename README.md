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
| Testing | JUnit 5 · Mockito · JaCoCo · Karma · Jasmine · Cypress |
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

## Cómo correrlo

### Prerequisitos

- Java 21+
- Node.js 20+ y npm
- PostgreSQL 16+
- Maven 3.9+ (o usar el wrapper `./mvnw` incluido)

### Backend

```bash
cd backend
cp .env.example .env  # editar credenciales DB y API key (si aplica)
./mvnw clean install
./mvnw spring-boot:run
```

API en `http://localhost:8080`. Swagger UI en `http://localhost:8080/swagger-ui.html`.

### Frontend

```bash
cd frontend
npm install
npm start
```

App en `http://localhost:4200`.

### Base de datos

Migraciones versionadas con Flyway en `backend/src/main/resources/db/migration/`. Seed data en `V999__seed_xy1_cards.sql`.

```bash
./mvnw flyway:migrate
```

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
