# MB-05 Action Panel Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Crear el componente `MatchActionPanel` con los botones "Terminar turno" y "Rendirse" (con modal de confirmación), posicionado entre el tablero y la mano del jugador.

**Architecture:** Componente standalone `MatchActionPanel` dentro de `match-board/action-panel/`. Inyecta `MatchBoardFacadeService` para leer `isMyTurn$` via `toSignal()`. Un signal local `surrenderDialogOpen` controla el modal. Se integra en `match-board.html` agregando una fila nueva al grid root.

**Tech Stack:** Angular 21+, TypeScript, SCSS con CSS custom properties, Jasmine/Karma, `<gba-button>`, `<gba-modal>`.

## Global Constraints

- Cero hex literales en SCSS — todo color via `var(--token)`.
- Reusar `<gba-button>` y `<gba-modal>` del design system; no crear componentes one-off.
- `ChangeDetectionStrategy.OnPush` en todos los componentes.
- Todos los elementos interactivos con `data-testid` para tests.
- Cobertura de tests: todos los criterios de aceptación de la issue cubiertos.
- Comandos de test: `Set-Location FE; $env:CHROME_BIN="C:\Program Files (x86)\Microsoft\Edge\Application\msedge.exe"; npx ng test --include="**/action-panel/**" --watch=false --browsers=ChromeHeadless`

---

## Archivos que se tocan

| Acción | Archivo |
|---|---|
| Crear | `FE/src/app/features/match/match-board/action-panel/action-panel.ts` |
| Crear | `FE/src/app/features/match/match-board/action-panel/action-panel.html` |
| Crear | `FE/src/app/features/match/match-board/action-panel/action-panel.scss` |
| Crear | `FE/src/app/features/match/match-board/action-panel/action-panel.spec.ts` |
| Modificar | `FE/src/app/features/match/match-board/match-board.ts` |
| Modificar | `FE/src/app/features/match/match-board/match-board.html` |
| Modificar | `FE/src/app/features/match/match-board/match-board.scss` |

---

## Task 1: Tests del componente MatchActionPanel

**Files:**
- Create: `FE/src/app/features/match/match-board/action-panel/action-panel.spec.ts`

**Interfaces:**
- Consumes: `MatchBoardFacadeService.isMyTurn$` (Observable<boolean>)
- Produces: nada — tests only

- [ ] **Step 1: Crear el archivo de tests**

Crear `FE/src/app/features/match/match-board/action-panel/action-panel.spec.ts` con este contenido:

```typescript
import { signal } from '@angular/core';
import { ComponentFixture, TestBed } from '@angular/core/testing';
import { of } from 'rxjs';

import { MatchBoardFacadeService } from '../match-board.facade';
import { MatchActionPanel } from './action-panel';

function setup(isMyTurn: boolean): ComponentFixture<MatchActionPanel> {
  const facade: Partial<MatchBoardFacadeService> = {
    isMyTurn$: of(isMyTurn),
  };

  TestBed.configureTestingModule({
    imports: [MatchActionPanel],
    providers: [
      { provide: MatchBoardFacadeService, useValue: facade },
    ],
  });

  const fixture = TestBed.createComponent(MatchActionPanel);
  fixture.detectChanges();
  return fixture;
}

const q = (fixture: ComponentFixture<MatchActionPanel>, testid: string): HTMLElement | null =>
  fixture.nativeElement.querySelector(`[data-testid="${testid}"]`);

const btn = (fixture: ComponentFixture<MatchActionPanel>, testid: string): HTMLButtonElement | null =>
  fixture.nativeElement.querySelector(`[data-testid="${testid}"] button`);

describe('MatchActionPanel (MB-05, #311)', () => {
  it('muestra el botón "Terminar turno" deshabilitado cuando no es mi turno', () => {
    const fixture = setup(false);
    expect(btn(fixture, 'action-panel-end-turn')?.disabled).toBeTrue();
  });

  it('muestra el botón "Terminar turno" habilitado cuando es mi turno', () => {
    const fixture = setup(true);
    expect(btn(fixture, 'action-panel-end-turn')?.disabled).toBeFalse();
  });

  it('el botón "Rendirse" siempre está habilitado sin importar el turno', () => {
    const fixture = setup(false);
    expect(btn(fixture, 'action-panel-surrender')?.disabled).toBeFalse();
  });

  it('el botón "Rendirse" también habilitado cuando es mi turno', () => {
    const fixture = setup(true);
    expect(btn(fixture, 'action-panel-surrender')?.disabled).toBeFalse();
  });

  it('el modal de rendición está cerrado al inicio', () => {
    const fixture = setup(false);
    expect(q(fixture, 'action-panel-surrender-modal')).toBeNull();
  });

  it('clickear "Rendirse" abre el modal de confirmación', () => {
    const fixture = setup(false);
    btn(fixture, 'action-panel-surrender')!.click();
    fixture.detectChanges();
    expect(q(fixture, 'action-panel-surrender-modal')).not.toBeNull();
  });

  it('clickear "Cancelar" dentro del modal lo cierra', () => {
    const fixture = setup(false);
    btn(fixture, 'action-panel-surrender')!.click();
    fixture.detectChanges();
    btn(fixture, 'action-panel-surrender-cancel')!.click();
    fixture.detectChanges();
    expect(q(fixture, 'action-panel-surrender-modal')).toBeNull();
  });
});
```

