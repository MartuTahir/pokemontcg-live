import {
  ChangeDetectionStrategy,
  Component,
  inject,
  signal,
} from '@angular/core';

import { InputAction } from '../../../core/input/input-action';
import { INPUT_STRATEGY } from '../../../core/input/input-strategy.token';
import { TouchInputStrategy } from '../../../core/input/touch-input.strategy';
import { GbaButton } from '../../../shared/ui-gba/gba-button/gba-button';
import {
  GbaDpad,
  GbaDpadDirection,
} from '../../../shared/ui-gba/gba-dpad/gba-dpad';

/**
 * Controles táctiles del overworld (FD-04, #228).
 *
 * Compone `<gba-dpad>` (cruz direccional) + 3 `<gba-button>` (A primary,
 * P standard, ESC close) y los cablea al `TouchInputStrategy` activo.
 *
 * Invariante: el componente se monta SOLO si `IS_TOUCH_PLATFORM === true`,
 * condición que también determina que el strategy inyectado sea de tipo
 * `TouchInputStrategy`. El cast del constructor es seguro bajo esa invariante;
 * el guard defensivo solo cubre el caso de montaje accidental fuera del shell.
 */
@Component({
  selector: 'app-touch-controls',
  imports: [GbaDpad, GbaButton],
  templateUrl: './touch-controls.html',
  styleUrl: './touch-controls.scss',
  changeDetection: ChangeDetectionStrategy.OnPush,
})
export class TouchControls {
  private readonly strategy: TouchInputStrategy | null;

  /** Direcciones del D-pad apretadas — feedback visual del `<gba-dpad>`. */
  readonly dpadActive = signal<ReadonlySet<GbaDpadDirection>>(new Set());

  constructor() {
    const strategy = inject(INPUT_STRATEGY);
    this.strategy = strategy instanceof TouchInputStrategy ? strategy : null;
  }

  onDpadPress(dir: GbaDpadDirection): void {
    this.dpadActive.update((set) => new Set(set).add(dir));
    this.strategy?.press(dir as InputAction);
  }

  onDpadRelease(dir: GbaDpadDirection): void {
    this.dpadActive.update((set) => {
      const next = new Set(set);
      next.delete(dir);
      return next;
    });
    this.strategy?.release(dir as InputAction);
  }

  /**
   * Acciones one-shot (A=interact, P=pokedex, ESC=esc). Usamos `pressed` de
   * `<gba-button>` (click semántico) y disparamos press+release inmediato:
   * alcanza para que `justPressed` quede true por un frame y `presses$` emita.
   */
  onActionPress(action: InputAction): void {
    if (!this.strategy) return;
    this.strategy.press(action);
    this.strategy.release(action);
  }
}
