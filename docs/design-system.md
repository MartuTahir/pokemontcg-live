# Design System — Estética GBA (FireRed/LeafGreen)

Tokens UI, paleta, tipografía y componentes del frontend Angular bajo el **nuevo diseño** de la rama `frontend-design`. La estética es la caja de mensaje clásica de Pokémon (Game Boy Advance, FireRed/LeafGreen) con detalles modernos (radios suaves, sombras, tipografía limpia).

> **Plan que origina este diseño**: [frontend-design-plan.md](./frontend-design-plan.md). Spec de assets: [frontend-assets-spec.md](./frontend-assets-spec.md) (sección 10).
>
> **Reglas de oro del nuevo diseño:**
> 1. **Un único design system, en DOM.** Phaser dibuja solo el mundo overworld; **toda** la UI (diálogos de NPC incluidos) es DOM Angular con este sistema. Ningún recuadro de interfaz se dibuja en canvas. *(= heurística H4, consistencia, llevada a la arquitectura.)*
> 2. **Responsive obligatorio** en mobile / tablet / desktop (RNF-02 ampliado). Targets táctiles ≥ 44px.
> 3. **Cada decisión de UI se justifica contra las 10 heurísticas de Nielsen** (sección final).
> 4. Render pixel-perfect en sprites/imágenes pixeladas: `image-rendering: pixelated`.

---

## Tipografías (Google Fonts)

| Token | Fuente | Uso |
|---|---|---|
| `--font-pixel` | **Silkscreen** | Títulos, etiquetas, texto de diálogo, botones |
| `--font-mono` | **VT323** | Descripciones largas y cifras grandes |
| `--font-sans` | **Outfit** | Subtítulos y datos secundarios (UI moderna) |

Se cargan vía `<link>` de Google Fonts. No se usa bitmap font de Phaser (la UI es DOM). `intro_screens.png` queda solo como referencia visual del login.

---

## Paleta

### Superficie de caja (común a diálogos y modales)

| Token | Valor | Uso |
|---|---|---|
| `--box-bg-top` | `#f8fbff` | Degradado vertical (arriba) |
| `--box-bg-bottom` | `#e7eefb` | Degradado vertical (abajo) |
| `--box-ink` | `#20283a` | Color de texto base (tinta oscura azulada) |
| `--box-border` | `#2b3550` | Borde exterior (3px) |
| `--box-inner-border` | `#b9c6e0` | Doble borde interno + sombras de botón |
| `--box-shadow-hard` | `#98a4c4` | Sombra dura retro (`0 5px 0`) |

### Acentos de marca

| Token | Valor | Nombre |
|---|---|---|
| `--accent-red` | `#e23b3b` | Rojo Pokémon (acción, tab de hablante, hover) |
| `--accent-yellow` | `#ffcb05` | Amarillo |
| `--accent-gold` | `#f6b800` | Dorado (botón primario) |
| `--accent-blue` | `#2a4fb0` | Azul |
| `--ink-medium` | `#46546f` | Datos secundarios (medio) |
| `--ink-faint` | `#76829e` | Datos tenues |
| `--separator` | `#cdd7e8` | Separadores internos |
| `--bar-bg` | `#eef3fb` | Barras superior/inferior |

### Tablero — campo de batalla

Degradado radial azul oscuro detrás del board grid. Usado por la pantalla de combate (MB-01..MB-12).

| Token | Valor | Uso |
|---|---|---|
| `--board-field-top` | `#1a2c52` | Centro del radial (más claro) |
| `--board-field-mid` | `#122140` | Anillo intermedio |
| `--board-field-bottom` | `#0c1730` | Borde del radial (más oscuro) |

Aplicación:
```css
background:
  radial-gradient(
    140% 100% at 50% 50%,
    var(--board-field-top),
    var(--board-field-mid) 55%,
    var(--board-field-bottom) 100%
  );
```

### Tablero — reverso de cartas

Mazo, premios face-down, mano del oponente. Degradado vertical azul Pokémon clásico.

| Token | Valor | Uso |
|---|---|---|
| `--board-card-back-top` | alias de `--accent-blue` (`#2a4fb0`) | Mitad superior del reverso |
| `--board-card-back-bottom` | `#18356f` | Mitad inferior del reverso |

El motivo de Pokébola del reverso se construye con CSS puro (círculo blanco con banda oscura horizontal); no requiere asset.

### Tablero — aliases semánticos

Reusan tokens existentes. Los consumers deben usar el alias semántico, no el token base, para que un cambio del alias no requiera rastrear consumers.

| Alias | Apunta a | Uso |
|---|---|---|
| `--prize-pip-gold` | `--accent-gold` | Pip de premio ganado (jugador) |
| `--prize-pip-grey` | `--box-shadow-hard` | Pip de premio restante |
| `--hp-bar-high` | `--color-success` | Barra PS > 55% (verde) |
| `--hp-bar-mid` | `--accent-yellow` | Barra PS 28-55% (amarillo) |
| `--hp-bar-low` | `--color-danger` | Barra PS < 28% (rojo) |
| `--profile-accent-player` | `--accent-gold` | Borde del avatar del jugador |
| `--profile-accent-opponent` | `--accent-red` | Borde del avatar del oponente |