- [ ] **Step 2: Correr los tests para verificar que fallan (el componente no existe todavía)**

```powershell
Set-Location FE
$env:CHROME_BIN="C:\Program Files (x86)\Microsoft\Edge\Application\msedge.exe"
npx ng test --include="**/action-panel/**" --watch=false --browsers=ChromeHeadless
```

Resultado esperado: ERROR de compilación — `Cannot find module './action-panel'`. Eso está bien — confirma que los tests están escritos y que el componente aún no existe.

---

## Task 2: Implementar MatchActionPanel (TS + HTML + SCSS)

**Files:**
- Create: `FE/src/app/features/match/match-board/action-panel/action-panel.ts`
- Create: `FE/src/app/features/match/match-board/action-panel/action-panel.html`
- Create: `FE/src/app/features/match/match-board/action-panel/action-panel.scss`

**Interfaces:**
- Consumes: `MatchBoardFacadeService.isMyTurn$` (Observable<boolean>) — ya provisto via inject()
- Produces: selector `app-action-panel` para usar en `match-board.html`

- [ ] **Step 1: Crear action-panel.ts**

```typescript
import { ChangeDetectionStrategy, Component, inject, signal } from '@angular/core';
import { toSignal } from '@angular/core/rxjs-interop';

import { GbaButton } from '../../../../shared/ui-gba/gba-button/gba-button';
import { GbaModal } from '../../../../shared/ui-gba/gba-modal/gba-modal';
import { MatchBoardFacadeService } from '../match-board.facade';

@Component({
  selector: 'app-action-panel',
  imports: [GbaButton, GbaModal],
  templateUrl: './action-panel.html',
  styleUrl: './action-panel.scss',
  changeDetection: ChangeDetectionStrategy.OnPush,
})
export class MatchActionPanel {
  private readonly facade = inject(MatchBoardFacadeService);

  protected readonly isMyTurn = toSignal(this.facade.isMyTurn$, { initialValue: false });
  protected readonly surrenderDialogOpen = signal(false);

  protected openSurrenderDialog(): void {
    this.surrenderDialogOpen.set(true);
  }

  protected closeSurrenderDialog(): void {
    this.surrenderDialogOpen.set(false);
  }
}
```

- [ ] **Step 2: Crear action-panel.html**

```html
<div class="action-panel" data-testid="action-panel">
  <gba-button
    variant="primary"
    [disabled]="!isMyTurn()"
    data-testid="action-panel-end-turn"
  >Terminar turno</gba-button>

  <gba-button
    variant="standard"
    (pressed)="openSurrenderDialog()"
    data-testid="action-panel-surrender"
  >Rendirse</gba-button>
</div>

<gba-modal
  [open]="surrenderDialogOpen()"
  label="Confirmación de rendición"
  (closed)="closeSurrenderDialog()"
>
  <h2 class="action-panel__modal-title" data-testid="action-panel-surrender-modal">¿Abandonás el combate?</h2>
  <p class="action-panel__modal-body">Si te rendís, perdés la partida.</p>
  <div class="action-panel__modal-actions">
    <gba-button
      variant="standard"
      (pressed)="closeSurrenderDialog()"
      data-testid="action-panel-surrender-cancel"
    >Cancelar</gba-button>
    <gba-button
      variant="primary"
      (pressed)="closeSurrenderDialog()"
      data-testid="action-panel-surrender-confirm"
    >Rendirse</gba-button>
  </div>
</gba-modal>
```

- [ ] **Step 3: Crear action-panel.scss**

