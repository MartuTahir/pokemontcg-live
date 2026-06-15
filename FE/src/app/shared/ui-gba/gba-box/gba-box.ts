import { ChangeDetectionStrategy, Component, input } from '@angular/core';

export type GbaBoxVariant = 'box' | 'modal';

/**
 * Base GBA surface (FireRed/LeafGreen message box): vertical gradient, 3px outer
 * border, doubled inner border (via `::before`) and a hard retro shadow.
 *
 * Wrapper for the rest of the GBA UI — `gba-modal` reuses it. See
 * docs/design-system.md. Content is projected with `<ng-content>`.
 */
@Component({
  selector: 'gba-box',
  imports: [],
  templateUrl: './gba-box.html',
  styleUrl: './gba-box.scss',
  changeDetection: ChangeDetectionStrategy.OnPush,
  host: {
    class: 'gba-box',
    '[class.gba-box--modal]': "variant() === 'modal'",
    '[class.gba-box--chromeless]': 'chromeless()',
  },
})
export class GbaBox {
  /** `box` for dialogs/cards, `modal` for the larger softer-radius surface. */
  readonly variant = input<GbaBoxVariant>('box');
  /**
   * Desactiva chrome (borde, fondo, sombra, inner border, padding) y deja
   * solo el slot de contenido. Útil cuando el host quiere usar gba-box
   * como wrapper neutral o cuando el contenido proyectado aporta su
   * propio surface.
   */
  readonly chromeless = input(false);
}