### Status colors (condiciones especiales, consistentes con el juego)

| Condición | Color |
|---|---|
| `DORMIDO` | `#6B7280` (gris) |
| `QUEMADO` | `#f08030` (naranja) |
| `CONFUNDIDO` | `#A855F7` (violeta) |
| `PARALIZADO` | `#EAB308` (amarillo eléctrico) |
| `ENVENENADO` | `#A21CAF` (magenta) |

**Regla**: nunca HEX literal en componentes — usar `var(--token)` desde `src/styles/_tokens.scss`.

---

## Superficie de caja

| Propiedad | Valor |
|---|---|
| Fondo | `linear-gradient(var(--box-bg-top), var(--box-bg-bottom))` |
| Texto base | `var(--box-ink)` |
| Borde exterior | `3px solid var(--box-border)` |
| Border-radius | `12px` (modales grandes: `18px`) |
| Sombra dura (retro) | `0 5px 0 var(--box-shadow-hard)` |
| Sombra difusa (moderna) | `0 16px 36px -12px rgba(0,0,0,.6)` |

### Doble borde interno (pseudo-elemento `::before`)

```css
/* Diálogos y modales estándar */
inset: 4px;
border: 1.5px solid var(--box-inner-border);
border-radius: 8px;
pointer-events: none;

/* Modales grandes */
inset: 5px;
border-radius: 13px;
```

---

## Tipografía — escala

| Token | Tamaño | Uso |
|---|---|---|
| `--font-dialog` | `14px` (line-height 1.5) | Texto de diálogo (Silkscreen) |
| `--font-heading` | `14–16px` | Encabezados/títulos (Silkscreen, `letter-spacing: .5px`) |
| `--font-label` | `9–11px` | Etiquetas, chips, botones (Silkscreen) |
| `--font-num` | — | Cifras/descripciones (VT323) |

---

## Spacing & Radii

Múltiplos de 4px: `--space-1: 4px` … `--space-16: 64px`.

| Radio | Valor | Uso |
|---|---|---|
| `--radius-chip` | `999px` | Chips/pills |
| `--radius-btn` | `11px` | Botones |
| `--radius-box` | `12px` | Diálogos/cajas |
| `--radius-modal` | `18px` | Modales grandes |

---

## Componentes reutilizables

Viven en `src/app/shared/ui-gba/`. Cada uno standalone, `OnPush`, `input()`/`output()`. **Responsive por defecto.**

### Diálogo de NPC / carteles  *(H1, H2, H10)*

Caja `position: fixed; bottom: 14px; left: 50%; transform: translateX(-50%); width: calc(100% - 28px); max-width: 560px`.

- **Tab de hablante** (`who`): esquina superior izquierda, `top: -13px; left: 14px; background: var(--accent-red); color: #fff; border: 2px solid var(--box-border); border-radius: 7px; padding: 3px 10px; font: 9px Silkscreen`.
- **Texto**: Silkscreen 14px, line-height 1.5, efecto **typewriter** (~22ms/char) + **blip** por carácter.
- **Indicador de avance**: `ESPACIO ▸` (Silkscreen 8px, `var(--ink-faint)`, `animation: blink 1s step-end infinite`).
- **Comportamiento**: espacio/enter/click (texto en curso → completa de golpe; texto completo → avanza línea; última línea → cierra); `ESC` cierra. El diálogo **pausa el input del juego** mientras está abierto.

### Modales (Pokédex, storage, detalle de carta, target, confirmación)  *(H3, H8)*

- **Overlay de fondo**: `radial-gradient(120% 100% at 50% -10%, rgba(20,30,48,.55), rgba(4,6,10,.8))`, `animation: fadeIn .18s ease`.
- **Caja**: superficie de caja con `--radius-modal`.
- **Tipografía interna**: encabezados Silkscreen 14–16px (`--box-ink`); cifras/descripciones VT323; datos secundarios Outfit (`--ink-medium` / `--ink-faint`).

**Variante `chromeless`** (FD-21): el box exterior se vuelve transparente — sin borde, fondo, sombra ni padding — y el modal delega el surface al contenido proyectado. El × built-in se oculta automáticamente y el consumer renderiza el suyo (típicamente `<gba-button variant="ghost-close">` posicionado dentro de su propio panel). El backdrop, el cierre con ESC y el click-fuera siguen funcionando igual. Usar cuando el consumer aporta su propio surface (ej. tabs sobresalientes sobre un `<gba-box>` interno) y el chrome del modal compete con el del contenido.

### Botones  *(H6, H7)*

```css
/* Estándar */
background: #fff;  border: 2px solid var(--box-border);
border-radius: var(--radius-btn);  box-shadow: 0 3px 0 var(--box-inner-border);
font: 11px Silkscreen;
/* :hover → sube -1px, borde var(--accent-red) · :active → baja 2px */

/* Primario (acción principal) */
background: linear-gradient(var(--accent-yellow), var(--accent-gold));  /* #ffd84a→#f6b800 */
color: #1c1500;  box-shadow: 0 4px 0 #b88600;

/* Cerrar (×) — 38×38px, hover fondo/borde var(--accent-red) */

/* Ghost-close (×) — sin chrome (FD-21) */
/* Para modales chromeless: el × debe parecer parte del surface del contenido en
   vez de un botón que flota encima. Sin borde, fondo ni sombra; hover llena con
   var(--accent-red) y blanco. Mismo touch target (≥ 44px). */
```

