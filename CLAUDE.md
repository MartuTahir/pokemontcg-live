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

## Diseño y frontend — consulta obligatoria antes de tocar UI

Cualquier tarea que implique **diseñar pantallas, componentes, copies o flujos** (nuevo overlay, nueva ruta, nuevo componente DOM, restyle, copy de UI, mensaje de error visible al jugador, diálogo de NPC, etc.) **DEBE** arrancar leyendo estos documentos para garantizar consistencia con lo ya construido:

- [docs/design-system.md](./docs/design-system.md) — paleta, tipografías, superficies, componentes GBA reusables (`<gba-modal>`, `<gba-button>`, `<gba-dpad>`, `<gba-dialog>`), spacing, layout responsive, heurísticas de Nielsen aplicadas, accesibilidad y **tono de voz** de todos los copies in-game.
- [docs/frontend-design-plan.md](./docs/frontend-design-plan.md) — plan FD completo (FD-01..FD-22 + MB-* + transversales), dependencias entre piezas, ventanas A/B, notas de implementación de las FDs ya cerradas (que actúan de guía para las siguientes).
- [docs/frontend-assets-spec.md](./docs/frontend-assets-spec.md) — specs de sprites, tilesets y assets del overworld.
- [docs/product.md](./docs/product.md) y [docs/game-rules.md](./docs/game-rules.md) — qué hace el producto y las reglas del juego que la UI representa.

Reglas derivadas:

- **Cero HEX literales en SCSS**. Todo color se consume vía `var(--token)` del design system.
- **Reusar componentes `ui-gba/*` antes de crear uno nuevo**. Si falta uno, proponerlo como pieza del design system, no como one-off de la feature.
- **Todo copy visible al jugador se rige por el tono de voz** documentado en `design-system.md` (sección "Tono de voz"). Pasarle el checklist de 5 reglas rápidas antes de commitear.
- **Antes de proponer una FD nueva o reabrir una existente**, revisar el plan para no duplicar trabajo ni romper dependencias.
