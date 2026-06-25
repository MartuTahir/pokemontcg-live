# Design: MB-05 — Panel de acciones contextual del turno

**Issue:** #311
**Fecha:** 2026-06-25
**Asignada:** DiscaJulieta

---

## Resumen

Panel de acciones ubicado entre el tablero y la mano del jugador. Muestra los botones disponibles para el turno activo. En esta issue solo se implementan "Terminar turno" y "Rendirse"; las acciones de juego (Atacar, Jugar carta, Retirarme) se dejan para MB-06.

---

## Arquitectura

Componente standalone `MatchActionPanel` (`app-action-panel`) dentro de:

```
FE/src/app/features/match/match-board/action-panel/
  action-panel.ts
  action-panel.html
  action-panel.scss
  action-panel.spec.ts
```

- Inyecta `MatchBoardFacadeService` directamente (mismo patrón que `MatchEndOverlay`, `CardPreview`).
- Convierte `isMyTurn$` a signal con `toSignal()`.
- Signal local `surrenderDialogOpen` controla el modal de confirmación.
- `ChangeDetectionStrategy.OnPush`.

---

## Layout

El panel se inserta en `match-board.html` entre `<section class="match-board__board">` y `<section class="match-board__hand">`:

```
┌─────────────────────────────────┐
│         Tablero (board)         │
├─────────────────────────────────┤
│  [Terminar turno]  [Rendirse]   │  ← app-action-panel
├─────────────────────────────────┤
│         Tu mano (hand)          │
└─────────────────────────────────┘
```

---

## Botones

| Botón | Variant | Habilitado | Acción al click |
|---|---|---|---|
| Terminar turno | `primary` | Solo si `isMyTurn()` | Sin lógica (MB-06) |
| Rendirse | `standard` | Siempre | Abre modal de confirmación |

Cuando no es el turno del jugador, ambos botones se muestran deshabilitados (sin mensaje ni texto extra).

---

## Modal de confirmación (Rendirse)

Usa `<gba-modal>` existente:
- **Título:** `¿Abandonás el combate?`
- **Texto:** `Si te rendís, perdés la partida.`
- **Botón Cancelar:** cierra el modal
- **Botón Rendirse:** por ahora solo cierra el modal (MB-06 conecta la acción real al backend)

---

## Estilos

- `display: flex`, `justify-content: flex-end`, `gap` con token de spacing.
- Todo color via `var(--token)` — cero hex literales.
- Sin `<gba-box>` propio; el componente hereda el fondo del tablero.
- Padding consistente con el resto del `match-board`.

---

## Tests (action-panel.spec.ts)

1. "Terminar turno" deshabilitado cuando `isMyTurn = false`
2. "Terminar turno" habilitado cuando `isMyTurn = true`
3. "Rendirse" siempre habilitado (independiente del turno)
4. Click en "Rendirse" abre el modal (`surrenderDialogOpen = true`)
5. Click en "Cancelar" dentro del modal lo cierra (`surrenderDialogOpen = false`)

---

## Dependencias

- Requiere: `MatchBoardFacadeService` (#307) — ya mergeado
- Se integra con: MB-06 (envío de acciones por WS) — pendiente
- Componentes DS reutilizados: `<gba-button>`, `<gba-modal>`

## Fuera de scope (esta issue)

- Botones Atacar, Jugar carta, Retirarme
- Conexión real al backend (MB-06)
- Lógica de habilitación por fase (MB-06)