> **Estados deshabilitados** con tooltip que explica el porqué (`"No es tu turno"`, `"Ya uniste una Energía este turno"`) — **prevención de errores (H5)** + recuperación (H9).

### Chips / Pills

`background: #fff; border: 2px solid var(--box-border); border-radius: 999px; font: 9px Silkscreen`. Activos: se rellenan con el color de acento correspondiente.

### Inventario de componentes GBA

- `<gba-box>` — superficie de caja con doble borde (wrapper base de todo). Input `chromeless` desactiva borde, fondo, sombra, inner border y padding cuando el consumer aporta su propio surface (FD-21).
- `<gba-button>` — variantes `standard | primary | close | ghost-close`; estados `disabled`, `loading`. `ghost-close` es un × sin chrome para modales chromeless (sin borde, fondo, sombra; hover llena con accent rojo).
- `<gba-avatar>` — avatar del jugador (FD-21). Inputs: `username: string` (requerido — usado para inicial + paleta determinística), `src?: string | null` (sprite real del personaje cuando esté disponible; mientras tanto cae al placeholder con inicial). Diámetro override-able vía CSS var `--gba-avatar-size` (default 36px) y `--gba-avatar-initial-size` (default 14px) — el consumer setea ambos cuando necesita un avatar más grande (ej. WaitingView usa 56/22). Borde `--box-border`, paleta de fondo del DS (`--accent-red`, `--accent-blue`, `--status-*`, `--color-success`) seleccionada por hash del username, sombra exterior + inset para el relieve GBA. Consumers previstos: BrowseView/WaitingView de FD-21, listas de jugadores futuras, headers del tablero. *(H6)*
- `<gba-chip>` — pill seleccionable.
- `<gba-dpad>` — cruz direccional GBA para input táctil (4 botones contiguos en grid 3×3). Inputs: `active: Set<'up'|'down'|'left'|'right'>`. Outputs: `press`, `release`. Reusa tokens `--box-bg-top/bottom`, `--box-border`, `--box-inner-border`, sombra retro `0 3px 0`, accent rojo en estado activo, focus `--accent-blue`. FD-04 / #228. *(H7)*
- `<gba-dialog>` — diálogo de NPC (typewriter + blip + tab).
- `<gba-modal>` — wrapper de modal (overlay + caja grande). Input `chromeless` forwardea al `<gba-box>` interno, oculta el × built-in (el consumer renderiza el suyo en `ghost-close`) y libera el `max-height` + `overflow: auto` del box para que el panel proyectado pueda mostrar sombra/relieve sin clipping.
- `<gba-tabs>` — pestañas tipo lengüeta de fichero para alternar vistas dentro de un mismo modal/box. Inputs: `items: { id, label, controls? }[]`, `activeId: string`, `ariaLabel?: string`. Output: `activeIdChange: string` (compatible con `[(activeId)]`). Navegación: Tab recorre las pestañas en orden, ←/→ saltan cíclicamente, Home/End van a los extremos. Estética: ancho content-hugging con `min-width: 140px`, `inset shadow` inferior que hunde las inactivas, fusión con el contenido vía `box-shadow` strip en la activa. CSS var `--gba-tabs-estante` (default `--box-border`) controla el color de la línea inferior del contenedor: setear `transparent` cuando hay un panel debajo con bordes redondeados para que la línea no asome por las esquinas. Tokens: `--box-bg-top/bottom`, `--box-border`, `--box-ink`, `--ink-medium`, `--shadow-hard`, `--accent-blue` (focus), `--radius-btn`, `--font-pixel`. Consumers previstos: FD-19 Pokédex (3 tabs), FD-20 Deck Builder, FD-21 Matchmaking. *(H4, H7)*
- `<gba-toast>` — notificación no bloqueante (premio, knockout). *(H1)*
- `<app-pokemon-card>` — carta en el tablero. Props: `card`, `hp`, `damageCounters`, `status[]`, `energies[]`, `tool`, `selectable`, `target`. Eventos: `(click)`, `(dragstart)`, `(drop)`.
- `<app-card-cell>` — celda compacta para grillas tipo inventario (FD-21 deck inspector, FD-20 deck builder). Props: `card: Card`, `quantity?: number`. Output: `pressed: Card`. Renderiza arte + nombre + badge opcional de cantidad. Estética GBA: borde 2px, bajorrelieve sutil, badge en `--accent-red`, hover lift -1px. Pensado para grillas de 4 columnas con `aspect-ratio: 5/7`. *(H6, H7)*
- `<app-card-detail>` — vista detallada GBA-styled de una carta (FD-21, FD-20). Props: `card: Card`. Muestra header (nombre + HP), imagen, lista de stats (tipo, elemento, debilidad, resistencia, costo de retirada, número de set) y ataques completos con costo + damage + texto. Tokens: `--box-bg-top/bottom`, `--box-border`, `--box-ink`, `--accent-red`, `--ink-medium/faint`, `--font-pixel` (encabezados), `--font-mono` (cifras), `--font-sans` (descripciones). Reusable como sub-vista dentro de cualquier panel chromeless. *(H6, H8)*
- `<gba-energy-icon>` — ícono de tipo: disco DOM coloreado por tipo con glifo SVG (tokens `--type-*`), no recorta `type_status_icons` (sheet Gen-3 sin FAIRY). *(H6)*
- `<gba-status-badge>` — badge de condición especial.
- `<gba-log-entry>` — entrada del log de partida.

