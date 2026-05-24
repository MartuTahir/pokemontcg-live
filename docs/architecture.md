# Architecture

Stack, capas, módulos, patrones de diseño obligatorios, persistencia, y reglas de aislamiento del Game Engine.

---

## Stack

| Capa | Tecnología | Versión |
|---|---|---|
| Backend | Java | 21+ |
| Backend | Spring Boot | 3.x |
| Build backend | Maven | 3.9+ |
| Frontend | Angular | 21+ |
| Frontend | TypeScript | 5.x (strict mode) |
| Frontend | RxJS | 7+ |
| DB | PostgreSQL | 16+ |
| Migrations | Flyway | 10+ |
| Tiempo real | WebSockets sobre Spring | `spring-boot-starter-websocket` |
| API externa | pokemontcg.io v2 | con caché local en DB |
| Tests backend | JUnit 5 + Mockito + JaCoCo | últimas |
| Tests frontend | Karma + Jasmine | default Angular |
| E2E | Cypress o Playwright | (a definir por QA) |
| Docs API | Swagger UI / OpenAPI 3 | `springdoc-openapi` |

---

## Estructura del repo (monorepo)

```
pokemon-tcg-tpi/
├── backend/
│   ├── pom.xml
│   ├── src/
│   │   ├── main/
│   │   │   ├── java/com/utn/pokemontcg/
│   │   │   │   ├── engine/          ← Game Engine (AISLADO)
│   │   │   │   ├── match/           ← gestión de partida
│   │   │   │   ├── deck/            ← deck builder + persistencia mazos
│   │   │   │   ├── card/            ← caché de cartas + integración pokemontcg.io
│   │   │   │   ├── user/            ← usuarios
│   │   │   │   ├── web/             ← controllers REST + WS endpoints
│   │   │   │   ├── infra/           ← config Spring, Flyway, scheduling
│   │   │   │   └── PokemonTcgApplication.java
│   │   │   └── resources/
│   │   │       ├── application.yml
│   │   │       └── db/migration/    ← Flyway scripts
│   │   └── test/
│   │       └── java/com/utn/pokemontcg/
│   │           ├── engine/          ← tests unitarios del motor (cobertura ≥ 90%)
│   │           ├── integration/     ← tests de integración (partida completa, mulligan, etc.)
│   │           └── web/             ← tests de controllers
│   └── target/site/jacoco/          ← report de cobertura
│
├── frontend/
│   ├── package.json
│   ├── angular.json
│   ├── tsconfig.json                ← strict: true
│   └── src/app/
│       ├── core/                    ← interceptors, guards, websocket service
│       ├── features/
│       │   ├── lobby/
│       │   ├── deck-builder/
│       │   └── game-board/
│       ├── shared/                  ← componentes y pipes reutilizables
│       └── models/                  ← TypeScript interfaces (espejo de los DTOs del backend)
│
├── docs/                            ← este directorio
├── AGENTS.md
├── CLAUDE.md
├── CONTRIBUTING.md
└── README.md
```

---

## Capas del backend (orden de dependencia)

```
┌─────────────────────────────────────────────────────────┐
│ web/  (Controllers REST + WebSocket endpoints)          │
└──────────────────┬──────────────────────────────────────┘
                   │  llama a
                   ▼
┌─────────────────────────────────────────────────────────┐
│ match/  (Services — Facade del Game Engine)             │
└──────────────────┬──────────────────────────────────────┘
                   │  usa
                   ▼
┌─────────────────────────────────────────────────────────┐
│ engine/  (Game Engine AISLADO — Sin Spring REST/WS)     │
│   · RuleValidator                                       │
│   · DamageCalculator                                    │
│   · StatusEffectManager                                 │
│   · VictoryConditionChecker                             │
│   · TurnManager                                         │
│   · AttackPipeline (Chain of Responsibility)            │
│   · EffectStrategy (Strategy)                           │
└──────────────────┬──────────────────────────────────────┘
                   │  lee datos vía
                   ▼
┌─────────────────────────────────────────────────────────┐
│ Repositories (Spring Data JPA)                          │
└─────────────────────────────────────────────────────────┘
                   │
                   ▼
              PostgreSQL
```

**Regla de oro**: `engine/` **no debe importar nada de `web/` ni de Spring REST/WebSocket**. Solo puede depender de modelos del dominio y opcionalmente de interfaces de repositorio (inversión de dependencias).

