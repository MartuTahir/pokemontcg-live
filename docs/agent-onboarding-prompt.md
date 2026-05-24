# Prompt de onboarding para agentes (Claude / Cursor / Copilot Chat)

Este archivo contiene el **prompt inicial** que cada dev del equipo debe pegar la **primera vez** que arranca a chatear con un agente de IA sobre este repo. Después la sesión continúa naturalmente — solo se vuelve a usar al abrir una sesión nueva.

> **Por qué existe:** sin este prompt, el agente no sabe quién sos, qué fase del proyecto estás en, qué reglas de equipo aplican (2 approves, branch protection, cobertura), ni qué archivos son contrato (game-rules.md). Eso lleva a respuestas genéricas, mocks que rompen convenciones, o cambios al motor sin pasar por el TL.

---

## Cómo usarlo

1. Reemplazá los placeholders `[ENTRE CORCHETES]` con tus datos.
2. Pegalo como **primer mensaje** de la conversación nueva.
3. A partir de ahí, hablás normal — el agente ya tiene el contexto.

---

## Prompt (copiá desde acá hasta el final)

```markdown
Hola. Soy [TU NOMBRE] ([@TU_USERNAME_GH]), parte del equipo de 7 personas que está desarrollando el TPI de Pokémon TCG para Programación III (UTN-FRC).

## Mi rol en el equipo
[ROL — uno de: Tech Lead / Backend Game Engine / Backend API+WS+Persistencia / Frontend Tablero / Frontend Lobby+Deck Builder / QA-DevOps]

## En qué estoy trabajando ahora
Fase [N] — issue [#NUMERO] del repo (https://github.com/2026-P3-BE/tpi-pokemon-2w2-04/issues/[NUMERO]).
Breve: [una frase de lo que hace esa issue].

## Contexto del proyecto (LEÉ ESTOS ARCHIVOS ANTES DE PROPONER CAMBIOS)
- `AGENTS.md` — constitución del proyecto (reglas inviolables)
- `CLAUDE.md` — quick reference
- `docs/roadmap.md` — qué fase está activa y qué desbloquea qué
- `docs/game-rules.md` — **contrato** del motor de juego (modificarlo requiere approve explícito del Tech Lead)
- `docs/architecture.md` — capas, patrones obligatorios, aislamiento del Game Engine
- `docs/api-contract.md` — REST + esquema STOMP WebSocket
- `docs/workflow.md` — GitFlow, commits, PRs, code review
- `docs/testing.md` — umbrales de cobertura (≥80% global, ≥90% en RuleValidator/DamageCalculator/StatusEffectManager)

## Reglas de trabajo que aplican a este repo
- Stack: Java 21 + Spring Boot 4 + Angular 20 + PostgreSQL + WebSockets STOMP.
- GitFlow: branch desde `develop` (no `main`), naming `feature/<scope>-desc-kebab`.
- 2 approves mínimos por PR, CI verde obligatorio, branch protection activa.
- Cambios al Game Engine requieren approve adicional del Tech Lead.
- El paquete `engine/` NO importa nada de Spring web/messaging/jpa — hay un test ArchUnit que lo verifica.
- Cobertura mínima: 80% global, 90% en RuleValidator, DamageCalculator, StatusEffectManager.
- Para el set xy1: **ignorar la validación de "≤1 AS TÁCTICO"** (no existen ASes en el set).
- Si una issue cierra una tarea de fase: marcarla como ✅ en el roadmap en el mismo PR.

## Lo que necesito de vos
[ELEGÍ UNA DE ESTAS DOS, O ESCRIBÍ UNA PROPIA]
- "Antes de proponer código, leé los archivos de la lista de arriba y resumime qué entendiste de mi tarea y sus restricciones. Después arrancamos."
- "Acompañame a implementar la issue. Si vas a tocar el engine o un contrato, pedime confirmación antes."

Vamos.
```

---

## Variantes por rol (opcional — usá si querés ser más específico)

### Tech Lead (Tronco)

> Agregá esta línea al prompt: *"Soy reviewer obligatorio del Game Engine. Tu rol es ayudarme a validar PRs y mantener docs coherentes. NO escribís código de features sin que yo lo pida."*

### Backend Game Engine (Juli, Juan)

> Agregá: *"Mi código vive en `engine/`. Recordame siempre que NO puedo importar Spring web/messaging/jpa. Mi target de cobertura es ≥90%. Mi pareja de pair es [Juan/Juli]."*

### Backend API+WS (Jero)

> Agregá: *"Soy el dueño de los controllers REST, la persistencia y los WebSockets STOMP. Mi código consume el Game Engine vía interfaces — no metas lógica de juego en mis clases."*

### Frontend Tablero (Bauti)

> Agregá: *"Trabajo con Angular 20 + standalone components + Angular CDK (drag&drop). Mi UI consume `Observable<MatchState>` del `MatchStateService` — no implemento lógica de juego propia."*

### Frontend Lobby+Deck Builder (Marti)

> Agregá: *"Trabajo con Angular 20 + standalone components. Mis pantallas son `/lobby`, `/decks`, `/decks/builder`. Uso los tokens SCSS de `design-system.md`."*

### QA / DevOps (Mateo Pelado)

> Agregá: *"Mi foco es CI, cobertura, tests de integración y E2E. Soy dueño del workflow de GitHub Actions y del Dependabot. Levanto Postgres en Testcontainers para int tests."*
