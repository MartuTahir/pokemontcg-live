# Roadmap

Plan de fases sugerido para el TPI con división de tareas por rol. **El equipo es de 7 personas** — esta división es un punto de partida; ajustar según habilidades y disponibilidad de cada uno.

> Las fases están pensadas para ejecutarse en **paralelo** donde tiene sentido (frontend trabaja sobre mocks mientras backend implementa, etc.).

---

## Roles sugeridos

| # | Rol | Cantidad | Responsabilidad principal |
|---|---|---|---|
| 1 | Tech Lead | 1 | Arquitectura, review obligatorio del Game Engine, decide divergencias del Rulebook, mantiene `docs/` |
| 2-3 | Backend — Game Engine | 2 | `engine/` aislado: RuleValidator, DamageCalculator, StatusEffectManager, VictoryConditionChecker, TurnManager |
| 4 | Backend — API + Persistencia + WS | 1 | Controllers REST, WebSockets (STOMP), Spring Data, integración pokemontcg.io con caché |
| 5 | Frontend — Tablero | 1 | Componente de partida, drag & drop con Angular CDK, sincronización WS, animaciones |
| 6 | Frontend — Lobby + Deck Builder | 1 | Lobby, deck builder con validación visual en vivo, autenticación (si aplica) |
| 7 | QA / DevOps | 1 | Tests de integración + E2E (Cypress/Playwright), cobertura JaCoCo, CI/CD, dependency scanning, doc final |
|   | **Total** | **7** |   |

> **Por qué este split**: el Game Engine concentra la lógica crítica (RF-01 a RF-07) y se evalúa con coverage estricta (≥90% en 3 componentes). Dos devs en paralelo permiten pair-programming y review cruzado. El rol de WS+API+Persistencia se concentra en una persona porque las 3 capas están muy acopladas en el flujo de "acción del jugador → broadcast del nuevo estado". QA dedicado es **crítico** dado que el TPI evalúa 10 puntos por testing (5 unitarios + 3 integración + 2 E2E).

### Reglas de colaboración con 7 devs

- **Pair programming obligatorio del Game Engine** al menos 2 veces por semana entre los devs 2-3 (los más críticos).
- **El Tech Lead no codea features grandes** — su tiempo va a code review, mantener docs, desbloquear al equipo y revisar el contrato del motor.
- **2 approves por PR** se cumplen fácil: hay 6 reviewers potenciales por cada autor.
- **QA/DevOps no espera al final** — desde Fase 0 configura CI y arma tests de integración en paralelo con el avance del backend.

---

## Fase 0 — Setup (1 semana)

**Objetivo**: el proyecto compila, tests verdes, CI verde, todos los devs pueden correrlo local.

**Tareas**:

- [ ] **Tech Lead** — crear el repo en el classroom de GitHub. Configurar branch protection: `main` y `develop` sin push directo, CI requerido, 2 approves.
- [ ] **Tech Lead** — committear `AGENTS.md`, `docs/`, `CONTRIBUTING.md`, `README.md` (este scaffold).
- [ ] **Backend lead** — crear `backend/` con Spring Boot 3.x + Java 21 + Maven. Levantar un `/health` endpoint.
- [ ] **Backend lead** — configurar PostgreSQL local con docker-compose. Configurar Flyway.
- [ ] **Backend lead** — configurar JaCoCo con threshold 80% (que falle el build si baja).
- [ ] **Frontend lead** — crear `frontend/` con `ng new --strict --routing --style=scss`. Configurar paleta y tokens en `_tokens.scss`.
- [ ] **QA/DevOps** — `.github/workflows/backend-ci.yml` + `frontend-ci.yml` con los pasos del [workflow](./workflow.md).
- [ ] **QA/DevOps** — pre-commit hook con Husky (frontend) y maven-enforcer-plugin (backend).
- [ ] **Todo el equipo** — hacer un PR cada uno con un cambio mínimo para validar que el flow funciona.

**Definition of Done**:

- `git clone && cd backend && ./mvnw verify` → verde.
- `cd frontend && npm i && npm run lint && npm run build` → verde.
- Cualquier dev del equipo abre un PR contra `develop` → CI corre y bloquea hasta aprobar.

---

## Fase 1 — Modelado del dominio + integración pokemontcg.io (1–2 semanas)

**Objetivo**: los 146 cartas del set xy1 están cacheadas en DB. El equipo de frontend puede empezar a hacer mocks contra estos datos.

**Backend (paralelo)**:

