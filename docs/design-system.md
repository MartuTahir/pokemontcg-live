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
```

> **Estados deshabilitados** con tooltip que explica el porqué (`"No es tu turno"`, `"Ya uniste una Energía este turno"`) — **prevención de errores (H5)** + recuperación (H9).

### Chips / Pills

`background: #fff; border: 2px solid var(--box-border); border-radius: 999px; font: 9px Silkscreen`. Activos: se rellenan con el color de acento correspondiente.

### Inventario de componentes GBA

- `<gba-box>` — superficie de caja con doble borde (wrapper base de todo).
- `<gba-button>` — variantes `standard | primary | close`; estados `disabled`, `loading`.
- `<gba-chip>` — pill seleccionable.
- `<gba-dpad>` — cruz direccional GBA para input táctil (4 botones contiguos en grid 3×3). Inputs: `active: Set<'up'|'down'|'left'|'right'>`. Outputs: `press`, `release`. Reusa tokens `--box-bg-top/bottom`, `--box-border`, `--box-inner-border`, sombra retro `0 3px 0`, accent rojo en estado activo, focus `--accent-blue`. FD-04 / #228. *(H7)*
- `<gba-dialog>` — diálogo de NPC (typewriter + blip + tab).
- `<gba-modal>` — wrapper de modal (overlay + caja grande).
- `<gba-toast>` — notificación no bloqueante (premio, knockout). *(H1)*
- `<app-pokemon-card>` — carta en el tablero. Props: `card`, `hp`, `damageCounters`, `status[]`, `energies[]`, `tool`, `selectable`, `target`. Eventos: `(click)`, `(dragstart)`, `(drop)`.
- `<gba-energy-icon>` — ícono de tipo (recorta `type_status_icons`). *(H6)*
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

## Layout del tablero (responsive)

```
┌─────────────────────────────────────────────────────────────┐
│ HEADER — turno actual · fase · botón Finalizar Turno         │
├─────────────────────────────────────────────────────────────┤
│ ZONA OPONENTE                                                │
│  Mazo │ Banca (5 slots) │ Activo │ Descarte │ Premios (6)    │
├─────────────────────────────────────────────────────────────┤
│            ZONA COMPARTIDA — Estadio activo                  │
├─────────────────────────────────────────────────────────────┤
│ ZONA JUGADOR                                                 │
│  Premios (6) │ Descarte │ Activo │ Banca (5) │ Mazo          │
│ MANO (cartas tuyas, fanned)                                  │
├─────────────────────────────────────────────────────────────┤
│ LOG DE ACCIONES (lateral o inferior collapsible)             │
└─────────────────────────────────────────────────────────────┘
```

- **Desktop**: layout completo en pantalla.
- **Tablet**: zonas apiladas, mano con scroll horizontal.
- **Mobile**: tablero vertical, log collapsible, controles táctiles; mano como carrusel.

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
