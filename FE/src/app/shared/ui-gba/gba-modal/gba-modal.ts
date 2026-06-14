import { ChangeDetectionStrategy, Component, HostListener, input, output } from '@angular/core';

import { GbaBox } from '../gba-box/gba-box';
import { GbaButton } from '../gba-button/gba-button';

/**
 * GBA modal — darkened full-screen overlay + centered `gba-box` (modal variant).
 * Closes on ESC, overlay click and the × button. Reuses `gba-box`/`gba-button`
 * to avoid duplicating styles. See docs/design-system.md.
 */
@Component({
  selector: 'gba-modal',
  imports: [GbaBox, GbaButton],
  templateUrl: './gba-modal.html',
  styleUrl: './gba-modal.scss',
  changeDetection: ChangeDetectionStrategy.OnPush,
})
export class GbaModal {
  readonly open = input(false);
  /** Accessible name for the dialog (aria-label). */
  readonly label = input<string>('Diálogo');
  readonly closed = output<void>();

  @HostListener('document:keydown.escape')
  onEscape(): void {
    if (this.open()) {
      this.close();
    }
  }

  close(): void {
    this.closed.emit();
  }
}