- [ ] Modelo de datos: `Card`, `CardAttack`, `CardWeakness`, `CardResistance`, `User`, `Deck`, `DeckCard`.
- [ ] Migración Flyway con las tablas.
- [ ] Cliente HTTP de pokemontcg.io v2 (`RestTemplate` o `WebClient`).
- [ ] Tarea programada (o endpoint admin) que pobla la tabla `Card` con `set.id:xy1` paginado.
- [ ] Endpoint `GET /api/v1/cards` con filtros (tipo, nombre, paginación).
- [ ] Tests de integración: caché poblado correctamente, sin duplicados, los 146 cartas presentes.

**Frontend (paralelo)**:

- [ ] Modelos TypeScript espejo (`Card`, `Attack`, etc.) generados desde el OpenAPI del backend.
- [ ] Componente `<app-pokemon-card>` con props (`card`, `hp`, `damageCounters`, etc.).
- [ ] Servicio `CardService` con `searchCards()` consumiendo `/api/v1/cards`.

**Definition of Done**:

- `SELECT COUNT(*) FROM cards WHERE set_code = 'xy1'` → 146.
- `<app-pokemon-card>` renderiza correctamente con todos los tipos de carta del set.

---

## Fase 2 — Game Engine core (2–3 semanas) 🔥

**Objetivo**: el motor de reglas funciona aislado, con coverage ≥ 90% en componentes críticos. Sin Spring REST/WS.

> **Fase más crítica del TPI.** Asignar a los devs más fuertes. Code review obligatorio del Tech Lead.

**Tareas (por componente)**:

- [ ] `RuleValidator` — valida toda `PlayerAction` contra el estado actual. Tests citando cada RF.
- [ ] `DamageCalculator` — los 7 pasos de RF-01c con Chain of Responsibility. Tests con casos parametrizados.
- [ ] `StatusEffectManager` — aplicar, procesar entre turnos en orden fijo, manejar compatibilidades.
- [ ] `VictoryConditionChecker` — las 3 condiciones de victoria + muerte súbita.
- [ ] `TurnManager` — orquesta fases del turno con patrón State.
- [ ] `AttackPipeline` — encadena los `AttackHandler` de RF-01c.
- [ ] **EffectStrategy** por tipo de carta de Entrenador (Objeto, Partidario, Estadio, Herramienta). Cobertura del set xy1 (aprox 30-40 trainers).
- [ ] **Test ArchUnit**: `engine.*` NO importa `org.springframework.web.*`.

**Definition of Done**:

- JaCoCo report: `RuleValidator`, `DamageCalculator`, `StatusEffectManager` ≥ 90%.
- Cobertura global ≥ 80%.
- Un test de integración del motor (`MatchEngineIntegrationTest`) corre una partida sintética completa de inicio a fin.
- Cero imports de Spring web en `engine/`.

---

## Fase 3 — Deck Builder (1–2 semanas)

**Objetivo**: un jugador puede construir y guardar un mazo válido de 60 cartas.

**Backend**:

- [ ] `DeckValidator` — valida 60 cartas, ≤ 4 copias, ≤ 1 AS TÁCTICO, ≥ 1 Básico.
- [ ] Endpoints `GET/POST/PUT/DELETE /api/v1/decks`.
- [ ] Endpoint `POST /api/v1/decks/{id}/validate` (sin guardar).
- [ ] Tests: cada regla de validación con happy + cada caso de error.

**Frontend**:

- [ ] Pantalla `/decks` (lista de mazos del usuario).
- [ ] Pantalla `/decks/builder/[id?]` con:
  - Buscador de cartas (filtro por tipo, nombre).
  - Selector de cantidad (1-4 o ilimitada para Básicas).
  - Contador `X/60`.
  - Listado lateral del mazo en construcción.
  - Validaciones en vivo (rojo + mensaje al exceder límites).
- [ ] Botón Guardar (deshabilitado hasta que el mazo sea válido) → llama al backend.

**Definition of Done**:

- Un usuario puede armar un mazo válido y guardarlo.
- Intentar guardar un mazo inválido muestra mensajes accionables (RNF-06).

---

## Fase 4 — Persistencia de partida + matchmaking (1 semana)

**Objetivo**: dos jugadores pueden crear/unirse a una partida desde el lobby. El estado persiste.

**Backend**:

- [ ] Modelo `Match`, `MatchPlayer`, `MatchSnapshot`, `MatchLog`.
- [ ] Endpoint `POST /api/v1/matches` (crea con estado `WAITING`).
- [ ] Endpoint `POST /api/v1/matches/{id}/join` (entra Player 2, transiciona a `SETUP`).
- [ ] Endpoint `GET /api/v1/matches/open`.
- [ ] Lógica de snapshot post-acción (`MatchService.persistSnapshot`).
- [ ] Lógica de log inmutable.
- [ ] Reconstrucción desde el último snapshot.

**Frontend**:

- [ ] Pantalla `/lobby` con listado de partidas abiertas + botón crear.
- [ ] Pantalla `/match/[id]/waiting` mientras espera al segundo jugador.