---

## Separadores y barras

| Elemento | Estilo |
|---|---|
| Separadores internos | `2px solid var(--separator)` |
| Barras superior/inferior | `background: var(--bar-bg)` |

---

## Drag & Drop  *(H6, H7)*

Angular CDK (`@angular/cdk/drag-drop`). **Siempre con alternativa de click-to-select → click-to-place** (accesibilidad + táctil).

| Origen | Destino válido |
|---|---|
| Pokémon Básico de la mano | Banca |
| Energía de la mano | Activo o Banca propios |
| Herramienta de la mano | Pokémon propio sin Herramienta |
| Entrenador con target | Pokémon / zona target válida |

**Pattern**: al iniciar drag, **resaltar todos los targets válidos** (borde `var(--accent-red)`/glow). Drop inválido → snap-back con animación corta (≤ 250ms).

---

## Pantalla de combate (tablero) — north-star

> **MB-01 entrega solo la estructura visual de esta sección** (root grid, board grid, costura, pokébola, scanlines globales, paneles vacíos, tabs vacíos, placeholders en zonas). Las piezas funcionales (log con turnos coloreados, chat, selección con halo, botones activos, placa PS real con barra, íconos de energía sobre carta activa, herramienta lateral, badges de condiciones, drag&drop) las entregan MB-02..MB-12 y el extra MB-13 (chat). Cada subsección de abajo marca con `[MB-XX]` qué pieza la implementa.

La estética es la caja de mensaje GBA fusionada con el campo de batalla TCG: superficie azul oscura del campo + paneles crema-azulado con bordes de tinta + sombras duras offset + scanlines CRT globales encima.

### Estructura raíz (root grid 2×2)

CSS grid del root del tablero:

```
Columnas: 1fr | 320px            (desktop; en tablet/mobile la 2da col colapsa)
Filas:    1fr | 96px              (board + mano debajo)
Gap:      var(--space-4)
Padding:  var(--space-4)
```

```
┌────────────────────────────────────────┬──────────────────┐
│                                        │                  │
│         BOARD (grid 3×3 mirror)        │  SIDE PANEL      │
│         grid-area: 1 / 1               │  Registro/Chat   │
│                                        │  grid-area: 1/2  │
│                                        │                  │
├────────────────────────────────────────┤  Termina en el   │
│  MANO DEL JUGADOR (grid-area: 2 / 1)   │  borde inferior  │
│  Cartas a la misma altura, sobresalen  │  del board, no   │
│  por el borde inferior con hover lift  │  baja a la mano  │
└────────────────────────────────────────┴──────────────────┘
```

- El root usa `overflow: visible` para que la mano pueda sobresalir por abajo en hover.
- En tablet y mobile la columna lateral colapsa: el panel pasa a bottom sheet collapsible (igual que el log en el DS original).

### Esqueleto del tablero (grid 3×3 con costura central)

```
Columnas: 190px | 1fr | 190px       (flancos fijos angostos + central elástica ancha)
Filas:    1fr | 28px | 1fr          (mitad superior / costura / mitad inferior)
Gap:      9px vertical, 22px horizontal
```

Reparto de celdas — **espejo 180°**: lo que el jugador tiene abajo-izquierda, el rival lo tiene arriba-derecha.

```
┌───────────────┬───────────────────────────┬───────────────┐
│  (1,1) RIVAL  │      (1,2) RIVAL          │  (1,3) RIVAL  │
│  Descarte +   │   Banca (5 slots) arriba  │  Perfil +     │
│  Mazo         │   ───────────────────     │  Premios      │
│  (apilados)   │   Activo del rival abajo  │  (apilados)   │
├───────────────┴───────────────────────────┴───────────────┤
│  (fila 2) COSTURA CENTRAL                                  │
│  línea punteada de lado a lado · pokébola watermark        │
│  centrada · estadio compartido anclado a la costura        │
├───────────────┬───────────────────────────┬───────────────┤
│  (3,1) JUGADOR│      (3,2) JUGADOR        │  (3,3) JUGADOR│
│  Premios +    │   Activo del jugador      │  Mazo +       │
│  Perfil       │   ───────────────────     │  Descarte     │
│  (apilados)   │   Banca (5 slots) abajo   │  (apilados)   │
└───────────────┴───────────────────────────┴───────────────┘
```

**Reglas de alineación dentro de cada celda:**

