# Design System

Tokens UI, paleta, tipografía y componentes reutilizables del frontend Angular. La interfaz debe ser **funcional y usable en desktop y tablet**, accesible desde Chrome, Firefox, Safari y Edge (RNF-02).

> Este design system es **liviano**. El foco del TPI es funcionalidad, no branding. Lo importante es **consistencia visual + feedback claro al usuario**.

---

## Paleta

Inspirada en los tipos de energía del juego, pero adaptada a contraste de UI.

| Token | Valor | Uso |
|---|---|---|
| `--color-bg` | `#0F1419` | Fondo general (modo oscuro por default) |
| `--color-surface` | `#1A2027` | Tarjetas, panels |
| `--color-surface-elevated` | `#252D36` | Modales, dropdowns |
| `--color-text-primary` | `#E8E8E8` | Texto principal |
| `--color-text-secondary` | `#9CA3AF` | Texto secundario, hints |
| `--color-primary` | `#FFCB05` | Amarillo Pokémon — acciones primarias |
| `--color-primary-hover` | `#FFD42B` | Hover de primary |
| `--color-danger` | `#EE1515` | Rojo Pokémon — peligro, KO, errores |
| `--color-success` | `#46AB3A` | Verde — éxito, target válido, condición curada |
| `--color-warning` | `#F08030` | Naranja — Quemado, atención |
| `--color-info` | `#3B4CCA` | Azul Pokémon — info, hover de cartas |
| `--color-disabled` | `#4B5563` | Botones deshabilitados |
| `--color-border` | `#2D3748` | Bordes sutiles |

**Status colors** (consistentes con el juego):

| Condición | Color |
|---|---|
| `DORMIDO` | `#6B7280` (gris) |
| `QUEMADO` | `--color-warning` |
| `CONFUNDIDO` | `#A855F7` (violeta) |
| `PARALIZADO` | `#EAB308` (amarillo eléctrico) |
| `ENVENENADO` | `#A21CAF` (magenta) |

**Reglas**:

- **Nunca** HEX literal en componentes — usar `var(--color-xxx)` o un mapa en `src/styles/_tokens.scss`.
- **No light theme** — solo dark. Foco en jugabilidad nocturna.

---

## Tipografía

| Token | Valor |
|---|---|
| `--font-family-base` | `'Inter', system-ui, -apple-system, sans-serif` |
| `--font-family-display` | `'Russo One', 'Inter', sans-serif` (para títulos de partida, knockouts) |
| `--font-family-mono` | `'JetBrains Mono', monospace` (logs, IDs de cartas) |

| Escala | Tamaño | Uso |
|---|---|---|
| `--font-xs` | `12px` | Hints, contadores pequeños |
| `--font-sm` | `14px` | Texto secundario, labels |
| `--font-base` | `16px` | Cuerpo |
| `--font-lg` | `20px` | Subtítulos |
| `--font-xl` | `24px` | Títulos de zona |
| `--font-2xl` | `32px` | Título de pantalla |
| `--font-3xl` | `48px` | "¡KNOCKOUT!" y similar |

**Pesos**: 400 (regular), 600 (semibold), 700 (bold).

---

## Spacing

Sistema múltiplos de 4px:

| Token | Valor |
|---|---|
| `--space-1` | `4px` |
| `--space-2` | `8px` |
| `--space-3` | `12px` |
| `--space-4` | `16px` |
| `--space-6` | `24px` |
| `--space-8` | `32px` |
| `--space-12` | `48px` |
| `--space-16` | `64px` |

---

## Radii

| Token | Valor | Uso |
|---|---|---|
| `--radius-sm` | `4px` | Inputs, botones chicos |
| `--radius-md` | `8px` | Cards, paneles |
| `--radius-lg` | `12px` | Modales |
| `--radius-card` | `8px` | Cartas Pokémon en el tablero |

---

## Componentes reutilizables

Vivir en `frontend/src/app/shared/components/`. Cada uno con su carpeta + `*.component.ts` + `*.component.html` + `*.component.scss` + `*.component.spec.ts`.

### Obligatorios

- `<app-button>` — variantes: `primary | secondary | danger | ghost`. Estados `disabled`, `loading`.
- `<app-card>` — wrapper genérico de tarjeta.
- `<app-pokemon-card>` — representa una carta Pokémon en el tablero. Props: `card: Card`, `hp: number`, `damageCounters: number`, `status: StatusCondition[]`, `energies: Energy[]`, `tool: Card | null`, `selectable: boolean`, `target: boolean`. Eventos: `(click)`, `(dragstart)`, `(drop)`.
- `<app-energy-icon>` — ícono de tipo de energía (Fuego, Agua, Planta, etc.).
- `<app-status-badge>` — badge de condición especial.
- `<app-modal>` — wrapper genérico para diálogos (selección de target, confirmación de retiro, etc.).
- `<app-toast>` — notificaciones visuales no bloqueantes (toma de premio, knockout).
- `<app-log-entry>` — una entrada del log de partida.

### Patrones de feedback (RNF-06)

- **Botones deshabilitados** con tooltip que explique por qué (`"Ya unisté una Energía este turno"`, `"No es tu turno"`).
- **Highlight de targets válidos** con borde `--color-success` (3px) o glow.
- **Highlight de target rechazado** con shake animation + `--color-danger`.
- **Loading states** con spinner inline cuando se espera respuesta del backend.
- **Animaciones cortas** (≤ 250ms) en transiciones de estado para no demorar el juego.

---

## Drag & Drop

Recomendado: Angular CDK Drag and Drop (`@angular/cdk/drag-drop`).

**Acciones que requieren drag & drop**:

| Origen | Destino válido |
|---|---|
| Carta Pokémon Básico de la mano | Banca |
| Carta de Energía de la mano | Pokémon Activo o de la Banca propios |
| Carta de Herramienta de la mano | Pokémon propio sin Herramienta equipada |
| Carta de Entrenador con target | Pokémon o zona target válida |

**Pattern**: al iniciar drag, calcular y resaltar todos los targets válidos. Si el drop es inválido, snap-back con animación corta.

---

## Layout del tablero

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
│                                                              │
│ MANO (cartas tuyas, fanned)                                  │
├─────────────────────────────────────────────────────────────┤
│ LOG DE ACCIONES (lateral o inferior collapsible)             │
└─────────────────────────────────────────────────────────────┘
```

---

## Accesibilidad básica

- Contraste mínimo WCAG AA en todos los textos.
- Focus visible en todos los elementos interactivos.
- Drag & drop con alternativa de click-to-select-then-click-to-place para usuarios sin mouse.
- Mensajes de error legibles (no solo "Error 422").
