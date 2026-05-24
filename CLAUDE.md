# CLAUDE.md

This project uses [AGENTS.md](./AGENTS.md) as the canonical source of rules and conventions for **all** AI agents (Claude Code, Cursor, Codex, OpenCode, Copilot, Gemini CLI, Windsurf).

**Read [AGENTS.md](./AGENTS.md) before doing anything.**

## Quick reference

- Producto: **Pokémon TCG** (TPI Programación III, UTN-FRC) — 2 jugadores en tiempo real.
- Stack: **Java 21 + Spring Boot 3.x** (backend) / **Angular 21+** (frontend) / **PostgreSQL** / **WebSockets**.
- Reglas: **single source of truth = [docs/game-rules.md](./docs/game-rules.md)**. Espejo destilado del XY1 Rulebook + RF-01 a RF-07 del TPI.
- Set obligatorio: `xy1` (XY Unlimited, 146 cartas) desde **pokemontcg.io v2** con caché local.
- Backend es la **única fuente de verdad** del juego. Frontend solo presenta.
- Game Engine **aislado del transporte** (REST/WebSocket). Aplicar State, Strategy, Chain of Responsibility, Observer, Repository, Facade.
- Cobertura mínima: **80% global, 90% en RuleValidator / DamageCalculator / StatusEffectManager**.
- Workflow: **GitFlow** con 2 approves por PR. Equipo de **7 devs**.
- Quality gates antes de commit: `mvn clean verify` + `ng lint` + `ng test` + JaCoCo verde.

## Onboarding al chatear con un agente

**Primera vez que abrís una sesión nueva** (Claude / Cursor / Copilot Chat): pegá el prompt de [docs/agent-onboarding-prompt.md](./docs/agent-onboarding-prompt.md) reemplazando tu nombre, rol e issue actual. Después seguís la conversación normal.
