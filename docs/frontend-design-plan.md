# Plan de Implementación — Frontend Design (Overworld GBA + UI TCG + Tablero)

> Documento de planificación para la rama `frontend-design`.
> Traduce la spec [frontend-assets-spec.md](./frontend-assets-spec.md) en un plan ejecutable y **decomponible en issues**.
> Basado en el contrato real del backend (`docs/api-contract.md`) y el estado actual del FE.
>
> **Restricciones transversales (obligatorias, ver sección 2):** entrega en **10 días corridos**,
> **responsive**, **10 heurísticas de Nielsen** como base de cada decisión de diseño,
> **optimización de recursos** y **mejores patrones de diseño** por implementación.
>
> **Estado:** planificación cerrada. NADA está implementado todavía.

---

## 0. Contexto verificado (lo que HAY hoy)

**Backend (`BE/`, Spring Boot + JWT):**
- REST bajo `/api/v1` (JWT): `auth`, `cards` (paginado), `decks` (CRUD + validate), `matches` (create/open/join/state/log/surrender).
- **WebSocket/STOMP NO implementado** → lo construye **Fase 5** (otro grupo, en paralelo). Hay Observer en el engine (`MatchEventPublisher`) listo para enchufar transporte.
- **Sin ownership de cartas:** `/cards` = catálogo global; `/decks` = mazos del usuario.
- Import real: `POST /api/v1/admin/cards/import?set=xy1`.

**Frontend (`FE/`, Angular 21.2.17 standalone + signals · TS 5.9.2 · `@angular/build`/esbuild):**
- Capa core funcionando y testeada (SE CONSERVA): OpenAPI client, `AuthService` (signals), interceptor JWT, `authGuard`, services (`card`/`deck`/`match`), validación RF-04 (`deck-draft.ts`), modelos.
- UI actual Angular plano (sin GBA): login, register, deck builder, `match/:id/waiting` (polling).
- **Phaser NO instalado.** Assets crudos ya en `FE/public/assets/`; `public/assets/maps/` vacío (tilemaps `.json` van ahí); sub-sheets recortados aún no existen (solo `*_full.png`). Mapas de referencia en `FE/reference/maps/`.

---

## 1. Decisiones tomadas

### 1.1 Arquitectura y alcance