**Cómo verificarlo**: configurar **ArchUnit** (`com.tngtech.archunit`) con tests que fallen si `engine.*` importa `org.springframework.web.*`.

---

## Game Engine — componentes core

Cada componente es una **clase con interface**, mockeable, testeable independientemente. Cobertura mínima:

| Componente | Responsabilidad | Cobertura mínima |
|---|---|---|
| `RuleValidator` | Valida toda acción contra las reglas. Antes de ejecutar cualquier acción del jugador, esto la aprueba o rechaza. | **≥ 90%** |
| `DamageCalculator` | Implementa la secuencia exacta de cálculo de daño de RF-01c. | **≥ 90%** |
| `StatusEffectManager` | Aplica condiciones, procesa el orden entre turnos, maneja compatibilidades. | **≥ 90%** |
| `VictoryConditionChecker` | Chequea las 3 condiciones de victoria + muerte súbita después de cada acción relevante. | ≥ 80% |
| `TurnManager` | Orquesta las fases del turno (DRAW → MAIN → ATTACK → BETWEEN_TURNS) y transiciones de estado. | ≥ 80% |
| `AttackPipeline` | Encadena los 7 `AttackHandler` de RF-01c en orden. | ≥ 80% |

**Acoplamiento**: cero entre implementaciones. Solo conocen las interfaces de sus colaboradores. Ejemplo:

```java
public class TurnManager {
    private final RuleValidator validator;
    private final StatusEffectManager statusEffects;
    private final VictoryConditionChecker victoryChecker;
    // ...
}
```

---

## Patrones de diseño obligatorios (RNF-04)

| Patrón | Dónde se aplica |
|---|---|
| **State** | `MatchState` (WAITING, SETUP, ACTIVE, FINISHED) y `TurnPhase` (DRAW, MAIN, ATTACK, BETWEEN_TURNS). Transiciones controladas por `TurnManager`. |
| **Strategy** | `EffectStrategy` — una implementación por tipo de carta de Entrenador y por ataque. Permite agregar cartas/ataques nuevos sin tocar el motor. |
| **Chain of Responsibility** | `AttackPipeline` — los 7 pasos de RF-01c son `AttackHandler` encadenados. Cada uno modifica un `AttackContext` mutable. |
| **Observer** | `MatchEventPublisher` notifica a los `MatchEventListener`. Uno de los listeners es el `WebSocketBroadcaster` que empuja eventos a ambos clientes. |
| **Repository** | Spring Data JPA — `CardRepository`, `DeckRepository`, `MatchRepository`, `UserRepository`. |
| **Facade** | `MatchService` (en `match/`) expone una API simple (`startMatch`, `playAction`, `endTurn`, `surrender`) que internamente coordina el Game Engine. |

**Bonus / opcional**:

- **Command** para encapsular cada acción del jugador (`PlayCardCommand`, `AttackCommand`, etc.) y permitir undo en testing.
- **Memento** para snapshots del estado entre acciones (útil para reconexión).

---

## Persistencia

### Modelo de datos (alto nivel)

```
User (id, username, password_hash, created_at)
  │
  ├──< Deck (id, user_id, name, created_at, updated_at)
  │     │
  │     └──< DeckCard (deck_id, card_id, quantity)
  │
  └──< MatchPlayer (match_id, user_id, deck_id, player_number)

Match (id, state, current_player, current_phase, started_at, finished_at, winner_user_id)
  │
  ├──< MatchPlayer (...)
  ├──< MatchSnapshot (id, match_id, state_json, created_at)  ← persistencia automática post-acción
  └──< MatchLog (id, match_id, turn, player, action_type, action_data_json, result, created_at)

Card (id, name, type, hp, attacks_json, weakness, resistance, retreat_cost, image_url, set_code)
  ↑ caché local poblado por el Deck Builder vía pokemontcg.io
```

### Reglas de persistencia

- **Caché de cartas**: poblado por el Deck Builder al buscar/agregar cartas. El motor NUNCA llama a pokemontcg.io durante una partida.
- **Snapshot post-acción**: después de cada acción válida, persistir el estado completo (`MatchSnapshot`). Permite reconstrucción ante desconexión.
- **Log inmutable**: append-only. Una entrada por evento (turno, jugador, tipo, resultado).
- **Constraints en DB**: foreign keys, NOT NULL donde aplique, índices en `match_id`, `user_id`, `card_id`.

