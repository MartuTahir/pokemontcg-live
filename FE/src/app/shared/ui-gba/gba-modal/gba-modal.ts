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
  /**
   * Hides the outer box chrome (borde, fondo, sombra, inner border): el
   * backdrop sigue ahí, el × también, pero el "contenedor" se vuelve
   * transparente para que destaque el contenido proyectado. Útil cuando
   * el contenido aporta su propio surface (ej. FD-21 con panel interno
   * y tabs sobresalientes).
   */
  readonly chromeless = input(false);
  readonly closed = output<void>();

  @HostListener('document:keydown.escape', ['$event'])
  onEscape(event: KeyboardEvent): void {
    if (this.open()) {
      // stopPropagation prevents the event from reaching the window-level
      // KeyboardInputStrategy, which would otherwise trigger the shell's
      // ESC handler and open settings after the modal closes.
      event.stopPropagation();
      this.close();
    }
  }

  close(): void {
    this.closed.emit();
  }
}
