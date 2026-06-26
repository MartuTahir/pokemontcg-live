# MB-10 Target Selection Modal Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Crear el componente `MatchTargetSelectionModal` — un modal GBA que lista targets válidos/inválidos para cartas Entrenador y emite el target confirmado hacia el padre.

**Architecture:** Componente standalone 100% presentacional. Recibe `open`, `cardName` y `targets` como `input()`, emite `targetSelected` y `cancelled` como `output()`. Un signal local `selectedRef` rastrea el target elegido. Se integra en `match-board` con señales placeholder que MB-06 completará.

**Tech Stack:** Angular 21+, TypeScript, SCSS con CSS custom properties, Jasmine/Karma, `<gba-modal>`, `<gba-button>`.

## Global Constraints

- Cero hex literales en SCSS — todo color via `var(--token)`.
- Reusar `<gba-modal>` y `<gba-button>` del design system.
- `ChangeDetectionStrategy.OnPush` en todos los componentes.
- Todos los elementos interactivos con `data-testid`.
- Test runner: `Set-Location "C:\Users\Hp 15-Ef2514\OneDrive\Escritorio\tpi-pokemon-2w2-04\FE"; $env:CHROME_BIN="C:\Program Files (x86)\Microsoft\Edge\Application\msedge.exe"; npx ng test --watch=false --browsers=ChromeHeadless`

---

## Archivos que se tocan

| Acción | Archivo |
|---|---|
| Modificar | `FE/src/app/features/match/match-board/board.models.ts` |
| Crear | `FE/src/app/features/match/match-board/target-selection-modal/target-selection-modal.ts` |
| Crear | `FE/src/app/features/match/match-board/target-selection-modal/target-selection-modal.html` |
| Crear | `FE/src/app/features/match/match-board/target-selection-modal/target-selection-modal.scss` |
| Crear | `FE/src/app/features/match/match-board/target-selection-modal/target-selection-modal.spec.ts` |
| Modificar | `FE/src/app/features/match/match-board/match-board.ts` |
| Modificar | `FE/src/app/features/match/match-board/match-board.html` |

---

## Task 1: Agregar TargetOption a board.models.ts

**Files:**
- Modify: `FE/src/app/features/match/match-board/board.models.ts`

**Interfaces:**
- Consumes: `TargetRef` de `FE/src/app/features/match/domain/player-action.ts`
- Produces: `TargetOption` — usada en Task 2 y Task 3

- [ ] **Step 1: Agregar el import y la interface**

En `FE/src/app/features/match/match-board/board.models.ts`, agregar al principio del archivo el import y al final la nueva interface:

```typescript
import type { TargetRef } from '../domain/player-action';
```

Y al final del archivo:

```typescript
/**
 * Opción de target para el modal de selección (MB-10). El padre arma esta
 * lista y la pasa al componente; este no conoce las reglas de validez.
 */
export interface TargetOption {
  readonly ref: TargetRef;
  readonly label: string;
  readonly valid: boolean;
  readonly invalidReason?: string;
}
```

- [ ] **Step 2: Verificar que compila**

```powershell
Set-Location "C:\Users\Hp 15-Ef2514\OneDrive\Escritorio\tpi-pokemon-2w2-04\FE"
npx ng build --configuration development 2>&1 | Select-String "error TS" | Select-Object -First 10
```

Resultado esperado: sin errores.

- [ ] **Step 3: Commit**

```
git add FE/src/app/features/match/match-board/board.models.ts
git commit -m "feat(match): add TargetOption to board models — MB-10 (#312)"
```

---

## Task 2: Tests del componente MatchTargetSelectionModal

**Files:**
- Create: `FE/src/app/features/match/match-board/target-selection-modal/target-selection-modal.spec.ts`

**Interfaces:**
- Consumes: `TargetOption` (Task 1), `TargetRef` de `domain/player-action.ts`
- Produces: archivo de tests — verifica el componente del Task 3

- [ ] **Step 1: Crear el archivo de tests**