- Columnas laterales (flancos): contenedor flex en columna, centrado horizontalmente. Las del **rival** empujan su contenido hacia arriba (`justify-content: flex-start`); las del **jugador**, hacia abajo (`justify-content: flex-end`). Mazo, descarte, premios y perfil quedan alineados a la línea de la banca correspondiente.
- Columna central: flex en columna con `justify-content: space-between`. En el jugador: banca contra el borde inferior, activo contra la costura. En el rival: invertido (banca arriba, activo contra la costura desde el otro lado).
- **Inversión mazo/descarte**: del lado del jugador el orden es **mazo → descarte**; del lado del rival es **descarte → mazo**. Espejo real.

**Elementos absolutos (no ocupan celda del grid):**

- **Costura central**: ocupa toda la fila 2 (`grid-area: 2 / 1 / 3 / 4`). Línea horizontal `border-top: 2px dashed var(--separator)` de extremo a extremo.
- **Pokébola watermark** (ver §Pokébola).
- **Estadio compartido** (ver §Estadio).
- **Placa PS, íconos de energía y herramienta** se posicionan en absoluto **relativos a la carta activa** (ver §Carta activa); no alteran la grilla.

### Pokébola watermark

Marca de agua translúcida centrada en el tablero, ecuador exactamente sobre la costura. `z-index: 0`, detrás de todo. **CSS puro, sin asset:**

- Mitad superior: rojo Pokébola tenue (`var(--accent-red)` con opacidad baja).
- Banda central: oscura.
- Mitad inferior: clara (crema con opacidad baja).
- Círculo central: pseudo-elemento `::after` con borde y centro blancos.

```css
.board__pokeball {
  position: absolute;
  inset: 0;
  z-index: 0;
  opacity: 0.06;
  background: linear-gradient(
    to bottom,
    var(--accent-red) 0 calc(50% - 14px),
    var(--box-ink) calc(50% - 14px) calc(50% + 14px),
    var(--box-bg-top) calc(50% + 14px) 100%
  );
  pointer-events: none;
}
.board__pokeball::after {
  content: '';
  position: absolute;
  left: 50%;
  top: 50%;
  width: 96px;
  height: 96px;
  border-radius: 50%;
  border: 12px solid var(--box-ink);
  background: var(--box-bg-top);
  transform: translate(-50%, -50%);
}
```

En mobile (<640px) la watermark se simplifica: se centra detrás del estadio en lugar del centro del tablero.

### Estadio compartido

Carta vertical algo más chica que las cartas normales, anclada **sobre la costura** y desplazada a la **izquierda del activo del jugador**:

```css
.board__stadium {
  position: absolute;
  top: 50%;
  left: calc(50% - 308px);
  transform: translateY(-50%);
  width: 110px;
  aspect-ratio: 5 / 7;
  /* surface de carta + borde dorado var(--accent-gold), 3px */
}
```

Borde dorado para diferenciarlo de las cartas normales (la regla del juego: hay un único estadio en juego compartido por ambos jugadores). En tablet/mobile el estadio se desplaza al centro de la costura para no chocar con la columna lateral.

### Carta activa — placa PS, energías y herramienta

> Detalle del render visual de la carta activa de cada jugador. **El render real lo entrega MB-02** (datos del stream). MB-01 solo entrega el placeholder de la zona; los adornos descritos acá no se dibujan en MB-01.

Estructura visual:

- **Carta**: dimensión grande (~143×191px desktop). Sprite del Pokémon + nombre + tipo.
- **Placa de PS** (`<gba-hp-plaque>`, MB-02): caja crema GBA con doble borde, anclada a un costado de la carta activa.
  - **Posición**: abajo-izquierda en el jugador, arriba-derecha en el rival (espejo).
  - **Contenido**: etiqueta `"PS"` en Silkscreen + barra fina horizontal + números `actual/max` (visibles en AMBOS jugadores).
  - **Color de la barra** según porcentaje de vida:
    - `≥55%` → `var(--hp-bar-high)`
    - `28–54%` → `var(--hp-bar-mid)`
    - `<28%` → `var(--hp-bar-low)`
- **Íconos de energía** (MB-02): círculos pequeños con borde blanco, uno por energía adherida, superpuestos sobre la parte inferior de la carta. Reusan `<gba-energy-icon>` con tokens `--type-*`.
- **Herramienta / objeto** (MB-02): mini-carta con borde gris metálico (`var(--ink-medium)`) pegada al lado externo de la activa. Se renderiza solo si hay tool attachada.

Ninguno de estos adornos altera el grid 3×3 — todos son `position: absolute` relativos al wrapper de la carta activa.

### Zonas de carta — mazo, descarte, premios

**Mazo y descarte**: pilas con ilusión de apilado (`::before`/`::after` desplazados unos pixeles) y un contador numérico circular (tinta sobre blanco) en la esquina. El **descarte** muestra la carta superior **boca arriba**; el **mazo**, el reverso azul (ver tokens `--board-card-back-*`).

**Premios**: pila de reversos del mismo tamaño que mazo/descarte, con contador. En el **reveal** (KO de un Pokémon, MB-09 actual) la carta tomada se da vuelta brevemente antes de moverse a la mano.