---

## Fase 5 — WebSockets + sincronización (1–2 semanas) 🔥

**Objetivo**: el estado se sincroniza en tiempo real entre ambos clientes. Tema NO dictado en clase — espíritu investigativo del TPI.

**Backend**:

- [ ] `spring-boot-starter-websocket` con STOMP.
- [ ] `WebSocketConfig` con endpoint `/ws` y broker `/topic` `/queue` `/app`.
- [ ] `MatchWebSocketController` con handlers para `/app/match/{id}/action`.
- [ ] `MatchEventPublisher` (Observer) que broadcastea a `/topic/match/{id}/events` y empuja state a `/topic/match/{id}/state`.
- [ ] Filtrado de `MatchStateDTO` por perspectiva del jugador (mano del oponente solo count).
- [ ] Manejo de reconexión: al re-suscribirse, reenviar snapshot.

**Frontend**:

- [ ] `WebSocketService` (singleton) con conexión STOMP, manejo de reconexión exponencial backoff.
- [ ] `MatchStateService` que expone `Observable<MatchState>` actualizado por el WS.
- [ ] Componentes consumen el observable directo, sin lógica de juego propia.

---

## Fase 6 — Tablero interactivo (2–3 semanas)

**Objetivo**: el frontend tiene un tablero usable con drag & drop. Una partida se puede jugar de inicio a fin manualmente.

**Tareas**:

- [ ] Layout del tablero (ver [design-system.md](./design-system.md)).
- [ ] Drag & drop con Angular CDK.
- [ ] Highlights de targets válidos.
- [ ] Panel de acciones con botones contextuales.
- [ ] Log de acciones visible.
- [ ] Notificaciones (toasts) para eventos.
- [ ] Visualización de condiciones especiales (rotación + badges).
- [ ] Cartas de Premio con face-down → reveal animado al ganarlas.
- [ ] Modal de selección de target para Entrenadores que lo requieran.
- [ ] Pantalla de fin de partida con resultado.

**Definition of Done**:

- Dos navegadores conectados a la misma partida pueden jugar un match completo manualmente.

---

## Fase 7 — Testing + cobertura + documentación (1–2 semanas)

**Objetivo**: cumplir todos los requerimientos de testing y entregar la documentación final.

**Tareas**:

- [ ] Tests de integración del backend: partida completa, mulligan múltiple, evolución, knockout, victoria.
- [ ] Subir cobertura del frontend a ≥ 70%.
- [ ] Test E2E del flujo mínimo (crear mazo → unirse a partida → ejecutar un turno).
- [ ] **Swagger/OpenAPI completo**, descripciones, ejemplos, response schemas.
- [ ] **README.md** con instrucciones de instalación, ejecución local, stack, diagrama de arquitectura.
- [ ] **Script SQL** con esquema completo + seed data (`V999__seed_xy1_cards.sql`).
- [ ] **Manual de despliegue** (`docs/deployment.md`).
- [ ] **Reporte JaCoCo final**.
- [ ] **Decisiones de diseño justificadas** en `docs/architecture.md` (ya cubierto en buena parte).
- [ ] Code freeze 48hs antes de la entrega.

---

## Fase 8 — Bonus opcionales (paralelo, si hay tiempo)

| Bonus | Puntos extra | Effort |
|---|---|---|
| Mazo temático funcional como seed data | +10 | Medio |
| Megaevoluciones | +? | Alto |
| Animaciones de ataques / evoluciones / KO | +2 | Medio |
| Sistema de ranking o historial por jugador | +1 | Bajo-Medio |
| Chat entre jugadores | +2 | Bajo-Medio |
| Autenticación JWT | (opcional de seguridad) | Bajo |
| Otras expansiones además de xy1 | bonus | Bajo |

**Regla**: los opcionales solo cuentan **si los obligatorios están cumplidos**. No compensan incumplimientos de RF o RNF obligatorios.

---

## Hitos y fechas (placeholder — completar)

| Hito | Fecha objetivo | Responsable |
|---|---|---|
| Fase 0 completa | `<YYYY-MM-DD>` | Tech Lead |
| Game Engine core (Fase 2) | `<YYYY-MM-DD>` | Backend Engine |
| Primera partida E2E jugable | `<YYYY-MM-DD>` | Todo el equipo |
| Code freeze | `<YYYY-MM-DD>` (48hs antes de entrega) | Tech Lead |
| Entrega final | `<YYYY-MM-DD>` | Todos |

**Reuniones sugeridas**:

- **Daily de 15 min** (sincrónica o asincrónica en Discord/Slack).
- **Demo + retro cada viernes** (30 min).
- **Pair / mob programming** del Game Engine 2x por semana.