Crear `FE/src/app/features/match/match-board/target-selection-modal/target-selection-modal.spec.ts`:

```typescript
import { ComponentFixture, TestBed } from '@angular/core/testing';

import type { TargetRef } from '../../domain/player-action';
import type { TargetOption } from '../board.models';
import { MatchTargetSelectionModal } from './target-selection-modal';

const REF_A: TargetRef = { ownerSlot: 1, position: { slot: 'ACTIVE', benchIndex: 0 } };
const REF_B: TargetRef = { ownerSlot: 2, position: { slot: 'ACTIVE', benchIndex: 0 } };
const REF_C: TargetRef = { ownerSlot: 1, position: { slot: 'BENCH', benchIndex: 0 } };

const VALID_A: TargetOption = { ref: REF_A, label: 'Bulbasaur · Planta', valid: true };
const VALID_C: TargetOption = { ref: REF_C, label: 'Charizard · Fuego', valid: true };
const INVALID_B: TargetOption = {
  ref: REF_B,
  label: 'Squirtle · Agua',
  valid: false,
  invalidReason: 'Sin energía',
};

function setup(opts: {
  open?: boolean;
  cardName?: string;
  targets?: TargetOption[];
} = {}): ComponentFixture<MatchTargetSelectionModal> {
  TestBed.configureTestingModule({ imports: [MatchTargetSelectionModal] });
  const fixture = TestBed.createComponent(MatchTargetSelectionModal);
  fixture.componentRef.setInput('open', opts.open ?? false);
  fixture.componentRef.setInput('cardName', opts.cardName ?? 'Poción');
  fixture.componentRef.setInput('targets', opts.targets ?? []);
  fixture.detectChanges();
  return fixture;
}

const q = (f: ComponentFixture<MatchTargetSelectionModal>, testid: string): HTMLElement | null =>
  f.nativeElement.querySelector(`[data-testid="${testid}"]`);

const nativeBtn = (f: ComponentFixture<MatchTargetSelectionModal>, testid: string): HTMLButtonElement | null =>
  f.nativeElement.querySelector(`[data-testid="${testid}"] button, button[data-testid="${testid}"]`);

describe('MatchTargetSelectionModal (MB-10, #312)', () => {
  it('no renderiza nada cuando open = false', () => {
    const f = setup({ open: false });
    expect(q(f, 'tsm-title')).toBeNull();
  });

  it('muestra el nombre de la carta en el subtítulo cuando open = true', () => {
    const f = setup({ open: true, cardName: 'Poción', targets: [VALID_A] });
    expect(q(f, 'tsm-card-name')?.textContent).toContain('Poción');
  });

  it('los targets con valid:true están habilitados', () => {
    const f = setup({ open: true, targets: [VALID_A] });
    const btn = f.nativeElement.querySelector('[data-testid="tsm-target-0"]') as HTMLButtonElement;
    expect(btn?.disabled).toBeFalse();
  });

  it('los targets con valid:false están deshabilitados', () => {
    const f = setup({ open: true, targets: [INVALID_B] });
    const btn = f.nativeElement.querySelector('[data-testid="tsm-target-0"]') as HTMLButtonElement;
    expect(btn?.disabled).toBeTrue();
  });

  it('el target inválido muestra invalidReason como tooltip (title)', () => {
    const f = setup({ open: true, targets: [INVALID_B] });
    const btn = f.nativeElement.querySelector('[data-testid="tsm-target-0"]') as HTMLButtonElement;
    expect(btn?.title).toBe('Sin energía');
  });

  it('"Confirmar" está deshabilitado sin target seleccionado', () => {
    const f = setup({ open: true, targets: [VALID_A] });
    expect(nativeBtn(f, 'tsm-confirm')?.disabled).toBeTrue();
  });

  it('clickear un target válido lo selecciona', () => {
    const f = setup({ open: true, targets: [VALID_A] });
    (f.nativeElement.querySelector('[data-testid="tsm-target-0"]') as HTMLButtonElement).click();
    f.detectChanges();
    const btn = f.nativeElement.querySelector('[data-testid="tsm-target-0"]') as HTMLButtonElement;
    expect(btn.classList).toContain('tsm__target--selected');
  });

  it('"Confirmar" se habilita al seleccionar un target válido', () => {
    const f = setup({ open: true, targets: [VALID_A] });
    (f.nativeElement.querySelector('[data-testid="tsm-target-0"]') as HTMLButtonElement).click();
    f.detectChanges();
    expect(nativeBtn(f, 'tsm-confirm')?.disabled).toBeFalse();
  });

  it('solo un target puede estar seleccionado a la vez', () => {
    const f = setup({ open: true, targets: [VALID_A, VALID_C] });
    (f.nativeElement.querySelector('[data-testid="tsm-target-0"]') as HTMLButtonElement).click();
    f.detectChanges();
    (f.nativeElement.querySelector('[data-testid="tsm-target-1"]') as HTMLButtonElement).click();
    f.detectChanges();
    const selected = f.nativeElement.querySelectorAll('.tsm__target--selected');
    expect(selected.length).toBe(1);
  });

  it('"Confirmar" emite targetSelected con el TargetRef correcto', () => {
    const f = setup({ open: true, targets: [VALID_A] });
    let emitted: TargetRef | undefined;
    f.componentInstance.targetSelected.subscribe((ref: TargetRef) => (emitted = ref));
    (f.nativeElement.querySelector('[data-testid="tsm-target-0"]') as HTMLButtonElement).click();
    f.detectChanges();
    nativeBtn(f, 'tsm-confirm')!.click();
    f.detectChanges();
    expect(emitted).toEqual(REF_A);
  });

  it('"Cancelar" emite cancelled', () => {
    const f = setup({ open: true, targets: [VALID_A] });
    let emitted = false;
    f.componentInstance.cancelled.subscribe(() => (emitted = true));
    nativeBtn(f, 'tsm-cancel')!.click();
    expect(emitted).toBeTrue();
  });

  it('muestra mensaje de advertencia cuando todos los targets son inválidos', () => {
    const f = setup({ open: true, targets: [INVALID_B] });
    expect(q(f, 'tsm-warning')).not.toBeNull();
  });

  it('no muestra advertencia cuando hay al menos un target válido', () => {
    const f = setup({ open: true, targets: [VALID_A, INVALID_B] });
    expect(q(f, 'tsm-warning')).toBeNull();
  });
});
```