```scss
.action-panel {
  display: flex;
  justify-content: flex-end;
  align-items: center;
  gap: var(--space-3);
  padding: 0 var(--space-6);
}

.action-panel__modal-title {
  margin: 0 0 var(--space-3);
  color: var(--box-ink);
  font-size: var(--text-md);
}

.action-panel__modal-body {
  margin: 0 0 var(--space-4);
  color: var(--box-ink);
  font-size: var(--text-sm);
}

.action-panel__modal-actions {
  display: flex;
  justify-content: flex-end;
  gap: var(--space-3);
}
```

- [ ] **Step 4: Correr los tests**

```powershell
Set-Location FE
$env:CHROME_BIN="C:\Program Files (x86)\Microsoft\Edge\Application\msedge.exe"
npx ng test --include="**/action-panel/**" --watch=false --browsers=ChromeHeadless
```

Resultado esperado: 7 specs, 0 failures.

- [ ] **Step 5: Commit**

```
git add FE/src/app/features/match/match-board/action-panel/
git commit -m "feat(match): add MatchActionPanel component — MB-05 (#311)"
```

---

## Task 3: Integrar MatchActionPanel en el tablero

**Files:**
- Modify: `FE/src/app/features/match/match-board/match-board.ts`
- Modify: `FE/src/app/features/match/match-board/match-board.html`
- Modify: `FE/src/app/features/match/match-board/match-board.scss`

**Interfaces:**
- Consumes: `MatchActionPanel` (selector `app-action-panel`, sin inputs)
- Produces: panel visible entre el tablero y la mano en el layout del match board

- [ ] **Step 1: Agregar MatchActionPanel al array de imports en match-board.ts**

En `match-board.ts`, agregar el import del módulo:

```typescript
import { MatchActionPanel } from './action-panel/action-panel';
```

Y en el decorador `@Component`, agregar `MatchActionPanel` al array `imports`:

```typescript
imports: [
  GbaBox,
  GbaButton,
  GbaSlotEmpty,
  GbaTabs,
  MatchHpBar,
  MatchPlayerProfile,
  CardPreview,
  MatchEndOverlay,
  MatchActionPanel,   // <-- agregar esta línea
],
```

- [ ] **Step 2: Agregar `<app-action-panel>` en match-board.html**

En `match-board.html`, agregar entre `</section>` (el cierre de `match-board__board`) y `<button` (el toggle del panel lateral). Quedaría así:

```html
  </section>  <!-- cierre de match-board__board -->

  <app-action-panel
    class="match-board__actions"
    data-testid="match-board-actions"
  />

  <!-- Toggle del panel — solo visible en tablet/mobile (CSS). -->
  <button ...
```

- [ ] **Step 3: Agregar la fila del action panel en match-board.scss**

Hay dos cambios en `match-board.scss`:

**Cambio 1** — En `.match-board`, cambiar `grid-template-rows` de 2 a 3 filas:

Línea actual:
```scss
grid-template-rows: 1fr clamp(36px, 6vh, 56px);
```

Reemplazar por:
```scss
grid-template-rows: 1fr auto clamp(36px, 6vh, 56px);
```

**Cambio 2** — En `.match-board__hand`, cambiar `grid-area` de fila 2 a fila 3:

Línea actual:
```scss
grid-area: 2 / 1;
```

Reemplazar por:
```scss
grid-area: 3 / 1;
```

**Cambio 3** — Agregar la clase del action panel al final del archivo (antes del primer media query o al final del bloque de clases del root grid):

```scss
.match-board__actions {
  grid-area: 2 / 1;
}
```

- [ ] **Step 4: Verificar que compila sin errores**

```powershell
Set-Location FE
npx ng build --configuration development 2>&1 | Select-String -Pattern "error|warning" | Select-Object -First 20
```

Resultado esperado: sin errores de compilación.

- [ ] **Step 5: Correr todos los tests del match-board para verificar que no se rompió nada**

```powershell
Set-Location FE
$env:CHROME_BIN="C:\Program Files (x86)\Microsoft\Edge\Application\msedge.exe"
npx ng test --include="**/match-board/**" --watch=false --browsers=ChromeHeadless
```

Resultado esperado: todos los specs pasan (0 failures).

- [ ] **Step 6: Commit**

```
git add FE/src/app/features/match/match-board/match-board.ts
git add FE/src/app/features/match/match-board/match-board.html
git add FE/src/app/features/match/match-board/match-board.scss
git commit -m "feat(match): integrate action panel into match board layout — MB-05 (#311)"
```
