        # Roadmap

Plan de fases sugerido para el TPI con división de tareas por rol. **El equipo es de 7 personas** — esta división es un punto de partida; ajustar según habilidades y disponibilidad de cada uno.

> Las fases están pensadas para ejecutarse en **paralelo** donde tiene sentido (frontend trabaja sobre mocks mientras backend implementa, etc.).

---

## Equipo (7 personas)

| # | Rol | Persona | GitHub | Responsabilidad principal |
|---|---|---|---|---|
| 1 | Tech Lead | Tronco | [@mateoadrianoconte](https://github.com/mateoadrianoconte) | Arquitectura, review obligatorio del Game Engine, decide divergencias del Rulebook, mantiene `docs/` |
| 2 | Backend — Game Engine | Juli | [@DiscaJulieta](https://github.com/DiscaJulieta) | `engine/` aislado: RuleValidator, DamageCalculator, StatusEffectManager, VictoryConditionChecker, TurnManager (pair con Juan) |
| 3 | Backend — Game Engine | Juan | [@421483JMT](https://github.com/421483JMT) | Idem fila 2 (pair con Juli) |
| 4 | Backend — API + Persistencia + WS | Jero | [@412157-1w1-Guemberena-Jeronimo](https://github.com/412157-1w1-Guemberena-Jeronimo) | Controllers REST, WebSockets (STOMP), Spring Data, integración pokemontcg.io con caché |
| 5 | Frontend — Tablero | Bauti | [@BautistaChamorro](https://github.com/BautistaChamorro) | Componente de partida, drag & drop con Angular CDK, sincronización WS, animaciones |
| 6 | Frontend — Lobby + Deck Builder | Marti | [@martinatahir](https://github.com/martinatahir) | Lobby, deck builder con validación visual en vivo, autenticación (si aplica) |
| 7 | QA / DevOps | Mateo Pelado | [@412102-PRESSET](https://github.com/412102-PRESSET) | Tests de integración + E2E (Cypress/Playwright), cobertura JaCoCo, CI/CD, dependency scanning, doc final |

> **Por qué este split**: el Game Engine concentra la lógica crítica (RF-01 a RF-07) y se evalúa con coverage estricta (≥90% en 3 componentes). Dos devs en paralelo permiten pair-programming y review cruzado. El rol de WS+API+Persistencia se concentra en una persona porque las 3 capas están muy acopladas en el flujo de "acción del jugador → broadcast del nuevo estado". QA dedicado es **crítico** dado que el TPI evalúa 10 puntos por testing (5 unitarios + 3 integración + 2 E2E).

### Reglas de colaboración (Fases 0-1)

> Estas reglas y la tabla de roles de arriba describen cómo arrancamos en las Fases 0-1. Desde la Fase 2 aplica el modelo full-stack equitativo de la sección siguiente.

- **Pair programming obligatorio del Game Engine** al menos 2 veces por semana entre los devs 2-3 (los más críticos).
- **El Tech Lead no codea features grandes** — su tiempo va a code review, mantener docs, desbloquear al equipo y revisar el contrato del motor.
- **2 approves por PR** se cumplen fácil: hay 6 reviewers potenciales por cada autor.
- **QA/DevOps no espera al final** — desde Fase 0 configura CI y arma tests de integración en paralelo con el avance del backend.

### Modelo de trabajo desde Fase 2 — full-stack equitativo

> **A partir de la Fase 2 dejamos de lado los roles.** La tabla de roles y las reglas de arriba quedan como referencia histórica de cómo arrancamos. De acá en adelante **no hay Tech Lead ni roles fijos**: los 7 somos devs full-stack y cada uno toca backend, frontend, tests y lo que haga falta.

- Las issues de cada fase se reparten **equitativamente** entre los 7. El objetivo es que al cierre del proyecto **todos terminemos con una cantidad de commits parecida**.
- Si una fase no parte en partes iguales (p. ej. no alcanza para 2 issues por cabeza), no pasa nada: al que le toque una sola, que sea la **más difícil**, para compensar.
- En tareas **críticas** (las de cobertura ≥90% del engine, marcadas con ⭐) trabajamos en **pareja**: un *owner* responsable + un *co-owner* que revisa y aporta. Así nadie queda solo en lo que más pesa en la nota.
- El **review de PRs sigue siendo obligatorio (2 approves)**, pero lo hace cualquiera del equipo, no un Tech Lead designado.

### Convención de status

Cada fase tiene una **tabla de status** con todas sus tareas. Al cerrar un PR que completa una tarea, el autor marca la fila como ✅ en el mismo PR. Si era la última tarea de la fase, además cambia el encabezado a `✅ COMPLETA`. Detalle en [workflow.md](./workflow.md#convención-actualizar-el-roadmap-al-cerrar-tareas-de-fase).

**Estados:**

| Símbolo | Significado |
|---|---|
| ⏳ | Pendiente (nadie arrancó) |
| 🟡 | En progreso (hay PR abierta o branch activa) |
| ✅ | Hecho y mergeado a `develop` |
| 🚫 | Bloqueada (espera otra tarea — ver "Orden y dependencias" de la fase) |

---

## Fase 0 — Setup ✅ COMPLETA (deadline 2026-05-28, cerrada 2026-05-25)

**Objetivo**: el proyecto compila, tests verdes, CI verde, todos los devs pueden correrlo local.

**Resultado:** entregada **3 días antes** de la deadline.

### Status

| Estado | Issue | Tarea | Asignado |
|---|---|---|---|
| ✅ | — | Scaffold BE + FE + docs + CI inicial | Mateo Pelado |
| ✅ | [#3](https://github.com/2026-P3-BE/tpi-pokemon-2w2-04/issues/3) | Branch protection en `main` y `develop` | Tronco |
| ✅ | [#4](https://github.com/2026-P3-BE/tpi-pokemon-2w2-04/issues/4) | `docker-compose.yml` + PostgreSQL 16 + `application-dev.yml` | Jero |
| ✅ | [#5](https://github.com/2026-P3-BE/tpi-pokemon-2w2-04/issues/5) | Flyway + `V1__init.sql` | Jero |
| ✅ | [#6](https://github.com/2026-P3-BE/tpi-pokemon-2w2-04/issues/6) | JaCoCo con threshold 80% | Jero |
| ✅ | [#7](https://github.com/2026-P3-BE/tpi-pokemon-2w2-04/issues/7) | Exponer `/actuator/health` | Jero |
| ✅ | [#8](https://github.com/2026-P3-BE/tpi-pokemon-2w2-04/issues/8) | `_tokens.scss` con paleta del design-system | Marti |
| ✅ | [#9](https://github.com/2026-P3-BE/tpi-pokemon-2w2-04/issues/9) | `.code_quality/{checkstyle,pmd}_rules.xml` + reactivar en CI | Mateo Pelado |
| ✅ | [#10](https://github.com/2026-P3-BE/tpi-pokemon-2w2-04/issues/10) | Pre-commit hooks (Husky FE + maven-enforcer BE) | Mateo Pelado |
| ✅ | [#11](https://github.com/2026-P3-BE/tpi-pokemon-2w2-04/issues/11) | Cada dev mergea 1 PR mínimo | Todos |

### Orden y dependencias

**Se puede arrancar en paralelo (día 1):**

- #3 (Tronco) — independiente, solo configuración en GitHub.
- #4 (Jero) — independiente, solo docker-compose y yml.
- #6 (Jero) — independiente, solo pom config. Puede ir en paralelo con #4.
- #8 (Marti) — independiente, archivo nuevo.
- #9 (Mateo Pelado) — independiente, crea archivos nuevos.
- #10 (Mateo Pelado) — independiente.

**Tienen prerrequisitos:**

- #5 Flyway → necesita **#4** terminada (Postgres corriendo para probar).
- #7 `/actuator/health` → no técnicamente bloqueada, pero conviene hacerla después de #5 para no tocar el `application.yml` dos veces.
- #11 PRs mínimos → necesita **#3** mergeada (sino branch protection no aplica al PR de prueba).

**Diagrama de orden:**

```
#3 ─┐
#4 ─┼─► #5 ─► #7
#6 ─┤
#8 ─┤
#9 ─┤
#10 ┘
       #3 ─► #11
```

**Definition of Done:**

- `git clone && cd BE && mvn verify` → verde.
- `cd FE && npm i && npm run build` → verde.
- Cualquier dev abre un PR contra `develop` → CI corre y bloquea hasta aprobar.

---

## Fase 1 — Modelado del dominio + integración pokemontcg.io (deadline 2026-06-07) — ✅ COMPLETA

**Objetivo**: las 146 cartas del set xy1 están cacheadas en DB. El frontend puede consumir el endpoint real.

### Status

| Estado | Issue | Tarea | Asignado |
|---|---|---|---|
| ✅  | [#12](https://github.com/2026-P3-BE/tpi-pokemon-2w2-04/issues/12) | Entidades JPA (Card, Deck, User, etc.) | Jero |
| ✅  | [#13](https://github.com/2026-P3-BE/tpi-pokemon-2w2-04/issues/13) | Migración `V2__cards_and_decks.sql` | Jero |
| ✅  | [#14](https://github.com/2026-P3-BE/tpi-pokemon-2w2-04/issues/14) | `PokemonTcgClient` (HTTP a pokemontcg.io v2) | Jero |
| ✅  | [#15](https://github.com/2026-P3-BE/tpi-pokemon-2w2-04/issues/15) | Importador del set xy1 | Jero |
| ✅  | [#16](https://github.com/2026-P3-BE/tpi-pokemon-2w2-04/issues/16) | `GET /api/v1/cards` con filtros | Jero |
| ✅  | [#17](https://github.com/2026-P3-BE/tpi-pokemon-2w2-04/issues/17) | OpenAPI annotations | Jero |
| ✅  | [#18](https://github.com/2026-P3-BE/tpi-pokemon-2w2-04/issues/18) | Modelos TS + `CardService` | Marti |
| ✅ | [#53](https://github.com/2026-P3-BE/tpi-pokemon-2w2-04/issues/53) | `AttackResponseDto` en `CardResponseDto` (follow-up de #15) | Jero |
| ✅ | [#19](https://github.com/2026-P3-BE/tpi-pokemon-2w2-04/issues/19) | Componente `<app-pokemon-card>` | Bauti |
| ✅ | [#20](https://github.com/2026-P3-BE/tpi-pokemon-2w2-04/issues/20) | Página dummy `/cards` | Marti |
| ✅ | [#23](https://github.com/2026-P3-BE/tpi-pokemon-2w2-04/issues/23) | Testcontainers para int tests | Mateo Pelado |
| ✅ | [#24](https://github.com/2026-P3-BE/tpi-pokemon-2w2-04/issues/24) | Postgres service en CI (cubierto por Testcontainers #23) | Mateo Pelado |
| ✅ | [#25](https://github.com/2026-P3-BE/tpi-pokemon-2w2-04/issues/25) | Dependabot (Maven + npm + Actions) | Mateo Pelado |

> El **F2-prep** (#21 y #22) también arranca acá en paralelo aunque pertenece a la Fase 2 — ver sección Fase 2.

### Orden y dependencias

**Prerrequisitos para arrancar Fase 1:**

- Fase 0 con **#4 (Postgres), #5 (Flyway) y #6 (JaCoCo)** listas. Sin esas tres no se puede correr ni testear nada del modelo.

**Se puede arrancar en paralelo apenas Fase 0 esté lista:**

- #12 (entidades JPA) y #14 (PokemonTcgClient) — Jero las puede paralelizar él mismo o ir secuencial.
- #19 (`<app-pokemon-card>`) — Bauti puede arrancar con un modelo TS hardcodeado y reemplazarlo cuando #18 esté listo.
- #21 (F2-prep diseño engine) — Juli + Juan arrancan en paralelo a todo lo de Fase 1.
- #23, #25 (Mateo Pelado QA) — independientes.

**Tienen prerrequisitos dentro de Fase 1:**

- #13 (migración V2) → necesita **#12** (las entidades definen el schema).
- #15 (importador) → necesita **#12, #13, #14**.
- #16 (`GET /cards`) → necesita **#12, #13**.
- #17 (OpenAPI) → necesita **#16** (anota endpoints que existen).
- #18 (modelos TS + service) → ideal después de **#17** para autogenerar tipos. Si Marti necesita arrancar antes, define tipos manualmente y los reemplaza después.
- #20 (página `/cards`) → necesita **#18 y #19**.
- #24 (Postgres en CI) → conviene después de **#23** (Testcontainers) para no duplicar configuración.

**Diagrama de orden:**

```
Fase 0 done
   │
   ├─► #12 ─┬─► #13 ─┬─► #15
   │        ├─► #16 ─► #17 ─► #18 ─┬─► #20
   │        ├─► #14 ─► #15         │
   │                               │
   ├─► #19 ──────────────────────┘
   ├─► #21 (F2-prep, paralelo total)
   ├─► #23 ─► #24
   └─► #25 (paralelo total)
```

### Definition of Done

- `SELECT COUNT(*) FROM cards WHERE set_code = 'xy1'` → 146.
- `<app-pokemon-card>` renderiza correctamente con todos los tipos del set.
- Cobertura backend ≥ 80% (sigue cumpliendo el gate de JaCoCo).
- Int tests del importador corren contra Postgres real (Testcontainers o service en CI).

---

## Fase 2 — Game Engine core (deadline 2026-06-14) — ✅ COMPLETA

**Objetivo**: el motor de reglas funciona aislado, con coverage ≥ 90% en componentes críticos. Sin Spring REST/WS.

> **Fase más crítica del TPI.** Reparto equitativo (2 tareas por dev); los 3 componentes de cobertura ≥90% (⭐) se trabajan en pareja (owner · co-owner). Review obligatorio de cualquier dev. **Issues finas creadas (#59–#66)** — listas para arrancar tras #21/#22.

### Status

| Estado | Issue | Tarea | Asignado (owner · co-owner) |
|---|---|---|---|
| ✅ | [#21](https://github.com/2026-P3-BE/tpi-pokemon-2w2-04/issues/21) | F2-prep — package layout `engine/` + interfaces clave | Juli + Juan (pair) |
| ✅ | [#22](https://github.com/2026-P3-BE/tpi-pokemon-2w2-04/issues/22) | Test ArchUnit (engine.* ↛ Spring web/messaging/jpa) | Juli |
| ✅ | [#76](https://github.com/2026-P3-BE/tpi-pokemon-2w2-04/issues/76) | `PlayerState` + board en `GameState` — modelo de estado compartido (desbloquea #59-#66) | **Bauti** |
| ✅ | [#59](https://github.com/2026-P3-BE/tpi-pokemon-2w2-04/issues/59) | ⭐ `RuleValidator` — valida `PlayerAction` contra estado actual — [PR #84](https://github.com/2026-P3-BE/tpi-pokemon-2w2-04/pull/84) | **Jero** · Marti |
| ✅ | [#60](https://github.com/2026-P3-BE/tpi-pokemon-2w2-04/issues/60) | ⭐ `DamageCalculator` — Chain of Responsibility con 7 pasos de RF-01c — [PR #97](https://github.com/2026-P3-BE/tpi-pokemon-2w2-04/pull/97) | **Juan** · Bauti |
| ✅ | [#61](https://github.com/2026-P3-BE/tpi-pokemon-2w2-04/issues/61) | ⭐ `StatusEffectManager` — aplicar, procesar entre turnos — [PR #85](https://github.com/2026-P3-BE/tpi-pokemon-2w2-04/pull/85) | **Tronco** · Mateo Pelado |
| ✅ | [#62](https://github.com/2026-P3-BE/tpi-pokemon-2w2-04/issues/62) | `VictoryConditionChecker` — 3 condiciones + muerte súbita | **Bauti** |
| ✅ | [#63](https://github.com/2026-P3-BE/tpi-pokemon-2w2-04/issues/63) | `TurnManager` — orquesta fases del turno (patrón State) — [PR #86](https://github.com/2026-P3-BE/tpi-pokemon-2w2-04/pull/86) | **Tronco** |
| ✅ | [#64](https://github.com/2026-P3-BE/tpi-pokemon-2w2-04/issues/64) | `AttackPipeline` — encadena `AttackHandler` de RF-01c — implementado dentro de #60/[#83](https://github.com/2026-P3-BE/tpi-pokemon-2w2-04/issues/83) ([PR #97](https://github.com/2026-P3-BE/tpi-pokemon-2w2-04/pull/97)); issue cerrada | **Jero** |
| ✅ | [#65](https://github.com/2026-P3-BE/tpi-pokemon-2w2-04/issues/65) | `EffectStrategy` por tipo de Entrenador (Objeto/Partidario/Estadio/Herramienta) — [PR #96](https://github.com/2026-P3-BE/tpi-pokemon-2w2-04/pull/96) | **Marti** |
| ⏳ | [#66](https://github.com/2026-P3-BE/tpi-pokemon-2w2-04/issues/66) | `MatchEngineIntegrationTest` — partida sintética end-to-end — **desbloqueada** (#103 mergeada), lista para arrancar | **Mateo Pelado** |
| ✅ | [#83](https://github.com/2026-P3-BE/tpi-pokemon-2w2-04/issues/83) | Pasos 2–5 y 7 del pipeline — confusión, prerequisitos y `AttackEffectStrategy` (follow-up #60) — [PR #97](https://github.com/2026-P3-BE/tpi-pokemon-2w2-04/pull/97) | **Juan** · Bauti |
| ✅ | [#87](https://github.com/2026-P3-BE/tpi-pokemon-2w2-04/issues/87) | `KnockoutResolver` — descarte + premio + reemplazo del Activo (RF-01d/RF-01f) — [PR #92](https://github.com/2026-P3-BE/tpi-pokemon-2w2-04/pull/92) | **Tronco** |
| ✅ | [#100](https://github.com/2026-P3-BE/tpi-pokemon-2w2-04/issues/100) | `StadiumInPlay` — dueño del Estadio en `sharedField` para descarte correcto — [PR #104](https://github.com/2026-P3-BE/tpi-pokemon-2w2-04/pull/104) | **Bauti** |
| ✅ | [#101](https://github.com/2026-P3-BE/tpi-pokemon-2w2-04/issues/101) | `EffectContext` + `TargetRef` — selección de targets para efectos (Entrenador y ataques) — [PR #105](https://github.com/2026-P3-BE/tpi-pokemon-2w2-04/pull/105) | **Bauti** |
| ✅ | [#102](https://github.com/2026-P3-BE/tpi-pokemon-2w2-04/issues/102) | refactor — `EffectRegistry` → `TrainerEffectRegistry` (simetría con `AttackEffectRegistry`) | **Bauti** |
| ✅ | [#103](https://github.com/2026-P3-BE/tpi-pokemon-2w2-04/issues/103) | `DefaultGameEngine` — facade RNF-04 + dispatch de `PlayerAction` (desbloquea #66) — [PR #116](https://github.com/2026-P3-BE/tpi-pokemon-2w2-04/pull/116) | **Tronco** |
| ✅ | [#114](https://github.com/2026-P3-BE/tpi-pokemon-2w2-04/issues/114) | Implementar los 11 efectos de Entrenador restantes de xy1 (follow-up #65) — [PR #118](https://github.com/2026-P3-BE/tpi-pokemon-2w2-04/pull/118) | **Marti** |
| ✅ | [#119](https://github.com/2026-P3-BE/tpi-pokemon-2w2-04/issues/119) | Cablear los efectos pasivos de Entrenadores (Muscle Band, Hard Charm, Shadow Circle, Fairy Garden) en `CalculateDamageHandler` y `RuleValidator` (follow-up #114) | **Juan** |

> **⭐ = cobertura ≥90% → pareja (owner · co-owner).** Reparto: 2 tareas por dev, todos tocan engine + tests. Detalle del modelo en [Modelo de trabajo desde Fase 2](#modelo-de-trabajo-desde-fase-2--full-stack-equitativo).

### Orden y dependencias

**Prerrequisitos:**

- Ninguno externo a la fase. **#21 arranca en paralelo a Fase 1** desde día 1 (no espera a que F1 termine).
- Una vez mergeado #21 (interfaces + package layout), recién ahí se pueden crear las issues finas del engine y arrancar implementación.

**Orden interno:**

```
#21 (interfaces) ─► #22 (ArchUnit) ─┐
                                    ▼
        RuleValidator ────────────► TurnManager ──┐
              │                                   │
        DamageCalculator ─► AttackPipeline ───────┤
              │                                   │
        StatusEffectManager ──────────────────────┼─► MatchEngineIntegrationTest
              │                                   │
        VictoryConditionChecker ──────────────────┤
              │                                   │
        EffectStrategy (Trainers) ────────────────┘
```

- `RuleValidator`, `DamageCalculator` y `StatusEffectManager` se pueden hacer en paralelo (interfaces vacías de cada uno).
- `AttackPipeline` necesita `DamageCalculator` listo.
- `TurnManager` necesita `RuleValidator` y conoce a los demás por interfaz.
- `EffectStrategy` se puede arrancar después del layout pero antes de TurnManager.
- El integration test es la última tarea — valida todo lo anterior.

### Definition of Done

- JaCoCo report: `RuleValidator`, `DamageCalculator`, `StatusEffectManager` ≥ 90%.
- Cobertura global ≥ 80%.
- `MatchEngineIntegrationTest` corre una partida sintética completa de inicio a fin.
- Cero imports de Spring web/messaging/jpa en `engine/` (verificado por ArchUnit).

---

## Fase 3 — Deck Builder (deadline 2026-06-14) — ✅ COMPLETA

**Objetivo**: un jugador puede construir y guardar un mazo válido de 60 cartas.

> Reparto **full-stack equitativo** (1 issue por dev, los 7). Review obligatorio de cualquier dev. Issues finas creadas (#67–#73).

### Status

| Estado | Issue | Tarea | Asignado |
|---|---|---|---|
| ✅ | [#67](https://github.com/2026-P3-BE/tpi-pokemon-2w2-04/issues/67) | BE — `DeckValidator` (60, ≤4 copias, ≥1 Básico — regla AS TÁCTICO removida en [#82](https://github.com/2026-P3-BE/tpi-pokemon-2w2-04/issues/82)) + unit tests | Juli |
| ✅ | [#68](https://github.com/2026-P3-BE/tpi-pokemon-2w2-04/issues/68) | BE — CRUD `GET/POST/PUT/DELETE /api/v1/decks` + DTOs + ownership | Jero |
| ✅ | [#69](https://github.com/2026-P3-BE/tpi-pokemon-2w2-04/issues/69) | BE — `POST /api/v1/decks/{id}/validate` (dry-run) + integration tests | Juan |
| ✅ | [#70](https://github.com/2026-P3-BE/tpi-pokemon-2w2-04/issues/70) | FE — `DeckService` + modelos TS + regen API client — [PR #111](https://github.com/2026-P3-BE/tpi-pokemon-2w2-04/pull/111) | Marti |
| ✅ | [#71](https://github.com/2026-P3-BE/tpi-pokemon-2w2-04/issues/71) | FE — Pantalla `/decks` (lista de mazos del user) | Tronco |
| ✅ | [#72](https://github.com/2026-P3-BE/tpi-pokemon-2w2-04/issues/72) | FE — Pantalla `/decks/builder/[id?]` (buscador, contador, validación en vivo, botón Guardar) | Bauti |
| ✅ | [#73](https://github.com/2026-P3-BE/tpi-pokemon-2w2-04/issues/73) | QA — E2E del deck builder (Playwright: happy + negativo) + cobertura de la fase verificada (BE ≥80% JaCoCo; FE 93% stmts / 74.6% branches — sin gaps) | Mateo Pelado |
| ✅ | [#82](https://github.com/2026-P3-BE/tpi-pokemon-2w2-04/issues/82) | Docs+BE — remover regla AS TÁCTICO del scope obligatorio xy1 (criterio de cátedra 2026-06-04) | Juli |

### Orden y dependencias

**Prerrequisitos:**

- **Fase 1 completa** (entidades Card/Deck, `<app-pokemon-card>`, `CardService`).
- NO depende de Fase 2 (engine) — el DeckValidator es lógica propia de mazo, no de juego.

**Se puede paralelizar:**

- BE (#67 Juli, #68 Jero, #69 Juan) arranca en cuanto F1 esté mergeada.
- FE (#70 Marti, #71 Tronco, #72 Bauti) arranca en paralelo con `DeckService` mockeado y enchufa los endpoints reales apenas estén.
- QA (#73 Mateo Pelado) es la última: valida la integración FE↔BE.

**Orden interno (con issues):**

```
F1 done
  │
  ├─► #67 DeckValidator ─┬─► #68 CRUD /decks ─┬─► #69 /validate (dry-run) + int tests
  │                      │                    │
  │                      └─► #70 DeckService ─┼─► #71 /decks (lista)
  │                                           │
  │                                           └─► #72 /builder (validación en vivo) ─┐
  │                                                                                  │
  └──────────────────────────────────────────────────────────────► #73 E2E + cobertura
```

- **#67 DeckValidator** no depende de nadie en F3 → arranca primero.
- **#68 CRUD** usa #67 para validar al guardar (stub mientras tanto).
- **#69 /validate** necesita #67 (reglas) + #68 (cargar mazo por id).
- **#70 DeckService** necesita el OpenAPI de #68; el método `validate()` se cierra con #69.
- **#71 /decks** y **#72 /builder** consumen #70; #72 además usa #69 para la validación en vivo.
- **#73 QA** es la última: requiere todo lo anterior mergeado.

### Definition of Done

- Un usuario arma un mazo válido y lo guarda.
- Intentar guardar un mazo inválido muestra mensajes accionables (RNF-06).
- **xy1 specific:** la regla de "≤1 AS TÁCTICO" **se eliminó del validator** ([#82](https://github.com/2026-P3-BE/tpi-pokemon-2w2-04/issues/82), criterio de cátedra 2026-06-04): xy1 no contiene cartas ACE SPEC. Solo aplica si se incorpora opcionalmente un set que las incluya.

---

## Fase 3.1 — Correcciones de base: Flyweight de cartas + ciclo de usuarios/JWT (deadline 2026-06-14) — ✅ COMPLETA

**Objetivo**: endurecer el modelo de cartas para compartir definiciones como **Flyweight** (GoF) y evitar duplicar la definición de cada carta por slot/partida/snapshot. Además, **reemplazar el stub de identidad `X-User-Id` por autenticación real con JWT** para que el matchmaking de Fase 4 tenga usuarios de verdad.

> **Gate previo a Fase 4.** Se detectó que la definición `Card`/`Attack` se documenta como inmutable pero expone setters, y que al construir la partida desde el mazo se materializaría un objeto `Card` por slot (~120 por partida) en vez de referenciar las 146 definiciones xy1 compartidas. Se corrige **antes** de #123/#126 para no hornear el enfoque malo en el modelo y los snapshots.

### Status

**Flyweight de cartas**

| Estado | Issue | Tarea | Asignado   |
|---|---|---|------------|
| ✅ | [#131](https://github.com/2026-P3-BE/tpi-pokemon-2w2-04/issues/131) | `Card`/`Attack` inmutables — estado intrínseco del Flyweight (quitar setters, campos `final`, copia defensiva, auditar usos que mutan) | **Juli**   |
| ✅ | [#132](https://github.com/2026-P3-BE/tpi-pokemon-2w2-04/issues/132) | `CardRegistry` — factory Flyweight `CardEntity → Card` canónico (1 instancia por id; boundary mapper de #123/#126) | **Tronco** |

**Ciclo de usuarios — migración stub `X-User-Id` → JWT** (scope mínimo: username + password; sin roles/email/refresh)

| Estado | Issue | Tarea | Asignado |
|---|---|---|---|
| ✅ | [#138](https://github.com/2026-P3-BE/tpi-pokemon-2w2-04/issues/138) | BE — Infra de seguridad JWT: `SecurityConfig` stateless + `JwtService` + `JwtAuthenticationFilter` + `PasswordEncoder` (BCrypt) ⭐ seguridad | **Jero** |
| ✅ | [#139](https://github.com/2026-P3-BE/tpi-pokemon-2w2-04/issues/139) | BE — `AuthService` + `AuthController` (`POST /auth/register`, `POST /auth/login` → JWT) + DTOs + OpenAPI | **Juan** |
| ✅ | [#140](https://github.com/2026-P3-BE/tpi-pokemon-2w2-04/issues/140) | BE — Migrar `CurrentUserProvider` a `SecurityContext` + retirar stub `X-User-Id` + adaptar int tests | **Mateo Pelado** |
| ✅ | [#141](https://github.com/2026-P3-BE/tpi-pokemon-2w2-04/issues/141) | FE — Plomería de auth: `AuthService` + interceptor `Bearer` + route guards + storage del token | **Bauti** |
| ✅ | [#142](https://github.com/2026-P3-BE/tpi-pokemon-2w2-04/issues/142) | FE — Pantallas `/login` y `/register` (forms, validación, manejo de errores) | **Marti** |

### Orden y dependencias

**Flyweight:**

```
#131 Card/Attack inmutables ──► #132 CardRegistry (Flyweight) ──► habilita #123/#126 (Fase 4)
```

- **#131** es prerrequisito de **#132**: compartir una instancia mutable es inseguro.
- **#132** es el boundary mapper que la Fase 4 necesita igual: #123 (modelo) lo usa para construir la partida; #126 (snapshot) **serializa ids y rehidrata vía el registry** en lugar de copiar la carta entera por slot.

**Usuarios/JWT:**

```
#138 Infra JWT ──┬─► #139 AuthService/Controller ──► #141 FE plomería ──► #142 FE pantallas
                 └─► #140 CurrentUserProvider → SecurityContext + adaptar int tests
```

- **#138** es la base (infra de seguridad) → desbloquea #139 y #140. Es ⭐ de seguridad: review cuidadoso.
- **#139** necesita el `JwtService` de #138 para emitir el token; **#140** necesita que el filtro de #138 popule el `SecurityContext`.
- **#141** (FE) puede arrancar con el contrato de login mockeado y enchufar #139 cuando esté; **#142** consume el `AuthService` de #141.
- **Sin migración Flyway nueva**: la tabla `users` y `password_hash` ya existen desde V2. El contrato `CurrentUserProvider` ya estaba diseñado para que el swap a JWT toque solo su binding.

> Los dos frentes (Flyweight y usuarios) son **independientes entre sí** y corren en paralelo. Reasignación: #131/#132 quedaron a mano en Juli y Tronco; las 5 de usuarios se repartieron entre los miembros que aún no habían tocado la 3.1.

### Definition of Done

- Cero `setX(...)` sobre `Card`/`Attack` en `main`; listas inmodificables.
- `CardRegistry.forId(id)` devuelve la **misma instancia** para el mismo id.
- Un usuario se **registra**, hace **login** y recibe un **JWT**; los endpoints protegidos exigen `Authorization: Bearer` y el stub `X-User-Id` deja de existir.
- `mvn clean verify` verde, cobertura ≥ 80%.

---

## Fase 4 — Persistencia de partida + matchmaking (deadline 2026-06-18) — ✅ COMPLETA

**Objetivo**: dos jugadores pueden crear/unirse a una partida desde el lobby. El estado persiste.

> Reparto **full-stack equitativo** (1 issue por dev, los 7). Las tareas se **rotaron** para que cada uno tome algo distinto a lo que venía haciendo en Fases 2–3. Review obligatorio de cualquier dev. Issues finas creadas (#123–#129).

### Status

| Estado | Issue | Tarea | Asignado |
|---|---|---|---|
| ✅ | [#123](https://github.com/2026-P3-BE/tpi-pokemon-2w2-04/issues/123) | BE — Modelo de dominio `Match`, `MatchPlayer`, `MatchSnapshot`, `MatchLog` + repos + migración Flyway V5 (cimiento) | **Juan** |
| ✅ | [#124](https://github.com/2026-P3-BE/tpi-pokemon-2w2-04/issues/124) | BE — `POST /api/v1/matches` (crea con `WAITING`) + `GET /matches/open` + DTOs | **Juli** |
| ✅ | [#125](https://github.com/2026-P3-BE/tpi-pokemon-2w2-04/issues/125) | BE — `POST /api/v1/matches/{id}/join` (P2 entra, transición a `SETUP`) + validaciones | **Marti** |
| ✅ | [#126](https://github.com/2026-P3-BE/tpi-pokemon-2w2-04/issues/126) | BE — Persistencia: snapshot + log append-only + reconstrucción + `GET /matches/{id}` + `/log` + surrender | **Mateo Presset** |
| ✅ | [#127](https://github.com/2026-P3-BE/tpi-pokemon-2w2-04/issues/127) | FE — Pantalla `/lobby` (listar partidas abiertas + crear + unirse) | **Tronco** |
| ✅ | [#128](https://github.com/2026-P3-BE/tpi-pokemon-2w2-04/issues/128) | FE — Pantalla `/match/{id}/waiting` (sala de espera + polling hasta `SETUP`) | **Bauti** |
| ✅ | [#129](https://github.com/2026-P3-BE/tpi-pokemon-2w2-04/issues/129) | QA — Integración matchmaking + prueba de reinicio del server + E2E lobby→waiting + cobertura | **Mateo Pelado** |

### Orden y dependencias

**Prerrequisitos:**

- **Fase 1 completa** (entidades User, Deck).
- **Fase 2 (engine) idealmente lista** — los snapshots persisten `MatchState` del engine. Si engine no está listo, se puede usar un placeholder JSON inicialmente y refactorear cuando engine se integre.
- **Fase 3 (Deck Builder) lista** — para crear partida hace falta elegir un mazo válido.

**Orden interno (con issues):**

```
F2 (idealmente) + F3 done
   │
   └─► #123 Modelo Match + migración V5 (cimiento, bloquea a todos)
          │
          ├─► #124 POST /matches (WAITING) + GET /open ─┬─► #125 POST /join (→ SETUP)
          │                                             │
          │                                             └─► #126 Persistencia: snapshot + log + reconstrucción + GET /{id} + /log + surrender
          │
          ├─► #127 FE /lobby ────────┐ (consume #124/#125; arranca con mock)
          │                          │
          └─► #128 FE /waiting ──────┤ (consume #125/#126; arranca con mock)
                                     │
                                     ▼
                            #129 QA (requiere TODO mergeado)
```

- **#123 Modelo** no depende de nadie en F4 → arranca primero y **bloquea al resto** (los demás stubbean el repo mientras tanto).
- **#124 crear/open** usa #123. **#125 join** necesita una partida en `WAITING` (#124) además del modelo.
- **#126 Persistencia** necesita el modelo (#123) y una partida con estado para snapshotear (#124/#125). El `persistSnapshot` se puede dejar para el final — el resto del CRUD no depende de él.
- **#127 /lobby** y **#128 /waiting** arrancan con `MatchService` mockeado y enchufan los endpoints reales apenas estén (#124/#125 para lobby; #125/#126 para waiting).
- **#129 QA** es la última: requiere todo lo anterior mergeado (incluye la prueba de reinicio del server que valida #126).

> **Prerrequisito real vs ideal:** la Fase 2 (engine) ya está prácticamente cerrada, así que `#126` persiste el `MatchState` real serializado (no un placeholder). Si algún detalle del engine faltara, se snapshotea el JSON disponible y se refactorea al integrar.

### Definition of Done

- Dos usuarios distintos pueden crear y unirse a la misma partida.
- Al cerrar el servidor y volver a levantarlo, la partida sigue existiendo con el último snapshot.
- El log es append-only (no se sobrescribe).

---

## Fase 5 — WebSockets + sincronización (deadline 2026-06-20) 🔥

**Objetivo**: el estado se sincroniza en tiempo real entre ambos clientes. Tema NO dictado en clase — espíritu investigativo del TPI.

> **Equipo Fase 5 (3 devs)**: Tronco · Mateo Pelado · Jero. Corre **en paralelo** a la Ventana A de Fase 6 (Marti, Juli, Bauti, Juan). Las issues se crean al cerrar Fase 4.

### Status

| Estado | Issue | Tarea | Asignado |
|---|---|---|---|
| ✅ | [#214](https://github.com/2026-P3-BE/tpi-pokemon-2w2-04/issues/214) | BE — `spring-boot-starter-websocket` + STOMP setup | Jero |
| ✅ | [#215](https://github.com/2026-P3-BE/tpi-pokemon-2w2-04/issues/215) | BE — `WebSocketConfig` (endpoint `/ws`, broker `/topic` `/queue` `/app`) | Jero |
| ✅ | [#216](https://github.com/2026-P3-BE/tpi-pokemon-2w2-04/issues/216) | BE — `MatchWebSocketController` (`/app/match/{id}/action`) | Jero |
| ⏳ | [#217](https://github.com/2026-P3-BE/tpi-pokemon-2w2-04/issues/217) | FE — `MatchStateService` con `Observable<MatchState>` | Jero |
| ✅ | [#218](https://github.com/2026-P3-BE/tpi-pokemon-2w2-04/issues/218) | BE — `MatchEventPublisher` (Observer) broadcastea events + state | Mateo Pelado |
| ✅ | [#219](https://github.com/2026-P3-BE/tpi-pokemon-2w2-04/issues/219) | BE — Filtrado de `MatchStateDTO` por perspectiva del jugador | Mateo Pelado |
| ✅ | [#220](https://github.com/2026-P3-BE/tpi-pokemon-2w2-04/issues/220) | FE — `WebSocketService` singleton (STOMP + exponential backoff) | Mateo Pelado |
| ✅ | [#221](https://github.com/2026-P3-BE/tpi-pokemon-2w2-04/issues/221) | BE — Persistir snapshot + log append-only en cada acción (engancha al publisher) | Tronco |
| ✅ | [#222](https://github.com/2026-P3-BE/tpi-pokemon-2w2-04/issues/222) | BE — Reconexión: re-suscripción reenvía último snapshot | Tronco |
| ✅ | [#223](https://github.com/2026-P3-BE/tpi-pokemon-2w2-04/issues/223) | BE — Integration test del flow WS end-to-end | Tronco |

> **Criterio del reparto**: los 3 son full-stack — cada uno arranca por una pieza BE distinta (infra/transport, broadcast/filtrado, persistencia/reconexión) y se queda con **al menos una tarea FE o de test** para no encasillarse. El IT WS y la persistencia van juntos porque cubren el mismo flujo (acción → snapshot → reconexión).

### Orden y dependencias

**Prerrequisitos:**

- **Fase 2 (engine) completa** — el WS recibe acciones, las pasa al engine, recibe nuevo estado, y lo broadcastea.
- **Fase 4 (Match persistido)** — el WS persiste snapshots después de cada acción.

**Orden interno:**

```
F2 + F4 done
   │
   ├─► WebSocketConfig (Jero) ──► MatchWebSocketController (Jero) ──┐
   │                                                                 │
   ├─► MatchEventPublisher (Pelado) ──► Filtrado por perspectiva (Pelado)
   │                                                                 │
   ├─► snapshot+log per-action (Tronco) ──► reconexión (Tronco) ─────┤
   │                                                                 ▼
   │                                                        IT WS end-to-end (Tronco)
   │
   └─► FE WebSocketService (Pelado) ──► FE MatchStateService (Jero)
       (arranca apenas el BE expone /ws con un evento de eco)
```

- BE y FE se pueden testear juntos con dos navegadores apenas BE expone `/ws` y un evento de eco.

### Definition of Done

- Una acción ejecutada por P1 se ve en pantalla de P2 en menos de 200ms (RNF-05).
- Si P1 pierde conexión y vuelve, re-recibe el estado actual sin perder turno.
- La mano del oponente nunca se filtra al frontend del otro jugador (solo cantidad).

---

## Fase 5.5 — Gate previo: Match Setup (RF-01a) ✅ COMPLETA

**Objetivo**: cerrar el gap detectado en review de RF-01a — la **preparación de partida** (barajar, robo de 7, mulligan, colocación inicial, reparto de 6 premios, coin flip y transición `SETUP → ACTIVE`) **no está implementada en ningún archivo del backend**. Solo existen piezas sueltas (`DeckShuffler`, `CoinFlipper`, `MatchState.SETUP` como enum, `INITIAL_PRIZE_COUNT` como constante de mapper) y un test (`MatchEngineIntegrationTest` "RF-01a") que arma el estado a mano y arranca en `ACTIVE` — **no testea el setup, testea con un estado ya seteado**.

> **Gate previo a Fase 6 Ventana B y a Fase 7.** Sin esto: (1) el tablero jugable (`MB-02..12`) no tiene `MatchState` que renderizar; (2) los IT de Fase 7 listan "mulligan múltiple" como criterio, **sin que exista nada que ejecutar un mulligan**. Se documenta y corrige antes del code freeze (2026-06-23).

### Status

| Estado | Issue | Tarea | Asignado |
|---|---|---|---|
| ✅ | [#303](https://github.com/2026-P3-BE/tpi-pokemon-2w2-04/issues/303) | BE — `MatchSetupService` — orquesta shuffle + draw 7 + mulligan loop + placement + 6 premios + coin flip + transición a `ACTIVE` (RF-01a) ⭐ ≥90% cobertura | 412102-PRESSET |

### Scope técnico

1. **Disparo**: `MatchServiceImpl.joinMatch()` ya transiciona el match a `MatchStatus.SETUP`. Invocar `MatchSetupService.run(match)` sincrónicamente en la misma transacción, post-transición. Es CPU-puro: shuffle + draw + reparto, sin I/O externo.
2. **Pipeline** (Facade GoF — un solo `run()` esconde los pasos):
   - Construir `GameState` inicial vacío (deck pile cargado desde `MatchPlayer.deck` vía `CardRegistry`).
   - **Barajar** ambos mazos con `DeckShuffler` (semilla determinística en tests; `RandomDeckShuffler` en prod).
   - **Robo inicial**: mover 7 cartas del top del deck a `hand` de cada jugador.
   - **Mulligan loop**:
     - Detectar "no hay Pokémon Básico en mano" mirando `Card.kind == POKEMON && stage == BASIC`.
     - Si aplica: emitir `MulliganDeclaredEvent` (con `revealedHand` — el filtro de perspectiva #219 decide qué muestra el broadcast), devolver las 7 cartas al deck, rebarajar, redibujar 7. Por cada mulligan declarado, **el oponente roba +1** del top de su deck (sin barajar el suyo).
     - Repetir **hasta que ambos** tengan ≥1 Básico. El loop termina con probabilidad 1 porque `DeckValidator` (RF-04) garantiza ≥1 Básico en el mazo.
   - **Placement** (decisión técnica abajo): definir `activePokemon` + `bench` (≤5) para cada jugador.
   - **Premios**: mover 6 cartas del top del deck a `prizeCards` de cada jugador.
   - **Coin flip** con `CoinFlipper`: define `startingPlayer`. Emitir `CoinFlipResolvedEvent`.
   - Transición: `matchState = ACTIVE`, `currentPlayer = startingPlayer`, `turnNumber = 1`, `currentPhase = DRAW`. La regla "el que empieza no roba en turno 1" ya la cubre RF-01b en `DefaultTurnManager`.
3. **Eventos** publicados vía `MatchEventPublisher` (#218) para broadcast WS: `MulliganDeclaredEvent`, `CoinFlipResolvedEvent`, `MatchSetupCompletedEvent`.
4. **Persistencia**: el listener de #221 ya engancha al publisher y persiste snapshot post-cada-evento. Sin trabajo adicional.

### Decisiones a alinear ANTES de codear

1. **Placement: ¿interactivo o automático?**
   - **A (fiel al RF)** — cada jugador elige Activo + hasta 5 Banca via WS. Bloquea hasta que ambos confirmen. Requiere nuevos `PlayerActionMessage`: `SETUP_PLACE_ACTIVE`, `SETUP_PLACE_BENCH`, `SETUP_CONFIRM`. **Costo**: alto, agrega un mini state-machine SETUP_PLACEMENT.
   - **B (pragmática, dado code freeze mañana)** — placement automático con heurística: primer Básico en mano = Activo; los siguientes Básicos = Banca hasta 5. Resto queda en mano. Dejar TODO documentado para Opción A post-entrega.
   - **Recomendación**: **B**, con tarea de seguimiento abierta. La rúbrica del TPI penaliza ausencia de la regla, no el grado de interactividad del placement.
2. **Mostrar mano al rival durante mulligan**: emitir `MulliganDeclaredEvent` con `revealedHand: List<CardId>`. El filtro de perspectiva (#219) controla quién la ve. **Recomendación**: incluirla en el evento; el FE decide UI.
3. **Sincronía vs evento Spring**: ejecutar dentro de `joinMatch()` sincrónicamente. La operación es ms (shuffle + reparto), no justifica `@EventListener` async ni complicar la transacción.

### Tests obligatorios (DoD)

- Setup happy path: ambos con ≥1 Básico al primer robo → no mulligan, 7 en mano, 6 premios, 1 Activo, ≥0 Banca, transición a ACTIVE.
- Mulligan simple: P1 sin Básico → declara mulligan → P2 roba +1 → ambos OK.
- Mulligan múltiple: 3 mulligans consecutivos del mismo jugador → oponente roba +3.
- Mulligan paralelo: ambos sin Básicos en el primer intento → ambos rebarajan.
- Coin flip determinista (inyectar `CoinFlipper` fake).
- Exactamente 6 premios en cada jugador y deck restante = deck size - 7 - 6.
- Transición de `MatchStatus.SETUP` → `ACTIVE` queda persistida.
- **Cobertura ≥ 90%** del `MatchSetupService` (regla crítica de motor).

### Patrones GoF aplicados

- **Facade** — `MatchSetupService.run()` esconde shuffle + draw + mulligan + placement + premios + coin flip.
- **State** — transición `SETUP → ACTIVE` modelada en el enum `MatchState` (ya existente).
- **Strategy** — `CoinFlipper` y `DeckShuffler` (ya inyectables).

### Dependencias

- **Upstream**: ✅ todo cerrado. Usa `DeckShuffler`, `CoinFlipper`, `CardRegistry`, `MatchEventPublisher` (#218), persistence listener (#221), `MatchStatus.SETUP`.
- **Downstream (bloquea)**:
  - **F6 Ventana B** — `MB-02..12` (tablero) consume `MatchState` ya seteado.
  - **F7** — IT de "partida completa, mulligan múltiple" (línea 645) no pueden escribirse sin esto.

### Definition of Done

- Una vez que P2 hace join, el match pasa a `ACTIVE` automáticamente con: ambos jugadores con Activo + Banca, 6 premios cada uno, mano post-mulligan con ≥1 Básico, `currentPlayer` definido por coin flip, `turnNumber=1`, `currentPhase=DRAW`.
- `mvn clean verify` verde, JaCoCo ≥ 90% en `MatchSetupService`, ≥ 80% global.
- Snapshot post-setup persistido por listener de #221.
- Evento broadcasteado por #218; el FE recibe `MatchSetupCompletedEvent` y entra al tablero.

---

## Fase 6 — Rediseño Frontend (Overworld GBA) + Tablero jugable (deadline 2026-06-21)

**Objetivo**: el frontend se rehace bajo el **nuevo diseño** de la rama `frontend-design`: overworld estilo Pokémon FRLG en **Phaser 3** embebido en Angular, **toda la UI en DOM con estética GBA** (un único design system, ver [design-system.md](./design-system.md)), y el **tablero de partida jugable** sobre el WebSocket de Fase 5. Los 7 convergen.

> **Plan detallado y decomponible en issues**: [frontend-design-plan.md](./frontend-design-plan.md) (épicas, tareas `FD-xx`/`MB-xx`, dependencias, criterios de aceptación, asignación por frentes).
> La versión anterior de esta fase (tablero suelto con drag&drop) queda **reescrita** por este plan.

**Restricciones transversales obligatorias**: entrega en **10 días corridos** · **responsive** (mobile/tablet/desktop) · cada decisión de UI justificada contra las **10 heurísticas de Nielsen** · **optimización de recursos** + patrón de diseño por implementación.

### Estructura temporal

- **Ventana A** (≈ días 1-6): **3 devs** (Tronco, Mateo Pelado, Jero) → Fase 5 (WS) · **4 devs** (Marti, Juli, Bauti, Juan) → fundaciones + overworld + overlays + matchmaking hasta sala de espera.
- **Ventana B** (≈ días 7-10): los **7 convergen** → tablero jugable (sobre WS ya listo) + transversales (responsive, Nielsen, optimización, QA, integración).

### Restricciones de asignación

- **Tareas de Tiled (FD-06/07/08/09) van obligatoriamente a Juan y Bauti**, además de las otras tareas que cada uno toma. Acuerdo del equipo (2026-06-14).
- **Equidad por commit-count + complejidad**: los 4 de Ventana A reciben entre 4 y 6 tareas; los de Fase 5 se compensan en Ventana B con MB-* y transversales.

### Status — Ventana A (4 devs, frontend-design)

> Referencia completa de cada tarea en [frontend-design-plan.md §6](./frontend-design-plan.md#6-épicas-y-tareas-candidatas-a-issues). Tags: ⭐ Tiled · `[L/M/S]` tamaño.

#### Juan (yo) — Tiled Pewter/Centro + assets + matchmaking + input

| Estado | Issue | Tarea | Tag |
|---|---|---|---|
| ✅ | [#224](https://github.com/2026-P3-BE/tpi-pokemon-2w2-04/issues/224) | FD-05 Script `sharp` de recorte de sprites | M |
| ✅ | [#225](https://github.com/2026-P3-BE/tpi-pokemon-2w2-04/issues/225) | FD-06 Tilesets a `public/assets/tilesets/` | S |
| ⏳ | [#226](https://github.com/2026-P3-BE/tpi-pokemon-2w2-04/issues/226) | FD-07 Mapa Pewter City (Tiled) | ⭐ L |
| ⏳ | [#227](https://github.com/2026-P3-BE/tpi-pokemon-2w2-04/issues/227) | FD-08 Interior Centro Pokémon (Tiled) | ⭐ M |
| ⏳ | [#228](https://github.com/2026-P3-BE/tpi-pokemon-2w2-04/issues/228) | FD-04 Routing/shell overworld + abstracción de input (teclado + táctil) | M |
| ⏳ | [#229](https://github.com/2026-P3-BE/tpi-pokemon-2w2-04/issues/229) | FD-21 Matchmaking overlay (reusa `Match` domain de #123) | L |

#### Bauti — Phaser end-to-end + Tiled Gym

| Estado | Issue | Tarea | Tag |
|---|---|---|---|
| ⏳ | [#230](https://github.com/2026-P3-BE/tpi-pokemon-2w2-04/issues/230) | FD-01 Phaser 3 + `GameHostComponent` (Scale FIT, `runOutsideAngular`) | M |
| ⏳ | [#231](https://github.com/2026-P3-BE/tpi-pokemon-2w2-04/issues/231) | FD-09 Interior Gym = Trainer Fan Club (Tiled) | ⭐ M |
| ⏳ | [#232](https://github.com/2026-P3-BE/tpi-pokemon-2w2-04/issues/232) | FD-10 BootScene / preload (barra de carga + lazy load de assets) | S |
| ⏳ | [#233](https://github.com/2026-P3-BE/tpi-pokemon-2w2-04/issues/233) | FD-11 Tilemap + colisiones + overhead (culling) | M |
| ⏳ | [#234](https://github.com/2026-P3-BE/tpi-pokemon-2w2-04/issues/234) | FD-12 Player grid-based + animaciones + idle + cámara (State) | M |

#### Marti — Design system + overlays auth/catálogo

| Estado | Issue | Tarea | Tag |
|---|---|---|---|
| ⏳ | [#235](https://github.com/2026-P3-BE/tpi-pokemon-2w2-04/issues/235) | FD-02 Design system GBA (tokens, Google Fonts, caja/botón/chip/modal) | L |
| ⏳ | [#236](https://github.com/2026-P3-BE/tpi-pokemon-2w2-04/issues/236) | FD-17 Login overlay (restyle + reusa `AuthService`) | M |
| ⏳ | [#237](https://github.com/2026-P3-BE/tpi-pokemon-2w2-04/issues/237) | FD-18 Registro overlay (restyle) | S |
| ⏳ | [#238](https://github.com/2026-P3-BE/tpi-pokemon-2w2-04/issues/238) | FD-19 Pokédex overlay (3 pestañas + Virtual Scroll del catálogo) | L |
| ⏳ | [#239](https://github.com/2026-P3-BE/tpi-pokemon-2w2-04/issues/239) | FD-22 Componente iconos de tipo | S |

#### Juli — GameBridge + NPCs + diálogo + deck builder restyle

| Estado | Issue | Tarea | Tag |
|---|---|---|---|
| ✅ | [#240](https://github.com/2026-P3-BE/tpi-pokemon-2w2-04/issues/240) | FD-03 `GameBridge` (Observer/signals: openDialog, openPokedex, requestTeleport, unlockPokedex, inputEnabled) | M |
| ✅ | [#241](https://github.com/2026-P3-BE/tpi-pokemon-2w2-04/issues/241) | FD-13 NPCs (profesor, enfermera, mesa) + rutinas + interacción (Strategy + Object Pool) | M |
| ✅ | [#242](https://github.com/2026-P3-BE/tpi-pokemon-2w2-04/issues/242) | FD-16 Componente diálogo NPC GBA (typewriter + blip + `ESPACIO ▸`) | M |
| ⏳ | [#243](https://github.com/2026-P3-BE/tpi-pokemon-2w2-04/issues/243) | FD-20 Deck builder restyle (consume su `DeckValidator` RF-04, Command para deshacer) | L |

#### Compartido Ventana A

| Estado | Issue | Tarea | Asignado |
|---|---|---|---|
| ⏳ | [#245](https://github.com/2026-P3-BE/tpi-pokemon-2w2-04/issues/245) | MB-01 Layout estático del tablero (con mocks, adelanto para Ventana B) | Bauti + Juan |
| ⏳ | [#244](https://github.com/2026-P3-BE/tpi-pokemon-2w2-04/issues/244) | FD-14 Puertas/triggers + teleport entre Pewter/Centro/Gym | Juan + Bauti |

### Status — Ventana B (los 7 convergen)

#### Épica 5 — Tablero jugable (`MB-02..12`) sobre WS de Fase 5

| Estado | Tarea | Asignado |
|---|---|---|
| ⏳ | MB-02 Render del estado en vivo (consume stream WS, Observer) | Bauti |
| ⏳ | MB-03 Mano + drag&drop (Angular CDK) + tap (alternativa táctil) | Marti |
| ✅ | MB-04 Highlights de targets válidos | Juan |
| ⏳ | MB-05 Panel de acciones contextual | Juli |
| ⏳ | MB-06 Envío de `PlayerAction` por WS + manejo de `ACTION_REJECTED` (Command) | Jero |
| ⏳ | MB-07 Log de acciones + toasts | Mateo Pelado |
| ✅ | [#316](https://github.com/2026-P3-BE/tpi-pokemon-2w2-04/issues/316) MB-08 Condiciones especiales (badges/rotación) | Juan |
| ⏳ | MB-09 Premios face-down + reveal | Marti |
| ⏳ | MB-10 Modal de selección de target (Entrenadores) | Juli |
| ⏳ | MB-11 Pantalla de fin de partida | Tronco |
| ⏳ | MB-12 UI de reconexión | Jero |

#### Épica 6 — Transversales

| Estado | Tarea | Asignado |
|---|---|---|
| ✅ | FD-RESP Auditoría responsive (mobile/tablet/desktop, targets ≥44px) | Bauti + Marti |
| ⏳ | FD-NIELSEN Pasada de 10 heurísticas H1-H10 (correcciones) | Juli + Juan |
| ⏳ | FD-PERF Optimización (atlases, pooling, virtual scroll, lazy load, bundle) | Tronco + Juli |
| ⏳ | FD-QA Tests unit overlays + diálogo + Playwright E2E del flujo overworld→tablero | Mateo Pelado + Marti |
| ⏳ | FD-INT Integración WS ↔ matchmaking ↔ tablero (handoff sala→tablero) | Jero + Bauti |

### Equidad estimada (Fase 5 + Fase 6)

| Dev | Carga | Tiled | Notas |
|---|---|---|---|
| Juan | 6 V-A + 2 MB + 1 transversal | ✅ 2 maps + tilesets + sharp | Alta complejidad |
| Bauti | 5 V-A + 1 shared + 1 MB + 2 transversales | ✅ 1 map | Dueño Phaser end-to-end |
| Marti | 5 V-A + 2 MB + 1 transversal | — | Dueña DS (cimiento L) |
| Juli | 4 V-A + 2 MB + 1 transversal | — | GameBridge + diálogo + restyle + perf |
| Tronco | 3 F5 BE + 1 MB + 1 transversal | — | Persistence + reconexión + IT + perf |
| Mateo Pelado | 2 F5 BE + 1 F5 FE + 1 MB + 1 transversal | — | Publisher + perspectiva + FE WS + QA |
| Jero | 3 F5 BE + 1 F5 FE + 2 MB + 1 transversal | — | Infra WS + FE MatchState + integración |

### Orden y dependencias

**Prerrequisitos:**

- **Fase 5 (WS)** habilita el tablero en vivo (`MB-02`+). El `WebSocketService`/`MatchStateService` los entrega Fase 5.
- **Layout estático del tablero (`MB-01`)** puede arrancar con datos mock en Ventana A, sin esperar a F5.
- **Fase 3 (deck builder) y Fase 4 (matchmaking)** existentes se **re-estilizan** a GBA y se reusan (la capa core/services se conserva).

**Orden interno:**

```
Ventana A (4 devs)                                Ventana B (los 7)
─────────────────────────                         ────────────────────────────
FD-02 (Marti) ─────────────► overlays (Marti/Juli)
FD-01 (Bauti) ─► FD-03 (Juli) ─► FD-16 (Juli) ─► FD-13 (Juli)
FD-05 (Juan) ─► FD-06 (Juan) ─► FD-07 (Juan) ─► FD-08 (Juan)
                              └► FD-09 (Bauti)
                                                  ► FD-10 ─► FD-11 ─► FD-12 (Bauti) ─► FD-14
FD-04 (Juan) ──────────────────────────────────┐
MB-01 mock (Bauti + Juan) ─────────────────────┤
Fase 5 (Tronco/Pelado/Jero) ──► WS listo ──────┴─► MB-02..12 ─► FD-INT ─► FD-QA
```

### Definition of Done

- El usuario entra al overworld (Pewter City), camina, habla con el profesor (desbloquea la Pokédex), arma un mazo con la enfermera del Centro, entra al Gym (con ≥1 mazo) y crea/se une a una partida.
- El **tablero jugable** consume el estado por WS y permite jugar una partida de inicio a fin; las acciones van por WS y los errores (`ACTION_REJECTED`) se muestran sin stacktrace.
- Toda la UI sigue el **design system GBA** ([design-system.md](./design-system.md)); ningún recuadro de interfaz dibujado en canvas.
- **Responsive** verificado en mobile/tablet/desktop; cada pantalla revisada contra las 10 heurísticas de Nielsen; optimización aplicada (atlases, pooling, lazy load, virtual scroll).

---

## Fase 7 — Testing + cobertura + documentación (deadline 2026-06-23 = code freeze)

**Objetivo**: cumplir todos los requerimientos de testing y entregar la documentación final.

> Las issues se crean al cerrar Fase 6. Mucho de esto puede hacerse en paralelo con Fase 6.

### Status (preliminar)

| Estado | Tarea | Asignado |
|---|---|---|
| ⏳ | Int tests BE: partida completa, mulligan múltiple, evolución, KO, victoria | Mateo Pelado + Juli/Juan |
| ⏳ | Subir cobertura FE a ≥ 70% | Mateo Pelado + Marti/Bauti |
| ⏳ | E2E (Cypress/Playwright): crear mazo → unirse → 1 turno | Mateo Pelado |
| ⏳ | Swagger/OpenAPI completo (descripciones, ejemplos, response schemas) | Jero |
| ⏳ | README.md con instalación, ejecución local, stack, diagrama | Tronco |
| ⏳ | `V999__seed_xy1_cards.sql` (esquema + seed data) | Jero |
| ⏳ | `docs/deployment.md` | Mateo Pelado + Tronco |
| ⏳ | Reporte JaCoCo final + screenshot | Mateo Pelado |
| ⏳ | `docs/architecture.md` — decisiones de diseño justificadas (revisión final) | Tronco |
| ⏳ | **Code freeze** | Tronco |

### Orden y dependencias

**Prerrequisitos:**

- **Fases 0-6 completas o casi completas.**
- Los int tests del BE y el E2E pueden arrancarse en paralelo a Fase 6 con la parte ya estable.

**Orden interno:**

```
F6 quasi-done
   │
   ├─► Int tests BE (paralelo) ───┐
   ├─► E2E (paralelo) ─────────────┤
   ├─► Coverage FE ≥70% ───────────┼─► Reporte JaCoCo final ─► Code freeze
   ├─► OpenAPI completo ───────────┤
   ├─► Seed SQL ───────────────────┤
   ├─► README + diagrama ──────────┤
   └─► deployment.md ──────────────┘
```

### Definition of Done

- Cobertura backend ≥ 80% global / ≥ 90% en componentes críticos (validado por CI).
- Cobertura frontend ≥ 70%.
- 1 E2E pasa contra el sistema completo levantado.
- Swagger es navegable y sirve como contrato vivo.
- Un dev externo al equipo puede clonar el repo y levantar el sistema solo con el README.
- **Branch `main` etiquetada con `v1.0`** a las 2026-06-23 23:59.

---

## Tech-debt — Limpieza PMD 7.17 (bump `maven-pmd-plugin` 3.28)

**Objetivo**: dejar el código con **0 violaciones** bajo PMD 7.17.0 para reabrir el bump de `maven-pmd-plugin` 3.21.0 → 3.28.0, que Dependabot había cerrado (#176) por romper el CI con reglas más estrictas.

> Tech-debt transversal (no pertenece a una fase). La cadena es `#176` (bump bloqueado) ← `#186` (42 violaciones mecánicas/medias) ← `#199` (4 violaciones arquitectónicas que destapó la verificación de #186).

### Status

| Estado | Issue | Tarea | Asignado |
|---|---|---|---|
| ✅ | [#186](https://github.com/2026-P3-BE/tpi-pokemon-2w2-04/issues/186) | Resolver las 42 violaciones mecánicas/medias de PMD 7.17 (serialVersionUID, @FunctionalInterface, renames, suppressions justificados) | Juli |
| ✅ | [#199](https://github.com/2026-P3-BE/tpi-pokemon-2w2-04/issues/199) | Resolver las 4 violaciones arquitectónicas (GodClass en `DefaultRuleValidator`; ExcessiveImports en `DeckController`/`DefaultGameEngine`; CouplingBetweenObjects en `DefaultGameEngine`) | Juli |
| ✅ | [#176](https://github.com/2026-P3-BE/tpi-pokemon-2w2-04/issues/176) | Reabrir el bump `maven-pmd-plugin` 3.21.0 → 3.28.0 (PMD 7.17.0) — mergeado tras #186 y #199 | Dependabot |

### Orden y dependencias

```
#186 (42 mecánicas/medias) ─► #199 (4 arquitectónicas) ─► #176 (reabrir bump 3.28)
```

- **#186** se hace primero (limpieza masiva de quick wins + medias con criterio).
- **#199** surge de verificar #186 con PMD 7.17: quedaban 4 violaciones arquitectónicas pre-existentes (refactors, no mecánicas) → se separaron.
- **#176** (reabrir el bump) queda desbloqueada recién cuando **ambas** estén mergeadas a `develop` y `./mvnw pmd:check` con plugin 3.28.0 dé 0 violaciones.

### Definition of Done

- `./mvnw pmd:check` con `maven-pmd-plugin` 3.28.0 (PMD 7.17.0) → **0 violaciones**.
- `mvn clean verify` verde (tests + JaCoCo ≥ 90% en `RuleValidator`/`DamageCalculator`).
- Bump a 3.28.0 reabierto y mergeado (#176).
- Cambios al Game Engine con approve de ≥ 1 dev distinto al autor (RNF-04).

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

## Hitos y fechas

> **Entrega final: 2026-07-04.** El equipo cierra desarrollo el **2026-06-23** (code freeze) y deja la última semana para correcciones.

| Hito | Fecha objetivo | Milestone | Responsable |
|---|---|---|---|
| Fase 0 completa (setup + CI + branch protection) | 2026-05-28 | M0 — Setup | Tronco |
| Fase 1 — Dominio + caché xy1 | 2026-06-07 | M1 — Dominio + xy1 | Jero |
| Fase 2 — Game Engine core con cobertura ≥ 90% | 2026-06-14 | M2 — Game Engine core | Todos (full-stack, equitativo) |
| Fase 3 — Deck Builder | 2026-06-14 | M3 — Deck Builder + Matchmaking | Todos (full-stack, equitativo) |
| Fase 4 — Persistencia + matchmaking | 2026-06-18 | M3 — Deck Builder + Matchmaking | Jero |
| Fase 5 — WebSockets sincronizando | 2026-06-20 | M4 — Realtime + Tablero | Jero + Bauti |
| Fase 6 — Tablero jugable end-to-end | 2026-06-21 | M4 — Realtime + Tablero | Bauti |
| Fase 7 — Testing + documentación final | 2026-06-23 | M5 — Code Freeze | Mateo Pelado + todos |
| **Code freeze** | **2026-06-23** | M5 — Code Freeze | Tronco |
| Buffer correcciones y demo | 2026-06-24 → 2026-07-03 | — | Todos |
| **Entrega final** | **2026-07-04** | — | Todos |

**Reuniones sugeridas**:

- **Daily de 15 min** (sincrónica o asincrónica en Discord/Slack).
- **Demo + retro cada viernes** (30 min).
- **Pair / mob programming** del Game Engine 2x por semana.