- [ ] **Step 2: Correr tests para verificar que fallan (componente no existe aún)**

```powershell
Set-Location "C:\Users\Hp 15-Ef2514\OneDrive\Escritorio\tpi-pokemon-2w2-04\FE"
$env:CHROME_BIN="C:\Program Files (x86)\Microsoft\Edge\Application\msedge.exe"
npx ng test --watch=false --browsers=ChromeHeadless 2>&1 | Select-Object -Last 5
```

Resultado esperado: error de compilación — `Cannot find module './target-selection-modal'`. Confirma que los tests están escritos correctamente.

---

## Task 3: Implementar MatchTargetSelectionModal (TS + HTML + SCSS)

**Files:**
- Create: `FE/src/app/features/match/match-board/target-selection-modal/target-selection-modal.ts`
- Create: `FE/src/app/features/match/match-board/target-selection-modal/target-selection-modal.html`
- Create: `FE/src/app/features/match/match-board/target-selection-modal/target-selection-modal.scss`

**Interfaces:**
- Consumes: `TargetOption` (Task 1), `TargetRef` de `domain/player-action.ts`, `GbaModal`, `GbaButton`
- Produces: selector `app-target-selection-modal` con inputs `open`, `cardName`, `targets` y outputs `targetSelected`, `cancelled`

- [ ] **Step 1: Crear target-selection-modal.ts**

