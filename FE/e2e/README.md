# E2E — Deck builder (#73) + Matchmaking (#129)

End-to-end tests con **Playwright** sobre el **sistema completo levantado**
(Angular + API Spring Boot + PostgreSQL + catálogo xy1) — cierran las Fases
3 y 4.

## Qué cubren

- `deck-builder.spec.ts` (#73, Fase 3)
  - **happy**: login → `/decks` → nuevo mazo → agregar cartas (56 Energía Básica
    + 4 Pokémon Básico = 60 legales) → validación en vivo OK → guardar → el mazo
    aparece en `/decks`.
  - **negativo**: mazo incompleto → botón **Guardar** deshabilitado + violación
    `SIZE_60` (RF-04) visible.

- `matchmaking.spec.ts` (FD-21, #229)
  - **happy overworld matchmaking**: P1 y P2 corren en `BrowserContext`
    aislados (mismo browser, distintos storage). Ambos abren
    `/overworld/matchmaking`. P1 crea desde la tab CREATE y queda en la
    sub-vista WAITING. P2 ve la mesa en BROWSE, hace UNIRSE y elige su mazo.
    P1 detecta `SETUP` (navega a `/match/{id}` cuando el polling lo agarra).
  - **surrender**: P2 se rinde vía API y el `endReason` queda como `SURRENDER`
    con `state=FINISHED`.

## Cómo correrlo

```bash
cd FE
npm run e2e          # levanta el stack + ng serve + corre los specs
npm run e2e:ui       # modo interactivo (Playwright UI)
npm run e2e:stack:down   # baja Postgres + API que el setup haya levantado
```

`npm run e2e` es **autocontenido**: el `globalSetup` (`e2e/scripts/stack-up.sh`)
levanta Postgres (podman/docker), la API (`mvnw spring-boot:run`) e importa el
catálogo `xy1` — todo **idempotente**, así que si ya tenés el stack arriba lo
reusa. El dev server (`ng serve` :4200) lo administra Playwright (`webServer`).

El stack queda **arriba** al terminar (re-runs rápidos); bajalo con
`npm run e2e:stack:down`.

## Requisitos

- Node (el del proyecto) y dependencias (`npm ci`).
- Navegador de Playwright: `npx playwright install chromium`.
- `podman` o `docker` para el Postgres efímero. Sin ninguno, el script asume un
  Postgres externo en `localhost:5432`.

## Auth en los tests

Los specs no manejan el formulario de login (eso es #141/#142): registran un
usuario único vía API e inyectan el JWT en `localStorage` (`pkm_auth_token`)
antes de cargar la app — ver `e2e/support/auth.ts`. El login por UI es
precondición del flujo, no el objeto de prueba acá.

## Selectores

La UI ya expone `data-testid` estables (login, `deck-name`, `save`, `valid-badge`,
`total-counter`, `add-{cardId}`, …) y el panel de validación marca cada regla con
`data-rule="SIZE_60|MAX_COPIES_PER_NAME|MIN_ONE_BASIC"`. Este PR agregó los pocos
que faltaban: `card-search-name`, `card-search-type` y `deck-name-{id}`.