| # | Decisión | Resolución |
|---|----------|-----------|
| D1 | Overworld ↔ Angular actual | El overworld **reemplaza la capa visual/UX** completa. |
| D2 | Alcance | **Toda la spec** + **tablero de partida jugable** (ver D6'), decomponible en issues. |
| D3 | UI compleja | **Opción A pura.** Phaser solo el mundo; **TODA la UI** (diálogos incluidos) es **DOM Angular** con el **único** design system sección 10. → Es además la heurística **H4 (consistencia)** llevada a la arquitectura: una sola fuente de estilo. |
| D4 | Capa core | **Se conserva intacta.** La UI consume los services existentes. |
| D5 | Assets | Pipeline de recorte + tilemaps planificados (Épica 1). |
| D6' | Match en vivo | **DENTRO de alcance** (reemplaza la D6 anterior). El **tablero jugable** consume el WS de Fase 5 y se construye en la **Ventana B** (sección 2.1), cuando el WS ya existe y los 7 convergen. |

### 1.2 Técnicas

| # | Tema | Resolución | Porqué |
|---|------|-----------|--------|
| T1 | Phaser | **Phaser 3** (última estable) | Sin peerDeps; compatible Angular 21/TS 5.9/esbuild; ecosistema maduro; lazy load por su peso. |
| T2 | Movimiento | **Grid-based** (16px) | Fiel a FRLG; simplifica colisiones/triggers/diálogos. |
| T3 | Montaje Phaser↔Angular | `GameHostComponent` + `ngZone.runOutsideAngular` + `destroy(true)` en `ngOnDestroy` | Performance (el loop 60fps no dispara CD de Angular) + limpieza de memoria. |
| T4 | Tipografía | **Silkscreen + VT323 + Outfit** (Google Fonts) | UI es DOM → las bitmap fonts de Phaser no aplican. |
| T5 | Recorte de sprites | **Script Node `sharp`** versionado | Reproducible, auditable, regenerable. |

### 1.3 Diseño del mundo y flujo (resumen — detalle en sección 5)

Mundo = **Pewter City**. Hotkey **(P)** → Pokédex (Perfil / Card Storage = catálogo / Mis Mazos = ver). **Profesor** entrega la Pokédex (gate de sesión). **Enfermera** (Centro Pokémon) → deck builder. **Gym** (interior Trainer Fan Club) → matchmaking: mesa con NPC = buscar, mesa vacía = crear; **puerta bloqueada si `GET /decks` == 0**. Sala de espera → **tablero jugable** (Ventana B, sobre WS).

> **Museo (FD-07, spillover Ventana B / Fase 7):** se reserva el edificio del Museo de Pewter como **sala de estadísticas e historial del jugador**. Contenido propuesto (sujeto a alcance al implementarse):
> - **Historial de partidas**: lista de partidas jugadas con resultado / turnos / oponente + detalle por partida.
> - **Estadísticas agregadas**:
>   - Mazo más utilizado (por cantidad de partidas).
>   - Mazo con más victorias (absoluto + win-rate).
>   - Carta favorita (carta más jugada en mano / más activada en tablero).
>   - Partida con mejores estadísticas (mejor score, menor cantidad de turnos para ganar, etc. — criterio a definir).
>
> Marker `museo_door` ya colocado en `pewter_city.json` para no tener que retocar el mapa cuando se implemente la feature. Backend (queries de agregación sobre partidas terminadas) es no-MVP; queda como issue futura. Posible alcance modular: primero el historial puro, después las stats agregadas como segunda iteración.

> **Carteles legibles (markers pre-colocados, consume FD-16 / futuro):** la capa de objetos de `pewter_city.json` incluye markers de **cartel** para una futura feature de "leer cartel" — al interactuar (`E`, igual que los NPCs de FD-13) se abre el diálogo GBA (**FD-16**) con texto in-world (tutorial / sabor / señalización, **H10**). Se dejan pre-colocados para no retocar el mapa al implementarse, mismo criterio que `museo_door`:
> - `cartel_spawn` — tile `(18, 27)`, cerca del spawn del player (cartel de bienvenida / onboarding).
> - `cartel_caidos` — tile `(27, 22)`.
> - `cartel_museo` — tile `(12, 7)`, frente al Museo (complementa la feature del Museo de arriba).
>
> El texto de cada cartel queda **a definir** al implementar FD-16. Hoy son solo puntos de interés sin lógica asociada (el render del player #234 los ignora).

---

## 2. Restricciones transversales (las 4, obligatorias)

### 2.1 Entrega en 10 días corridos — capacidad y timeline

**Capacidad:** 7 devs. **3** → Fase 5 (WebSocket). **4** → frontend-design (este plan). En **Fase 6 los 7 convergen** a terminar este plan + el tablero.

**Estructura temporal (10 días corridos ≈ 7-8 efectivos):**

```
VENTANA A (≈ días 1-6)              VENTANA B / Fase 6 (≈ días 7-10)
─────────────────────────          ─────────────────────────────────
3 devs → Fase 5 (WS BE+FE)         LOS 7 convergen:
4 devs → frontend-design:           - terminar overlays/escenas pendientes
  • Fundaciones (Phaser, DS, bridge) - TABLERO JUGABLE sobre el WS ya listo
  • Assets (sprites, mapas)          - integración WS ↔ matchmaking ↔ tablero
  • Overworld + overlays + matchmaking - pulido, QA, responsive, accesibilidad
  (hasta sala de espera)
```

**Por qué el tablero cae en Ventana B:** depende del WS (Fase 5). Cuando el WS está listo (fin de Ventana A) y los 7 están disponibles, es el momento natural para construirlo. **Es el punto de convergencia del proyecto.**

**Criterio MVP vs spillover** (cada tarea está etiquetada `[A]` Ventana A o `[B]` Ventana B en la sección 6):
- **MVP imprescindible (Ventana A):** entrar al mundo, caminar, hablar con profesor, abrir Pokédex, armar mazo (enfermera), entrar al Gym, crear/unir partida hasta la sala de espera.
- **Convergencia (Ventana B):** tablero jugable + integración WS + pulido transversal.

**Equidad (acordada):** las tareas **fundacionales** (FD-01/02/03) pesan más que el commit-count que generan → se **distribuyen entre los 4** y se reconocen como complejidad alta, no se concentran en una persona.

### 2.2 Responsive

**Regla:** la app funciona en mobile, tablet y desktop. Dos mundos, dos estrategias:

| Capa | Estrategia responsive |
|---|---|
| **Phaser (canvas)** | **Scale Manager** en modo `FIT` + `autoCenter`. Resolución lógica base fija (estilo GBA, ej. 240×160 o 320×240) que **escala al viewport** manteniendo aspect ratio (letterbox en los bordes). `pixelArt: true` se mantiene; se acepta escalado no-entero antes que romper el layout. Re-`scale.refresh()` en `resize`. |
| **UI DOM (overlays)** | CSS responsive sobre el design system: `clamp()`/`max-width`/`min()` en cajas, **CSS Grid `auto-fill`** para catálogos y listas, el diálogo ya es `width: calc(100% - 28px); max-width: 560px` (responsive nativo). Breakpoints mobile/tablet/desktop. **Targets táctiles ≥ 44px** (H7). |
| **Input** | Abstracción de input (patrón **Strategy** — FD-04 / #228): **teclado** (`KeyboardInputStrategy`, WASD + E + P + ESC) y **táctil** (`TouchInputStrategy` alimentado por `<gba-dpad>` + 3 `<gba-button>` A/P/ESC). Contrato: `isDown` (sostenido), `justPressed` (edge polling), `presses$` (push event-driven para consumers DOM), `update()` (snapshot end-of-frame), `destroy()`. Detección de plataforma con `matchMedia('(hover:none) and (pointer:coarse)')` + override por `localStorage`. |

> Tarea transversal `FD-RESP` (sección 6) audita responsive en las 3 familias de pantalla.

### 2.3 Heurísticas de Nielsen — base de cada decisión de diseño

Cada decisión de UI se justifica contra estas 10. Las tareas referencian los IDs `H1..H10`.

| ID | Heurística | Cómo se aplica en este proyecto |
|----|-----------|--------------------------------|
| **H1** | Visibilidad del estado del sistema | Barra de carga en `BootScene`; indicador de turno y fase en el tablero; banner de (re)conexión WS; contador de cartas vivo en el deck builder; `ESPACIO ▸` parpadeante; toasts de eventos. |
| **H2** | Correspondencia con el mundo real | Metáforas Pokémon (Pokédex, PC/box, Centro Pokémon, enfermera, profesor, Gym); lenguaje de dominio en español; términos de carta fieles al TCG. |
| **H3** | Control y libertad del usuario | `ESC` cierra diálogos/modales; cancelar acciones; quitar carta del mazo; botón "Ir al Centro" como salida; rendirse; navegación atrás. |
| **H4** | Consistencia y estándares | **Un único design system** (sección 10) → es la arquitectura D3. Patrones de botón/modal/chip idénticos en todas las pantallas; convenciones GBA. |
| **H5** | Prevención de errores | Validación RF-04 viva (impide guardar mazo inválido); gate del Gym (no entrás sin mazo); confirmación en destructivo (borrar mazo, rendirse); **deshabilitar** acciones inválidas en vez de permitir y luego errar. |
| **H6** | Reconocer antes que recordar | Imágenes de carta + iconos de tipo; acciones como botones contextuales; **highlights de targets válidos** en el tablero; mano visible; nunca pedir IDs de memoria. |
| **H7** | Flexibilidad y eficiencia | Atajos (`P`, espacio/enter, `ESC`); **drag&drop + click** como alternativas; teleport directo; targets táctiles para mobile. |
| **H8** | Estética y diseño minimalista | Minimalismo GBA; solo info relevante por pantalla; **divulgación progresiva** (resumen → detalle); sin clutter. |
| **H9** | Ayudar a reconocer/diagnosticar/recuperar de errores | Mensajes claros (mostrar `reason` de `ACTION_REJECTED`, listar violaciones de mazo, **nunca stacktraces** — usar el shape de error del api-contract); guía ("Necesitás un mazo. Andá al Centro Pokémon."). |
| **H10** | Ayuda y documentación | Diálogos de NPC como tutorial in-world; onboarding del profesor explica el flujo; hints contextuales. |

### 2.4 Optimización de recursos + mejores patrones

**Optimización (consumo mínimo):**
- **Assets:** texture atlases (empacar sprites); reusar la imagen de tileset entre capas; **cargar solo** los mapas/sprites de la escena activa y **descargar al salir** (`scene` lifecycle); comprimir PNGs; `game` feature **lazy-loaded** (Angular).
- **Runtime canvas:** `runOutsideAngular` (T3); **object pooling** para entidades repetidas (NPCs, contadores de daño, tiles); culling de tilemap (Phaser nativo); destruir escenas/texturas al salir; cap de framerate si hace falta.
- **Runtime Angular:** **signals + OnPush** (CD mínima); `@for` con `track`; **CDK Virtual Scroll** para el catálogo de 146 cartas (no renderizar 146 nodos DOM); `NgOptimizedImage` para estáticos.

**Mejores patrones por implementación:**

| Patrón | Dónde |
|--------|-------|
| **State** | Estados del player (idle/walk/talking), de escena, y **fases del match** (DRAW/MAIN/ATTACK). |
| **Observer** | `GameBridge` (signals), stream de WS, `MatchEventPublisher`. |
| **Command** | Envío de `PlayerAction` (cada acción = comando) + deshacer en deck builder. |
| **Strategy** | Rutinas de NPC (quieto/patrulla/gira); **input** (teclado vs táctil). |
| **Object Pool** | NPCs, contadores de daño, sprites de tile. |
| **Facade** | Services que envuelven el OpenAPI client (ya existe). |
| **Adapter** | Mapeo DTOs del BE → modelos de dominio FE (ya existe). |
| **Flyweight** | Definiciones de carta compartidas (el BE ya lo hace con `CardRegistry`; el FE referencia, no copia). |
| **Singleton** | `GameBridge`, `WebSocketService` (`providedIn: 'root'`). |

---

## 3. Arquitectura objetivo

```
┌─────────────────────────────────────────────────────────────────────┐
│ Angular (shell, routing, providers, responsive)                      │
│  ┌──────────────────────────┐   ┌────────────────────────────────┐  │
│  │ Phaser 3 (canvas)        │   │ UI DOM (overlays, design system)│  │
│  │  SOLO el mundo:          │   │  TODA la interfaz:              │  │
│  │  - tilemaps por capas    │◄─►│  - diálogos NPC · Pokédex (P)   │  │
│  │  - player grid-based     │   │  - login · deck builder         │  │
│  │  - NPCs (Strategy)       │   │  - matchmaking · TABLERO        │  │
│  │  - Scale FIT (responsive)│   │  - responsive (Grid/clamp)      │  │
│  └──────────────────────────┘   └────────────────────────────────┘  │
│        └────── GameBridge (Observer/signals) ──────┘                 │
│  ┌────────────────────────────────────────────────────────────────┐ │
│  │ CORE (se conserva): OpenAPI client · Auth · JWT · guards ·      │ │
│  │  services (Facade/Adapter) · RF-04 · modelos                   │ │
│  │  + WebSocketService (Fase 5, Singleton) → stream de MatchState │ │
│  └────────────────────────────────────────────────────────────────┘ │
└─────────────────────────────────────────────────────────────────────┘
              │ REST /api/v1   +   WS /ws (STOMP)  →  Backend
```

---

## 4. Reglas duras

1. Solo assets de la spec, en `FE/public/assets/`. No inventar sprites.
2. `pixelArt: true`/`NEAREST`; escala ×3 base, Scale Manager `FIT` para responsive.
3. Escenarios como **tilemaps de Tiled** (capas), nunca tiles a mano.
4. Solo caminata normal; idle = frame central. Sin bici/surf/batalla.
5. **Toda** la UI con el **único** design system sección 10 (DOM). Ningún recuadro en canvas. (**H4**)
6. La capa core no se reescribe.
7. Movimiento grid-based; gate del Gym derivado de `/decks`.
8. **Cada decisión de UI se justifica contra una heurística de Nielsen** (sección 2.3).
9. **Responsive** en mobile/tablet/desktop; targets táctiles ≥ 44px.
10. **Optimizar recursos** (atlases, pooling, lazy load, virtual scroll) y aplicar el **patrón** indicado por implementación (sección 2.4).
11. Ante dato faltante de sprite: **medir el sheet**, anotar (9.6 de la spec).

---

## 5. Diseño del mundo y flujo (Pewter City)

```
1. PROFESOR (NPC, cerca del spawn) → entrega la Pokédex [gate de sesión]  (H2,H10)
2. POKÉDEX — tecla (P) / botón táctil, 3 pestañas:                        (H2,H7,H8)
   • Perfil (trainer_card_kit) · Card Storage = catálogo GET /cards (Virtual Scroll)
   • Mis Mazos = ver GET /decks + botón "Ir al Centro Pokémon" (teleport)
3. CENTRO POKÉMON → ENFERMERA → deck builder (RF-04 vivo)                 (H1,H5,H6)
4. GYM (interior Trainer Fan Club) — puerta bloqueada si GET /decks == 0  (H5,H9)
   • mesa con NPC → buscar partida (lista open + join)
   • mesa vacía  → crear partida (POST /matches) → sala de espera (polling)
5. SALA DE ESPERA → TABLERO JUGABLE (Ventana B, sobre WS)                 (H1,H3,H6)
```

---

## 6. Épicas y tareas (candidatas a issues)

> Formato: **`[Ventana]` objetivo · dep · tags(`[Hx]` heurísticas, `[resp]`, `[perf]`, `[pat:X]`) · tamaño**.

### ÉPICA 0 — Fundaciones técnicas

- **FD-01 `[A]` · Phaser 3 + `GameHostComponent`** — *M* · dep: — · `[perf][resp]` Scale `FIT`, `runOutsideAngular`, `destroy(true)`, lazy feature.
- **FD-02 `[A]` · Design system GBA (sección 10)** — *L* · dep: — · `[H4][H8][resp]` tokens, Google Fonts, caja/botón/chip/modal base responsive. **Cimiento de consistencia.**
- **FD-03 `[A]` · `GameBridge`** — *M* · dep: FD-01 · `[pat:Observer]` openDialog/openPokedex/openMatchmaking/requestTeleport/unlockPokedex/inputEnabled.
- **FD-04 `[A]` · Routing/shell overworld + abstracción de input** — *M* · dep: FD-01 · `[H7][resp][pat:Strategy]` teclado (WASD/E/P/ESC) + táctil (D-pad virtual). Contrato `InputStrategy`: `isDown` + `justPressed` + `presses$` + `update()`. Shell con `<router-outlet>` para futuras pantallas + rutas hijas de overlay con resolver one-shot (deep-link). `GameBridge.requestClose()` cierra el overlay activo por prioridad ante ESC.

### ÉPICA 1 — Pipeline de assets

- **FD-05 `[A]` · Script `sharp` de recorte de sprites** — *M* · dep: — · `[perf]` sub-sheets player/NPC; verificación 9.6.
- **FD-06 `[A]` · Tilesets a `public/assets/tilesets/`** — *S* · dep: —
- **FD-07 `[A]` · Mapa Pewter City (Tiled)** — *L* · dep: FD-06 · capas + objetos (spawn, puertas, NPCs, zonas). Plano: `pewter_city.png`.
- **FD-08 `[A]` · Interior Centro Pokémon (Tiled)** — *M* · dep: FD-06,07
- **FD-09 `[A]` · Interior Gym = Trainer Fan Club (Tiled)** — *M* · dep: FD-06,07 · 2 mesas como objetos.

### ÉPICA 2 — Overworld core (Phaser)

- **FD-10 `[A]` · BootScene/preload** — *S* · dep: FD-01,05,07 · `[H1][perf]` barra de carga; cargar solo escena activa.
- **FD-11 `[A]` · Tilemap + colisiones + overhead** — *M* · dep: FD-07,10 · `[perf]` culling.
- **FD-12 `[A]` · Player grid-based + animaciones + idle + cámara** — *M* · dep: FD-05,11 · `[pat:State]`
- **FD-13 `[A]` · NPCs (profesor, enfermera, mesa) + rutinas + interacción** — *M* · dep: FD-05,11,03 · `[pat:Strategy][pat:ObjectPool]`
- **FD-14 `[A]` · Puertas/triggers + teleport** — *M* · dep: FD-07,08,09,12 · `[H3]`
- **FD-15 `[B]` · (Opcional) Tiles animados** — *S* · dep: FD-11

### ÉPICA 3 — Diálogo de NPC (DOM)

- **FD-16 `[A]` · Componente de diálogo GBA** — *M* · dep: FD-02,03 · `[H1][H2][H10]` typewriter+blip, `ESPACIO ▸`, esc/avanzar, pausa input.

### ÉPICA 4 — Overlays DOM (restyle + reuso core)

- **FD-17 `[A]` · Login / ingreso de nombre** — *M* · dep: FD-02 · `[H2][H9][resp]` reusa `AuthService`.
- **FD-18 `[A]` · Registro** — *S* · dep: FD-02 · `[H5][H9][resp]`
- **FD-19 `[A]` · Pokédex overlay (P), 3 pestañas** — *L* · dep: FD-02,03,22 · `[H6][H7][H8][resp][perf:VirtualScroll]`
- **FD-20 `[A]` · Deck builder (restyle + reuso)** — *L* · dep: FD-02,22 · `[H1][H5][H6][resp][pat:Command]` RF-04 vivo.
- **FD-21 `[A]` · Matchmaking (buscar/crear/waiting)** — *L* · dep: FD-02,03 · `[H1][H3][H9][resp]` reusa `MatchService`.
- **FD-22 `[A]` · Iconos de tipo (componente)** — *S* · dep: FD-02 · `[H6]`

### ÉPICA 5 — Tablero de partida jugable (Ventana B — los 7 convergen, sobre WS de Fase 5)

> Depende del **WebSocketService + MatchStateService** que entrega Fase 5. El **layout estático** puede arrancar antes con datos mock.

- **MB-01 `[A→B]` · Layout estático del tablero** — *M* · dep: FD-02 · `[H8][resp]` **scope estructural** (root grid 2×2, board 3×3 mirror, costura central, pokébola watermark, scanlines CRT globales, paneles vacíos, tabs Registro/Chat vacíos, placeholders en zonas, mano vacía). NO incluye log con turnos, chat funcional, selección con halo, botones activos, placa PS con barra, íconos de energía, herramienta lateral, badges de condiciones, drag&drop. Ver `docs/design-system.md` §Pantalla de combate para el north-star completo. Arranca con mocks en Ventana A.
- **MB-02 `[B]` · Render del estado en vivo** — *M* · dep: MB-01, WS(F5) · `[H1][pat:Observer]` consume el stream filtrado por perspectiva.
- **MB-03 `[B]` · Mano + drag&drop / tap** — *M* · dep: MB-02 · `[H6][H7][resp]` Angular CDK + alternativa táctil.
- **MB-04 `[B]` · Highlights de targets válidos** — *S* · dep: MB-03 · `[H5][H6]`
- **MB-05 `[B]` · Panel de acciones contextual** — *M* · dep: MB-03 · `[H6][H7]`
- **MB-06 `[B]` · Envío de `PlayerAction` por WS + manejo de `ACTION_REJECTED`** — *M* · dep: MB-05, WS(F5) · `[H5][H9][pat:Command]`
- **MB-07 `[B]` · Log de acciones + toasts** — *M* · dep: MB-02 · `[H1]` vive dentro del **panel lateral** (tab "Registro"). Incluye el **header del panel** con chip de turno + fase + botón Finalizar Turno (migra del HEADER del DS antiguo). Etiquetas coloreadas rojo/dorado, palabras clave resaltadas, cursor parpadeante en la última línea.
- **MB-08 `[B]` · Condiciones especiales (badges/rotación)** — *S* · dep: MB-02 · `[H6]`
- **MB-09 `[B]` · Premios face-down + reveal** — *S* · dep: MB-02 · `[H1]`
- **MB-10 `[B]` · Modal de selección de target (Entrenadores)** — *M* · dep: MB-05 · `[H3][H6]`
- **MB-11 `[B]` · Pantalla de fin de partida** — *S* · dep: MB-02 · `[H1]`
- **MB-12 `[B]` · UI de reconexión** — *S* · dep: MB-02, WS(F5) · `[H1][H3][H9]`
- **MB-13 `[extra]` · Chat entre jugadores** — *M* · dep: MB-01, WS(F5) · `[H7][H10]` **fuera del scope core** — opcional para mejorar la nota del TPI. Vive en el panel lateral (tab "Chat"). Burbujas alineadas rival izquierda / jugador derecha, input de texto, fila de **frases rápidas predefinidas** ("GG", "Buena", "Suerte"). NO está en `product.md` ni `game-rules.md`: si se aborda, requiere RF nuevo + canal WS dedicado.

### ÉPICA 6 — Transversales (Ventana B, los 7)

- **FD-RESP `[B]` · Auditoría responsive** — *M* · dep: features · mobile/tablet/desktop en las 3 familias de pantalla.
- **FD-NIELSEN `[B]` · Pasada de heurísticas** — *M* · dep: features · revisar cada pantalla contra H1-H10; corregir.
- **FD-PERF `[B]` · Optimización** — *M* · dep: features · atlases, pooling, virtual scroll, lazy load, bundle size.
- **FD-QA `[B]` · Tests** — *M* · dep: todo · unit de overlays/diálogo; e2e Playwright del flujo.
- **FD-INT `[B]` · Integración WS ↔ matchmaking ↔ tablero** — *M* · dep: FD-21, MB-*, WS(F5) · handoff sala de espera → tablero.

---

## 7. Asignación por frentes (Ventana A, 4 devs)

> Las fundacionales (FD-01/02/03) se reparten para equidad de complejidad, no se concentran.

| Frente | Dev | Tareas Ventana A |
|--------|-----|------------------|
| **A — Mundo (Phaser)** | Dev 1 | FD-01, FD-10, FD-11, FD-12, FD-14 |
| **B — UI/Design system** | Dev 2 | FD-02, FD-16, FD-17, FD-18 |
| **C — Overlays de datos** | Dev 3 | FD-03, FD-19, FD-20, FD-22 |
| **D — Assets + matchmaking** | Dev 4 | FD-05, FD-06, FD-07, FD-08, FD-09, FD-21 |
| compartido | Dev 1+3 | FD-04, FD-13 · MB-01 (layout con mocks) |

**Ventana B (Fase 6):** los **7** sobre la Épica 5 (tablero) + Épica 6 (transversales). Los 3 de WS llegan con el `WebSocketService`/`MatchStateService` ya construidos → enchufan directo a MB-02/06/12.

---

## 8. Critical path

```
FD-02 ───────────────────────► Épica 4 (overlays)
FD-01 ─► FD-03 ─► FD-16 ─► FD-13
FD-05+06 ─► FD-07 ─► FD-08/09 ─► FD-10 ─► FD-11 ─► FD-12 ─► FD-14
                                                   MB-01 (mock) ──┐
   Fase 5 (WS) ────────────────────────────────► WS listo ──► MB-02..12 ─► FD-INT ─► FD-QA
```
**Cuello de botella:** el WS de Fase 5 habilita MB-02+. Por eso MB arranca por el layout estático (MB-01) en Ventana A y el resto en Ventana B.

---

## 9. Estado de recursos (verificado)

| Recurso | Estado | Nota |
|---|---|---|
| `reference/maps/pewter_city.png` | ✅ | Pewter exterior + **Pokémon Center** + Gym rocoso + Mart + casas + Museo. **La spec sección 7 lo mal-etiqueta como "Saffron City"** — es Pewter (verificado). |
| `reference/maps/trainer_fan_club.png` | ✅ Provisto | 2 mesas + sillas + entrada. Interior del Gym. |
| `reference/maps/saffron_city.png` | ⚠️ No usado | Resuelto con `trainer_fan_club.png`. |
| Tilesets | ✅ | A copiar (FD-06). |
| Sub-sheets recortados / tilemaps `.json` | ❌ A generar | FD-05 / Épica 1. |

---

## 10. Fuera de alcance

- **Backend de WebSocket** (lo hace Fase 5; este plan lo **consume**).
- Mecánica real de colección/ownership de cartas (el BE no la tiene; "reclamar cartas" es narrativo).
- Animaciones de tile (FD-15) son opcionales.

---

## 11. Riesgos

| Riesgo | Mitigación |
|--------|-----------|
| 10 días corridos es ajustado (~7-8 efectivos) | MVP claro en Ventana A; tablero y transversales en Ventana B con los 7; layout del tablero (MB-01) adelantado con mocks. |
| Dependencia del WS (Fase 5) para el tablero | MB arranca por layout estático; coordinar el contrato del stream temprano; `FD-INT` como handoff explícito. |
| Pixel-art responsive (escalado no-entero shimmer) | Scale `FIT` + resolución lógica base; aceptar leve no-entero antes que romper layout; `pixelArt:true`. |
| Rampa de los 3 de WS al entrar en Ventana B | Plan modular + esta doc; entran por MB-02/06/12 (su zona de WS). |
| Índices de frames ≠ tabla 9.3 | Verificación visual (FD-05). |
| Inconsistencia canvas vs DOM | Eliminada por diseño (D3/H4). |
| Equidad por commit-count | Reconocer que frontend genera más commits y WS menos pero más densos; evaluar por complejidad, no cantidad. |

---

## 12. Checklist de cierre

- [ ] Assets en `public/assets/` y listados en la spec; `pixelArt`/`NEAREST`; ×3 + Scale `FIT`.
- [ ] Caminata 4 direcciones verificada; sub-sheets 48×64; idle = frame central; naming `<actor>_walk_<dir>`.
- [ ] Tilemaps por capas (Pewter/Centro/Gym) con `collision`/`overhead`; puertas + teleport + NPCs con zona.
- [ ] Toda la UI con el único design system (DOM); ningún recuadro en canvas. (**H4**)
- [ ] Pokédex bloqueada hasta el profesor; Gym bloqueado sin mazo.
- [ ] Tablero jugable consume el WS; envía `PlayerAction`; maneja `ACTION_REJECTED` sin stacktrace. (**H9**)
- [ ] **Cada pantalla revisada contra las 10 heurísticas** (FD-NIELSEN).
- [ ] **Responsive** en mobile/tablet/desktop; targets ≥ 44px. (FD-RESP)
- [ ] **Optimización** aplicada: atlases, pooling, lazy load, virtual scroll, bundle medido. (FD-PERF)
- [ ] Patrón correcto por implementación (sección 2.4).
- [ ] Capa core intacta; la UI consume los services existentes.
```

---

## Notas de implementación — FD-04 (Routing/shell overworld + abstracción de input)

> Sección documentada después de implementar FD-04 (#228). Fuente de verdad para FD-12 (Player), FD-13 (NPCs), FD-19/20/21 (overlays restyle) y cualquier futura pieza que consuma input o agregue overlays.

### Desvíos respecto al brief original de la issue

Tres desvíos acordados durante el diseño. Documentados acá para que no se reabran en review futuro.

| # | En la issue | Implementado | Razón |
|---|---|---|---|
| 1 | Teclas: flechas + Z/X/Enter + ESC + P | **WASD + E + P + ESC** | Ergonomía PC: mano izquierda en WASD/E para overworld, mano derecha libre para el mouse en el tablero TCG (Ventana B). |
| 2 | Contrato `InputStrategy` solo con `isDown(action)` | `isDown` + `justPressed` + `presses$` + `update()` + `destroy()` | Con solo `isDown`, cada consumer reinventa edge-detection. `justPressed` es para el game-loop (polling), `presses$` es para el DOM (push event-driven). |
| 3 | "Detección automática `Pointer.capabilities`" | `matchMedia('(hover:none) and (pointer:coarse)')` | `Pointer.capabilities` no es API real. La media query del Pointer Events spec distingue *modo de interacción primario* (no capacidad del dispositivo), que es lo que queremos. |

### Contrato `InputStrategy` — guía para consumers

```ts
interface InputStrategy {
  isDown(action: InputAction): boolean;        // estado sostenido — polling
  justPressed(action: InputAction): boolean;   // edge — polling
  presses$: Observable<InputAction>;           // edge — push
  update(): void;                              // snapshot end-of-frame
  destroy(): void;                             // cleanup
}
```

| Quién consume | Cómo |
|---|---|
| **Player (FD-12)**, **NPCInteractor (FD-13)** y cualquier sistema dentro del game loop de Phaser | Polling: `isDown` para movimiento sostenido, `justPressed` para acciones one-shot (`interact`). La scene activa debe llamar `strategy.update()` al final de cada frame. |
| **Shell del overworld (FD-04)** y componentes DOM | Subscribe a `presses$` con `takeUntilDestroyed`. No polling. |

**Quién maneja qué acción:**

| Acción | Owner del handler |
|---|---|
| `up` / `down` / `left` / `right` (WASD) | Player (FD-12) |
| `interact` (E) | Player + NPCInteractor (FD-13) |
| `pokedex` (P) | OverworldShell |
| `esc` | OverworldShell |

### `GameBridge` es la fuente de verdad runtime de overlays

**La URL no cambia al abrir/cerrar overlays en uso normal.** Las rutas hijas `/overworld/{pokedex,deck-builder,matchmaking}` existen para deep-link entrante únicamente, vía `overlayResolver` one-shot.

**Para abrir un overlay** (desde scene, NPC, tecla, lo que sea): llamar `bridge.openX()`. El `@if (bridge.xOpen())` en el shell renderiza el componente.

**Para cerrar un overlay**:
- Por ESC (cualquier input): el shell ya lo maneja vía `bridge.requestClose()`, que respeta orden de prioridad `dialog → matchmaking → deck-builder → pokedex`.
- Por X del overlay: el overlay llama `bridge.closeX()` directo.

**Para agregar un overlay nuevo**:
1. Sumar `_<x>Open` signal + `openX()`/`closeX()` al `GameBridge`.
2. Sumarlo al `requestClose()` con su prioridad correspondiente.
3. Incluirlo en el `computed inputEnabled` para que el player se quede quieto mientras está abierto.
4. `@if (bridge.<x>Open())` en `overworld-shell.html`.
5. (Opcional, si querés deep-link) ruta hija con `overlayResolver('<x>')` en `app.routes.ts`.
6. (Opcional, si abre con tecla) extender `OverworldShell.handleAction()`.

### Reemplazar stubs por overlays reales (FD-19/20/21)

FD-04 dejó 3 placeholders en `features/overworld/overlay-stubs/` (`pokedex-stub`, `deck-builder-stub`, `matchmaking-stub`) que sirven para wiring + demo. Cuando cada issue de overlay real entregue:

1. Crear el componente real en su feature (`features/pokedex/`, etc.).
2. En `overworld-shell.ts`: cambiar `import { PokedexStub } …` por `import { PokedexOverlay } …` y reemplazar en `imports[]`.
3. En `overworld-shell.html`: cambiar `<app-pokedex-stub />` por `<app-pokedex-overlay />`.
4. Borrar el stub de `overlay-stubs/`.

El contrato sigue siendo: render condicional gateado por `bridge.<x>Open()`, cerrar vía `bridge.closeX()` o `bridge.requestClose()`.

### Plataforma y override

- **Auto**: `matchMedia('(hover:none) and (pointer:coarse)')` → instancia `TouchInputStrategy`; sino `KeyboardInputStrategy`.
- **Override manual**: `localStorage.pkm_input_mode = 'touch' | 'keyboard'` + reload. Útil para QA y para el futuro panel de settings.
- **Token `IS_TOUCH_PLATFORM`**: lo inyecta el shell para decidir si renderiza `<app-touch-controls>`. Mismo token para cualquier futura UI que dependa de plataforma.
- **Provider**: registrado **global** en `app.config.ts`. Una sola instancia del strategy durante toda la vida de la app. Si en el futuro el tablero (Ventana B) necesita otra abstracción de input, hacer **otro token** — no reciclar `INPUT_STRATEGY`.

### Coherencia con el design system GBA

El D-pad (`<gba-dpad>`) y los botones de acción (`<gba-button>`) **consumen tokens del DS** (`docs/design-system.md`). Cero HEX literales. Cualquier nuevo componente táctil/UI debe seguir la misma regla — listar en su SCSS qué tokens consume y agregarse al inventario del `design-system.md` si es reusable.

---

## Notas de implementación — FD-21 (Matchmaking overlay)

> Sección documentada después de implementar FD-21 (#229). Fuente de verdad para FD-20 (deck builder) y para cualquier futura issue que sume picker de mazos, grilla de cartas o sala VS.

### Estructura del overlay

`MatchmakingOverlay` es un `<gba-modal chromeless>` con state machine simple:

```
view: 'browse' | 'create' | 'join' | 'waiting'
```

- `browse` / `create` muestran `<gba-tabs>` arriba; sub-vista activa abajo en un `<gba-box>` panel propio (tabs sobresalen "lengüeta de fichero" del panel).
- `join` reusa el picker de `CreateView` con input `joinMatchId`. No hay tabs porque el jugador está en un flujo de confirmación de una mesa específica.
- `waiting` ocupa la modal entera (sin tabs) con un panel `<gba-box>` solo: cancelar es la única salida.

El `×` vive **dentro** del panel de cada sub-vista (variante `ghost-close`), no en el chrome del modal. Eso se debe a que el modal es `chromeless` y delega el surface (y el cierre) al contenido proyectado.

### Sub-vistas como smart containers

Cada sub-vista es **smart**: maneja su propio polling, errores y estado de selección. El padre cablea outputs y reacciona.

| Sub-vista | Polling | Outputs |
|---|---|---|
| `BrowseView` | `listOpen()` cada 3s | `requestJoin(matchId)`, `requestCreate()`, `back()` |
| `CreateView` | one-shot `decks.list()` | `requestCreate(deckId)`, `requestJoin({matchId, deckId})`, `requestDeckBuilder()`, `back()` |
| `WaitingView` | `getState(id)` cada 2s + `listOpen` one-shot para username/mazo | `setupReady(id)`, `cancelled()` |
| `DeckInspector` | one-shot `decks.get(id)` cuando cambia `deckId` | `selectDeck(id)`, `editDeck()`, `back()` |

**Patrón de inicialización con required inputs**: los `input.required<T>()` **no están disponibles en el constructor**. Si la sub-vista necesita el valor del input para arrancar polling/load, hay que envolver el bootstrap en un `effect()` con un flag para no re-ejecutar.

```ts
private bootstrapped = false;
constructor() {
  effect(() => {
    const id = this.matchId(); // espera al binding del input
    if (this.bootstrapped) return;
    this.bootstrapped = true;
    this.loadOwnMatchInfo(id);
    this.startPolling(id);
  });
}
```

### Picker compartido CREATE/JOIN

`CreateView` soporta los dos flujos con un input `joinMatchId` opcional (`null` = crear, número = unirse). Cuando está seteado:
- Título cambia a "Elegí con qué mazo te sumás".
- Botón primary muestra "UNIRME" en vez de "CREAR MESA".
- Confirmar emite `requestJoin({matchId, deckId})` en vez de `requestCreate(deckId)`.

**TODO(FD-20)**: cuando el deck builder (#239) consuma este mismo picker, extraer un componente `DeckPicker` compartido. Hoy `CreateView` cumple los dos roles para no duplicar el inspector + radio + grilla.

### Tono de voz en errores

- `MatchFullError` al unirse: `¡Otra persona se adelantó! Probá con otra mesa o creá la tuya.` Mostrado en BROWSE inline (signal `browseError`).
- `MatchNotFoundError` durante el polling de WAITING: el rival borró la mesa → `cancelled()` automático → vuelta a BROWSE.
- Error genérico en `MatchService.create`: `La mesa no se pudo armar. Probá de nuevo en unos segundos.` (signal `createError`).
- Sin mazos legales en CREATE: empty state con copy narrativo `Tu aventura no puede arrancar sin equipo. ¡Acercate al Centro Pokémon para armar uno!` + CTA que cierra matchmaking y abre el deck-builder vía `bridge.openDeckBuilder()`.

### Handoff al tablero

Cuando `WaitingView` detecta `state === 'SETUP'`, emite `setupReady(matchId)`. El padre:
1. `bridge.closeMatchmaking()` (matchmaking signal → null).
2. `router.navigate(['/match', matchId])` — el tablero (Ventana B) toma el matchId desde la URL.

El shell tiene un effect que observa `inputEnabled` y, cuando vuelve a `true` mientras la URL todavía está en `/overworld/matchmaking`, navega a `/overworld` con `replaceUrl`. Así cualquier flujo de cierre (×, ATRÁS, ESC, surrender) limpia la URL.

### Componentes del DS sumados en este FD

Todos en `shared/ui-gba/` o `shared/components/`, inventariados en `docs/design-system.md`:

- `<gba-tabs>` — pestañas tipo lengüeta de fichero. CSS var `--gba-tabs-estante` para ocultar la línea inferior cuando el contenedor de abajo aporta su propio borde.
- `<gba-avatar>` — círculo con inicial sobre paleta determinística. CSS vars `--gba-avatar-size` + `--gba-avatar-initial-size` para tamaños no-default.
- `<app-card-cell>` — celda compacta para grillas tipo inventario.
- `<app-card-detail>` — vista detallada GBA con todos los atributos (tipo, elemento, debilidad, resistencia, retiro, ataques).
- `<gba-box>` input `chromeless` y `<gba-modal>` input `chromeless` — para casos en que el contenido proyectado aporta su propio surface.
- `<gba-button>` variante `ghost-close` — × sin chrome para modales chromeless.

### Modales escalan 1.5x

`<gba-modal__box>` aplica `transform: scale(1.5)` con `font-smoothing: none` para mantener nítidas las fuentes pixel. `max-width` y `max-height` se dividen por 1.5 para que el resultado escalado siga cabiendo en el viewport. Aplica a TODOS los modales del juego (matchmaking, pokédex, deck-builder, diálogos).

### Páginas deprecadas

`LobbyPage` y `MatchWaitingPage` (rutas `/lobby` y `/match/:id/waiting`) se borraron — su flujo ahora vive en el overlay. El nav header lleva al `/overworld` directo.

### TODO para FD-20 / Juli — íconos de elementos de Marti

Cuando Marti entregue los íconos de tipos/elementos del Pokémon TCG (issue de assets en curso), Juli — que está armando el deck builder (FD-20) — tiene que aplicar los mismos íconos también en las pantallas que hicimos para FD-21:

1. **Prioridad**: sumar los `<gba-energy-icon>` (o el nombre final del componente) a `<app-card-detail>`. Es el lugar donde el jugador lee los atributos completos de la carta y donde más se justifica visualmente.
2. Después, sumar un ícono chico arriba a la izquierda del arte en `<app-card-cell>` para que la grilla del inventario muestre el elemento sin hacer click.
3. Mantener el label de texto al lado del ícono por accesibilidad.

TODOs marcados en el código:
- `FE/src/app/shared/components/card-detail/card-detail.html` (sección de stats).
- `FE/src/app/shared/components/card-cell/card-cell.ts` (docstring del componente).