```typescript
import {
  ChangeDetectionStrategy,
  Component,
  computed,
  input,
  output,
  signal,
} from '@angular/core';

import { GbaButton } from '../../../../shared/ui-gba/gba-button/gba-button';
import { GbaModal } from '../../../../shared/ui-gba/gba-modal/gba-modal';
import type { TargetRef } from '../../domain/player-action';
import type { TargetOption } from '../board.models';

@Component({
  selector: 'app-target-selection-modal',
  imports: [GbaModal, GbaButton],
  templateUrl: './target-selection-modal.html',
  styleUrl: './target-selection-modal.scss',
  changeDetection: ChangeDetectionStrategy.OnPush,
})
export class MatchTargetSelectionModal {
  readonly open = input(false);
  readonly cardName = input('');
  readonly targets = input<TargetOption[]>([]);

  readonly targetSelected = output<TargetRef>();
  readonly cancelled = output<void>();

  protected readonly selectedRef = signal<TargetRef | null>(null);

  protected readonly allInvalid = computed(
    () => this.targets().length > 0 && this.targets().every((t) => !t.valid),
  );

  protected isSelected(target: TargetOption): boolean {
    const sel = this.selectedRef();
    if (!sel) return false;
    return (
      sel.ownerSlot === target.ref.ownerSlot &&
      sel.position.slot === target.ref.position.slot &&
      sel.position.benchIndex === target.ref.position.benchIndex
    );
  }

  protected selectTarget(target: TargetOption): void {
    this.selectedRef.set(target.ref);
  }

  onConfirm(): void {
    const ref = this.selectedRef();
    if (!ref) return;
    this.targetSelected.emit(ref);
    this.selectedRef.set(null);
  }

  onCancel(): void {
    this.selectedRef.set(null);
    this.cancelled.emit();
  }
}
```

- [ ] **Step 2: Crear target-selection-modal.html**

```html
<gba-modal
  [open]="open()"
  label="Selección de target"
  (closed)="onCancel()"
>
  <h2 class="tsm__title" data-testid="tsm-title">Elegí un target</h2>
  <p class="tsm__card-name" data-testid="tsm-card-name">Carta: {{ cardName() }}</p>

  <div class="tsm__targets">
    @for (target of targets(); track $index) {
      <button
        class="tsm__target"
        [class.tsm__target--selected]="isSelected(target)"
        [disabled]="!target.valid"
        [title]="target.valid ? '' : (target.invalidReason ?? '')"
        (click)="selectTarget(target)"
        [attr.data-testid]="'tsm-target-' + $index"
      >{{ target.label }}</button>
    }
  </div>

  @if (allInvalid()) {
    <p class="tsm__warning" data-testid="tsm-warning">
      No hay targets disponibles para esta carta.
    </p>
  }

  <div class="tsm__actions">
    <gba-button
      variant="standard"
      (pressed)="onCancel()"
      data-testid="tsm-cancel"
    >Cancelar</gba-button>
    <gba-button
      variant="primary"
      [disabled]="!selectedRef()"
      (pressed)="onConfirm()"
      data-testid="tsm-confirm"
    >Confirmar</gba-button>
  </div>
</gba-modal>
```

- [ ] **Step 3: Crear target-selection-modal.scss**

```scss
.tsm__title {
  margin: 0 0 var(--space-1);
  color: var(--box-ink);
  font-size: var(--text-md);
}

.tsm__card-name {
  margin: 0 0 var(--space-4);
  color: var(--ink-medium);
  font-size: var(--text-sm);
}

.tsm__targets {
  display: flex;
  flex-direction: column;
  gap: var(--space-2);
  margin-bottom: var(--space-4);
}

.tsm__target {
  display: flex;
  align-items: center;
  padding: var(--space-3) var(--space-4);
  font-family: var(--font-pixel);
  font-size: 11px;
  color: var(--box-ink);
  background: var(--box-bg-top);
  border: 2px solid var(--box-border);
  border-radius: var(--radius-btn);
  cursor: pointer;
  text-align: left;
  transition: border-color 0.08s ease;

  &:hover:not(:disabled) {
    border-color: var(--accent-blue);
  }

  &--selected {
    border-color: var(--accent-blue);
    background: var(--box-bg-mid, var(--box-bg-top));
  }

  &:disabled {
    opacity: 0.5;
    cursor: not-allowed;
  }
}

.tsm__warning {
  margin: 0 0 var(--space-4);
  color: var(--accent-red);
  font-size: var(--text-sm);
}

.tsm__actions {
  display: flex;
  justify-content: flex-end;
  gap: var(--space-3);
}
```