### Banca

Fila horizontal de 5 slots por jugador. Los slots vacíos se muestran como recuadros punteados con una **Pokébola tenue** centrada (puede ser una variante del `<gba-slot-empty>` o un asset CSS aparte).

### Perfil del jugador

Placa crema GBA con doble borde + avatar cuadrado redondeado + nombre + contador de premios en 6 pips.

- **Avatar**: borde `var(--profile-accent-player)` (dorado) para el jugador propio; `var(--profile-accent-opponent)` (rojo) para el rival. Mismo `<gba-avatar>` ya existente.
- **Nombre**: `var(--font-pixel)` (Silkscreen), `var(--box-ink)`.
- **Pips de premios**: 6 círculos pequeños en fila. Los **ganados** se rellenan con `var(--prize-pip-gold)`; los **restantes** con `var(--prize-pip-grey)`. Visualmente claros: a primera vista se ve cuántos premios falta tomar a cada jugador.

### Mano del jugador

Va **debajo del tablero**, fuera de él (fila 2 del root grid).

- Todas las cartas a la misma altura — **nada intercalado**.
- Sobresalen del borde inferior de la pantalla (se cortan abajo).
- **En hover** cada carta se eleva y agranda (`translateY(-30px) scale(1.1)`) y pasa al frente (`z-index` alto).
- Se solapan horizontalmente con margin negativo.
- El **oponente no muestra su mano** — solo el `handCount` (ya filtrado por perspectiva en `MatchStateService`, ver #217).
- Carta con **placeholder color crema de respaldo** (nombre + color por tipo) si la imagen no carga. *(H9, recuperación.)*

### Panel lateral (Registro / Chat)

`grid-area: 1 / 2` del root grid. **Termina exactamente en el borde inferior del board**, no se extiende hasta el final de la pantalla.

- **Tabs tipo lengüeta de fichero** arriba (`<gba-tabs>` ya existente) para alternar entre **"Registro de turno"** y **"Chat"**. La pestaña activa se funde visualmente con el cuerpo del panel.
- **Cuerpo** en caja crema con doble borde interno (`<gba-box>`).

**Header del panel — chip de turno y fase** *(migra del header del DS antiguo)*:

El **turno actual + fase + botón Finalizar Turno** vive ahora **dentro del panel lateral**, encima de las tabs (no en un header propio del tablero). Esto:
- Libera espacio vertical para el board.
- Mantiene la información de estado en una sola columna (lectura natural izquierda → derecha → arriba).
- Chip de turno: fondo `var(--accent-blue)` con tinta blanca; muestra `"Turno 5 · MAIN"`.

**Tab Registro de turno** *(MB-07 actual)*:
- Lista de eventos del turno (event log append-only del `MatchState.log`).
- Etiqueta de turno coloreada por fila: **rojo** para eventos del rival (`var(--accent-red)`), **dorado** para eventos del jugador (`var(--accent-gold)`).
- Texto en fuente mono retro (`var(--font-mono)`, VT323).
- **Palabras clave resaltadas**: ataques en rojo, nombres de Pokémon en dorado.
- Separadores punteados entre turnos.
- **Cursor parpadeante** en la última línea (vivo, sensación de juego en tiempo real).
- **Pie de acciones** *(MB-05 actual)*: botones `Atacar`, `Habilidad`, `Retirar`, `Ver`, `Pasar`. **Habilitados solo cuando hay una carta seleccionada** (estado deshabilitado con tooltip según H5/H9).

**Tab Chat** *(MB-13 — extra futuro, ver `frontend-design-plan.md`)*:
- Burbujas alineadas: rival a la izquierda, jugador a la derecha.
- Input de texto para escribir y enviar.
- Fila de **frases rápidas predefinidas** (botones cortos arriba del input: "GG", "Buena", "Suerte", etc.). Reduce fricción de input táctil.
- **No es core del producto** — opcional para mejorar la nota del TPI.

### Mockup interactivo (estático con vida) — MB-01 NO lo entrega

Lista lo que se ve "vivo" en el mock pero no implementa MB-01:

- **Seleccionar una carta** (activo o mano): halo dorado + habilita los botones de acción del panel + texto que indica qué carta está seleccionada → **MB-03 / MB-04**.
- **Alternar tabs** Registro ↔ Chat → la pieza estructural (las tabs vacías) va en MB-01; el contenido funcional en MB-07 y MB-13.
- **Chat funcional**: escribir + enviar agrega burbuja; frases rápidas también → MB-13.

### Responsive del tablero

**No usamos `transform: scale()` ni lienzo fijo.** Layout fluido con CSS Grid + clamp + breakpoints (consistente con el resto de la app).

| Breakpoint | Comportamiento |
|---|---|
| **Desktop (≥1024px)** | Root grid 2 columnas (`1fr | 320px`) + board 3×3 mirror exacto + panel lateral fijo + mano debajo. Pokébola centrada en el tablero. |
| **Tablet (640–1023px)** | Root grid 1 columna; panel lateral pasa a **bottom sheet collapsible** (toggle). Board 3×3 se conserva pero los flancos reducen ancho con `clamp(140px, 18vw, 190px)`. Estadio se desplaza al centro de la costura. |
| **Mobile (<640px)** | Layout vertical apilado: rival → costura simplificada con estadio centrado → jugador → mano scrolleable horizontal. Pokébola simplificada detrás del estadio. Panel lateral como sheet desde abajo con tabs. Targets táctiles ≥ 44px. |

La estructura del DOM **no cambia** entre breakpoints — solo el CSS Grid se reconfigura. Esto permite que MB-02..MB-12 enchufen datos sin tener que duplicar lógica de render por viewport.

---

## Scanlines CRT (overlay global)

Pseudo-elemento `body::after` (en `styles.scss`) que dibuja líneas oscuras finas cada pocos píxeles sobre **toda la app**. Refuerza el aire de pantalla CRT/GBA.

Implementación:

```css
body::after {
  content: '';
  position: fixed;
  inset: 0;
  pointer-events: none;
  z-index: 9999;
  background: repeating-linear-gradient(
    to bottom,
    var(--scanline-color) 0 var(--scanline-line),  /* línea oscura 1px */
    transparent var(--scanline-line) var(--scanline-step)  /* hueco 2px */
  );
  opacity: var(--scanline-opacity);
  mix-blend-mode: multiply;  /* oscurece sutilmente, no lava a gris */
}
```

Claves del efecto:
- **Líneas de 1px cada 3px** (`--scanline-step`).
- **Opacidad ~0.26** (`--scanline-opacity`).
- **`mix-blend-mode: multiply`** para que las líneas multipliquen el color de fondo en lugar de pintar gris encima.
- **`pointer-events: none`** — no interfiere con clicks ni touch.
- **`prefers-reduced-transparency: reduce`** desactiva las scanlines (a11y).

Sobre el campo del tablero (azul oscuro) las scanlines refuerzan la sensación CRT. Sobre las superficies crema (`<gba-box>`, modales, diálogos) las oscurece sutilmente sin perder legibilidad.

---

## Responsive — estrategia

| Capa | Estrategia |
|---|---|
| **Phaser (mundo)** | Scale Manager `FIT` + `autoCenter`; resolución lógica base GBA que escala al viewport manteniendo aspect ratio; `pixelArt: true`. |
| **UI DOM** | `clamp()` / `max-width` / `min()`; **CSS Grid `auto-fill`** para catálogos/listas; **CDK Virtual Scroll** en el catálogo de 146 cartas; breakpoints mobile/tablet/desktop; targets táctiles ≥ 44px. |
| **Input** | Abstracción (patrón Strategy): teclado (desktop) + D-pad virtual y tap (mobile). `(P)` con botón táctil equivalente. |

---

## Las 10 heurísticas de Nielsen (base de cada decisión)

| ID | Heurística | Aplicación |
|----|-----------|-----------|
| **H1** | Visibilidad del estado | Barra de carga; indicador de turno/fase; banner de (re)conexión WS; contador de cartas vivo; `ESPACIO ▸`; toasts. |
| **H2** | Correspondencia con el mundo real | Metáforas Pokémon (Pokédex, PC, Centro, enfermera, profesor, Gym); lenguaje de dominio en español. |
| **H3** | Control y libertad | `ESC` cierra; cancelar; quitar carta; teleport como salida; rendirse; navegación atrás. |
| **H4** | Consistencia y estándares | **Un único design system, en DOM** (este archivo). Patrones idénticos en toda la UI. |
| **H5** | Prevención de errores | RF-04 viva; gate del Gym; confirmación en destructivo; **deshabilitar** acciones inválidas. |
| **H6** | Reconocer antes que recordar | Imágenes de carta + iconos de tipo; acciones como botones; highlights de targets; nunca pedir IDs. |
| **H7** | Flexibilidad y eficiencia | Atajos (`P`, espacio, `ESC`); drag&drop **+** click; teleport; táctil. |
| **H8** | Estética y minimalismo | Minimalismo GBA; divulgación progresiva (resumen → detalle); sin clutter. |
| **H9** | Reconocer/diagnosticar/recuperar errores | Mostrar `reason` de `ACTION_REJECTED` y violaciones de mazo; **nunca stacktraces**; guía explícita. |
| **H10** | Ayuda y documentación | Diálogos de NPC como tutorial in-world; onboarding del profesor; hints contextuales. |

---

## Accesibilidad

- Contraste mínimo WCAG AA en textos.
- Focus visible en todos los interactivos.
- Drag & drop con alternativa click-to-select-then-place.
- Mensajes de error legibles (no "Error 422", ni stacktraces).
- Targets táctiles ≥ 44px.

---

## Tono de voz — copies in-game

Lineamientos del lenguaje que usa el juego para hablarle al jugador. **Aplica a TODO el texto que ve el jugador**: títulos, botones, mensajes de estado, errores, diálogos, vacíos, confirmaciones. **No aplica** a comentarios de código, nombres de variables, mensajes técnicos de logs ni a documentación de devs.

### Persona del narrador

El juego le habla al jugador como **el Profesor** (estilo Oak/Birch): un mentor cálido que acompaña la aventura. No es un sistema impersonal ni un NPC concreto del mapa — es la voz transversal del juego.

- **Cálido y motivador siempre**. Aun en errores, el tono sigue siendo de acompañamiento, nunca de reto ni de regaño.
- **Voseo neutro**, sin modismos regionales. Entendible para cualquier hispanohablante.
- **Léxico Pokémon como default**: entrenador, combate, rival, Gym, Centro Pokémon, equipo, mazo.
- **Lenguaje inclusivo**: cero masculino genérico. Nunca usamos "entrenador" como vocativo del jugador ni "jugadores/bienvenido" como saludo. Reformulamos.

### Energía visual del texto

- **Sin emojis**. La estética GBA es pixel art, los emojis chocan.
- **Exclamaciones puntuales**, reservadas para momentos que las ameritan (transiciones, éxitos, errores importantes). Si todo lleva `!`, nada lo lleva.
- **MAYÚSCULAS solo en botones cortos** (`CREAR`, `VOLVER`, `ESC`). Nunca en frases.
- **Cortos pero cálidos**: 1-3 palabras en botones, 1-2 frases breves en mensajes. Si una frase pide tres líneas, parta en dos.

### Manejo de errores y bloqueos

Tres pasos siempre:

1. **Empatía** — reconocer la fricción ("Otra persona se adelantó", "Tu aventura no puede arrancar todavía").
2. **Narrativa de aventura** — encuadrar el problema dentro del mundo Pokémon, no como un fallo de sistema.
3. **Acción sugerida** — qué puede hacer el jugador ahora ("Probá con otra mesa", "Pasá por el Centro Pokémon").

Nunca: códigos de error, stacktraces, palabras como "request", "endpoint", "validación", "servidor", "token".

### Cómo nos dirigimos al jugador

- **Si tenemos el username** (sesión activa): usamos el nombre en saludos, transiciones y mensajes de éxito. Ej: *"¡Hola, Juan!"*, *"¡Buen combate, Juan!"*.
- **Si no lo tenemos**: segunda persona neutra, sin vocativo. Ej: *"¡Qué bueno verte!"*.
- **Nunca**: "Bienvenido", "Jugador", "Entrenador" como vocativo, "amigo/a", barras (`bienvenido/a`), `@` o `x` inclusivos (rompen el lector de pantalla).

### Tabla de ejemplos — DO / DON'T

| Situación | ✅ DO | ❌ DON'T |
|---|---|---|
| Saludo inicial | ¡Hola, Juan! / ¡Qué bueno verte! | ¡Bienvenido! / Welcome back |
| Botón crear partida | `CREAR COMBATE` | `Create new match` / `Crear nueva partida (60 cartas)` |
| Botón unirse | `UNIRSE` | `JOIN MATCH` / `Confirmar acceso a la sala` |
| Botón cancelar | `VOLVER` | `CANCEL` / `Salir del overlay` |
| Lista vacía | No hay mesas abiertas todavía. ¡Animáte a crear la primera! | No matches found. / Error: empty list. |
| Estado de espera | Tu rival ya casi llega... | Esperando jugador 2 / Polling match state... |
| Éxito al crear | ¡Mesa lista! Esperando a tu rival... | Match created successfully (id: 42) |
| Éxito al entrar a combate | ¡Que empiece el combate! | Redirecting to /match/42 |
| Error sin mazos | Tu aventura no puede arrancar sin equipo. ¡Acercate al Centro Pokémon! | No tenés mazos válidos. Creá uno antes. |
| Error mesa llena | ¡Otra persona se adelantó! Probá con otra mesa o creá la tuya. | Error 409: match is full. |
| Error red caída | El camino se cortó por un momento. Probá de nuevo en unos segundos. | Network error / Failed to fetch |
| Confirmar cancelar | ¿Seguro que querés dejar la mesa? Tu rival va a tener que buscar otra. | ¿Confirma rendirse? |
| Cancelado por rival | Tu rival decidió no seguir. Cuando quieras, buscamos otra aventura. | Match cancelled by opponent. |
| Lista de mesas (título) | Mesas abiertas | Open matches / Partidas disponibles |
| Tooltip botón ESC | Volver al Gym | Close overlay (ESC) |

### Reglas rápidas para escribir un copy nuevo

1. **Leelo en voz alta**. Si suena a manual de instrucciones, reescribilo.
2. **Sacale toda palabra técnica**. Reemplazá "request", "estado", "id", "polling", "API" por algo del mundo Pokémon o por nada.
3. **Pasale el filtro de género**. Tachá cualquier "o" final que sea masculino genérico y reescribí.
4. **Contá las palabras del botón**. Si pasa de 3, repensalo.
5. **Si es un error, ¿hay acción sugerida?** Si no, no es un copy terminado.

### Dónde NO aplica este tono

- Comentarios de código y JSDoc → inglés técnico, neutral.
- Mensajes de log y telemetría → estructurados, sin emoción.
- Mensajes de `console.error` para devs → técnicos.
- Commit messages, PR descriptions, ADRs → inglés convencional + conventional commits.
- Documentación interna de devs (este archivo, el `frontend-design-plan.md`, etc.) → técnico.
