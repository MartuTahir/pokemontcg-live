import { ChangeDetectionStrategy, Component, input, output } from '@angular/core';

export type GbaButtonVariant = 'standard' | 'primary' | 'close' | 'ghost-close' | 'danger';

/**
 * GBA button. Variants: `standard`, `primary` (gold gradient), `close` (×) y
 * `ghost-close` (× sin chrome para modales chromeless). Soporta `disabled`
 * (con tooltip explicativo — H5) y `loading` (spinner inline + aria-busy).
 * Touch target ≥ 44px (H7). Ver docs/design-system.md.
 */
@Component({
  selector: 'gba-button',
  imports: [],
  templateUrl: './gba-button.html',
  styleUrl: './gba-button.scss',
  changeDetection: ChangeDetectionStrategy.OnPush,
})
export class GbaButton {
  readonly variant = input<GbaButtonVariant>('standard');
  /** Native button type — set `submit` to drive a form's `(ngSubmit)`. */
  readonly type = input<'button' | 'submit'>('button');
  readonly disabled = input(false);
  readonly loading = input(false);
  /** Tooltip text — typically explains why the button is disabled (H5). */
  readonly hint = input<string>();
  readonly pressed = output<void>();

  onClick(): void {
    if (this.disabled() || this.loading()) {
      return;
    }
    this.pressed.emit();
  }
}