- [ ] **Step 4: Correr los tests**

```powershell
Set-Location "C:\Users\Hp 15-Ef2514\OneDrive\Escritorio\tpi-pokemon-2w2-04\FE"
$env:CHROME_BIN="C:\Program Files (x86)\Microsoft\Edge\Application\msedge.exe"
npx ng test --watch=false --browsers=ChromeHeadless 2>&1 | Select-Object -Last 5
```

Resultado esperado: `TOTAL: X SUCCESS` — todos los tests pasan incluidos los 13 nuevos de `MatchTargetSelectionModal`.

- [ ] **Step 5: Commit**

```
git add FE/src/app/features/match/match-board/target-selection-modal/
git commit -m "feat(match): add MatchTargetSelectionModal component with tests — MB-10 (#312)"
```

---

## Task 4: Integrar MatchTargetSelectionModal en el tablero

**Files:**
- Modify: `FE/src/app/features/match/match-board/match-board.ts`
- Modify: `FE/src/app/features/match/match-board/match-board.html`

**Interfaces:**
- Consumes: `MatchTargetSelectionModal` (selector `app-target-selection-modal`)
- Produces: modal disponible en el tablero, listo para que MB-06 conecte los signals

- [ ] **Step 1: Agregar import en match-board.ts**

Agregar el import al principio del archivo:

```typescript
import { MatchTargetSelectionModal } from './target-selection-modal/target-selection-modal';
```

Agregar `MatchTargetSelectionModal` al array `imports` del decorador:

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
  MatchActionPanel,
  MatchTargetSelectionModal,   // <-- agregar
],
```

Agregar los signals placeholder al cuerpo de la clase (MB-06 los llenará):

```typescript
readonly targetModalOpen = signal(false);
readonly targetModalCardName = signal('');
readonly targetModalTargets = signal<TargetOption[]>([]);
```

Y el import del tipo al tope del archivo:

```typescript
import type { TargetOption } from './board.models';
```

- [ ] **Step 2: Agregar `<app-target-selection-modal>` en match-board.html**

Al final de `match-board.html`, antes del cierre de `</main>`, agregar:

```html
  <app-target-selection-modal
    [open]="targetModalOpen()"
    [cardName]="targetModalCardName()"
    [targets]="targetModalTargets()"
    (targetSelected)="onTargetSelected($event)"
    (cancelled)="onTargetModalCancelled()"
  />
```

Y en `match-board.ts`, agregar los handlers en la clase:

```typescript
import type { TargetRef } from '../domain/player-action';

onTargetSelected(ref: TargetRef): void {
  // MB-06 conectará la acción real aquí
  this.targetModalOpen.set(false);
}

onTargetModalCancelled(): void {
  this.targetModalOpen.set(false);
}
```

- [ ] **Step 3: Correr todos los tests**

```powershell
Set-Location "C:\Users\Hp 15-Ef2514\OneDrive\Escritorio\tpi-pokemon-2w2-04\FE"
$env:CHROME_BIN="C:\Program Files (x86)\Microsoft\Edge\Application\msedge.exe"
npx ng test --watch=false --browsers=ChromeHeadless 2>&1 | Select-Object -Last 5
```

Resultado esperado: `TOTAL: X SUCCESS` — sin failures.

- [ ] **Step 4: Commit**

```
git add FE/src/app/features/match/match-board/match-board.ts
git add FE/src/app/features/match/match-board/match-board.html
git commit -m "feat(match): integrate target selection modal into match board — MB-10 (#312)"
```
