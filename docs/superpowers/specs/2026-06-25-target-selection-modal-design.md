# Design: MB-10 — Modal de selección de target para cartas Entrenador

**Issue:** #312
**Fecha:** 2026-06-25
**Asignada:** DiscaJulieta

---

## Resumen

Modal GBA que se abre cuando el jugador juega una carta Entrenador que requiere seleccionar un objetivo (Pokémon activo, banco, mano, mazo). Muestra la lista de targets con su estado (válido/inválido), permite seleccionar uno y confirmar. Si todos los targets son inválidos, muestra un mensaje de advertencia y deshabilita "Confirmar".

---

## Arquitectura

Componente standalone `MatchTargetSelectionModal` (`app-target-selection-modal`) dentro de:

```
FE/src/app/features/match/match-board/target-selection-modal/
  target-selection-modal.ts
  target-selection-modal.html
  target-selection-modal.scss
  target-selection-modal.spec.ts
```

- 100% presentacional — no inyecta el facade ni toca el estado del match.
- Recibe todo via `@Input()`, emite decisiones via `@Output()`.
- `ChangeDetectionStrategy.OnPush`.
- Usa `<gba-modal>` y `<gba-button>` del design system.

---

## Interface TargetOption

Nueva interface en `board.models.ts`:

```typescript
export interface TargetOption {
  readonly ref: TargetRef;         // lo que se envía al backend via MB-06
  readonly label: string;          // ej. "Bulbasaur · Planta"
  readonly valid: boolean;         // si el jugador puede seleccionarlo
  readonly invalidReason?: string; // tooltip cuando está deshabilitado
}
```

`TargetRef` ya existe en `domain/player-action.ts`.

---

## Inputs y Outputs

| Nombre | Tipo | Descripción |
|---|---|---|
| `open` | `boolean` | Controla si el modal está visible |
| `cardName` | `string` | Nombre de la carta Entrenador (aparece en el título) |
| `targets` | `TargetOption[]` | Lista de targets con su estado |
| `targetSelected` (output) | `TargetRef` | Emite el target confirmado por el jugador |
| `cancelled` (output) | `void` | Emite al cancelar o presionar ESC |

---

## Layout

```
┌─────────────────────────────────┐
│  ×   Elegí un target            │
│      Carta: Poción              │
├─────────────────────────────────┤
│  ● Bulbasaur · Planta           │  ← target válido, seleccionable
│  ● Charizard · Fuego            │  ← target válido
│  ○ Squirtle · Agua              │  ← deshabilitado + tooltip
├─────────────────────────────────┤
│  ⚠ No hay targets disponibles  │  ← solo si todos inválidos
├─────────────────────────────────┤
│         [Cancelar] [Confirmar]  │
└─────────────────────────────────┘
```

---

## Flujo de interacción

1. El jugador toca un target válido → queda seleccionado (resaltado con `var(--accent-blue)`)
2. Solo un target puede estar seleccionado a la vez
3. "Confirmar" está deshabilitado hasta que haya un target seleccionado
4. Al confirmar → emite `targetSelected` con el `TargetRef` del target elegido
5. "Cancelar" o ESC → emite `cancelled`, cierra sin acción
6. Si todos los targets son inválidos → mensaje de advertencia visible, "Confirmar" siempre deshabilitado

---

## Estilos

- Usa `<gba-modal>` como contenedor — sin superficie propia
- Cada target es un `<button>` nativo con clase `target-option`
- Target seleccionado: `border-color: var(--accent-blue)`
- Target deshabilitado: `opacity: 0.5`, tooltip via atributo `[title]`
- Mensaje de advertencia: `color: var(--accent-red)`
- Cero hex literales en SCSS

---

## Tests (target-selection-modal.spec.ts)

1. Con `open = false` no renderiza nada
2. Con `open = true` muestra el nombre de la carta en el título
3. Los targets con `valid: true` están habilitados
4. Los targets con `valid: false` están deshabilitados
5. El target deshabilitado muestra `invalidReason` como tooltip
6. Clickear un target válido lo marca como seleccionado
7. Solo un target puede estar seleccionado a la vez
8. "Confirmar" deshabilitado sin target seleccionado
9. "Confirmar" habilitado al seleccionar un target válido
10. Clickear "Confirmar" emite `targetSelected` con el `TargetRef` correcto
11. Clickear "Cancelar" emite `cancelled`
12. Si todos los targets tienen `valid: false` muestra mensaje de advertencia

---

## Dependencias

- Requiere: `MatchBoardFacadeService` (#307) — no se usa directamente, pero el padre lo necesita para armar los targets
- Se integra con: MB-06 (el padre conectará `targetSelected` al envío de `PlayTrainerAction`)
- Componentes DS reutilizados: `<gba-modal>`, `<gba-button>`
- Tipos reutilizados: `TargetRef` de `domain/player-action.ts`

## Fuera de scope (esta issue)

- Conexión real al backend (MB-06)
- Lógica de qué targets son válidos según la carta (backend)
- Integración con la mano del jugador (MB-03)