### Migraciones

Flyway en `backend/src/main/resources/db/migration/`. Naming: `V<version>__<description>.sql`.

- `V1__create_users.sql`
- `V2__create_cards.sql`
- `V3__create_decks.sql`
- `V4__create_matches.sql`
- `V5__create_match_logs.sql`
- `V999__seed_xy1_cards.sql` (seed con las 146 cartas del set XY)

---

## Integración con pokemontcg.io

- Endpoint base: `https://api.pokemontcg.io/v2/`
- Set obligatorio: `xy1` → query: `?q=set.id:xy1`
- **Caché local obligatorio** en DB (tabla `Card`).
- **El motor del juego NO debe realizar llamadas directas a la API externa durante una partida.**
- El Deck Builder es **el único componente** que consume la API. Al buscar cartas, primero chequea el caché; si no las tiene o el caché tiene más de X días, refresca desde la API.
- Manejo de errores robusto: si la API está caída, el sistema sigue funcionando con el caché local.

---

## Comunicación en tiempo real (WebSockets)

- Endpoint principal: `/ws/match/{matchId}`
- Sub-protocolo recomendado: **STOMP sobre WebSocket** (soporte nativo de Spring) con SockJS fallback.
- Cada cliente se suscribe a:
  - `/topic/match/{matchId}/state` → snapshot del estado actual (broadcast a ambos jugadores).
  - `/topic/match/{matchId}/events` → eventos discretos (knockout, toma de premio, etc.).
  - `/user/queue/match/{matchId}/private` → mensajes privados (su propia mano, errores).
- El cliente envía acciones por:
  - `/app/match/{matchId}/action` → cualquier acción del jugador (validada en backend).

**Reconexión**: al reconectarse, el cliente vuelve a suscribirse y recibe inmediatamente el último snapshot (`/topic/match/{matchId}/state`).

→ Detalle del esquema de eventos en [api-contract.md](./api-contract.md).

---

## Frontend — arquitectura Angular

### Estructura por feature

Una carpeta por feature de alto nivel. Cada feature tiene sus propios `components/`, `services/`, `models/` si los necesita.

### Estado

- **Estado del juego**: nunca se duplica en el frontend. Se recibe del backend vía WebSocket y se renderiza directo. Un `MatchStateService` (singleton via `providedIn: 'root'`) lo expone como `Observable<MatchState>`.
- **Estado de UI** (drag in progress, selección, modales): local a cada componente con `signal()` o `BehaviorSubject` según convenga.
- **NO usar NgRx** para este proyecto — overkill. Servicios con RxJS bastan.

### Reglas

- TypeScript estricto (`strict: true`). Sin `any` sin comentario justificativo.
- Componentes standalone (Angular 21+ default).
- Una request HTTP por acción del jugador. No batching del lado del cliente.
- El frontend **NUNCA toma decisiones de juego**. Solo manda el intento y espera la respuesta del backend.
- Indicadores de loading/disabled mientras se espera la confirmación del backend.

---

## Memoria persistente del proyecto

- **Engram MCP** (si está configurado): decisiones puntuales por dev, locales. NO source of truth.
- **`docs/`**: source of truth team-wide. Decisiones críticas se commitean acá.
- **Engram → docs** flow: si una decisión que tomó un dev impacta al equipo, se la sube a `docs/` y se borra de Engram (o se actualiza el contenido para apuntar al doc).

---

## Anti-patrones a evitar

1. **Tomar decisiones de juego en el frontend** — viola RF-03 y RF-06.
2. **Llamar a pokemontcg.io desde el Game Engine** — viola RF-03. Solo el Deck Builder consume la API.
3. **Acoplar el `engine/` con Spring REST/WebSocket** — viola RNF-04 (inversión de dependencias). Mantener el motor 100% testeable sin levantar Spring Context.
4. **Compartir estado mutable entre threads** sin sincronización — riesgo en partidas concurrentes.
5. **Enviar la mano del oponente al cliente** — viola RNF-05 (seguridad). Solo el count.
6. **Usar `any` en TypeScript** — viola RNF-02 (calidad).
7. **Saltarse el caché y consumir pokemontcg.io durante una partida** — viola RNF-01 (performance) y RF-03.
