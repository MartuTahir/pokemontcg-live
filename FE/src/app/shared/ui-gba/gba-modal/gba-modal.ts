import { ChangeDetectionStrategy, Component, input, output } from '@angular/core';

import { GbaBox } from '../gba-box/gba-box';

/**
 * GBA modal — darkened full-screen overlay + centered `gba-box` (modal variant)
 * que NO aporta chrome propio: el contenido proyectado renderiza su × y su
 * surface. Para confirms "1 pregunta + N botones" usá `<gba-confirm>` antes
 * que armar el sándwich a mano. Ver docs/design-system.md.
 */
@Component({
  selector: 'gba-modal',
  imports: [GbaBox],
  templateUrl: './gba-modal.html',
  styleUrl: './gba-modal.scss',
  changeDetection: ChangeDetectionStrategy.OnPush,
})
export class GbaModal {
  readonly open = input(false);
  /** Accessible name for the dialog (aria-label). */
  readonly label = input<string>('Diálogo');
  readonly closed = output<void>();

  close(): void {
    this.closed.emit();
  }
}
