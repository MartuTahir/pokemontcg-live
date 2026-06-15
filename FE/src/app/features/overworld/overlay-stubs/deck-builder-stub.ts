import { ChangeDetectionStrategy, Component, inject } from '@angular/core';

import { GameBridge } from '../../../core/services/game-bridge';
import { GbaModal } from '../../../shared/ui-gba/gba-modal/gba-modal';

/**
 * Placeholder del deck builder (FD-04, #228).
 *
 * Stub para wiring del shell; FD-20 (#243) entrega el deck builder real.
 */
@Component({
  selector: 'app-deck-builder-stub',
  imports: [GbaModal],
  template: `
    <gba-modal [open]="true" label="Deck builder (placeholder)" (closed)="onClose()">
      <h3>DECK BUILDER</h3>
      <p>Placeholder — FD-20 (#243) reemplaza esto.</p>
      <p><small>Apretá ESC o el botón ×.</small></p>
    </gba-modal>
  `,
  changeDetection: ChangeDetectionStrategy.OnPush,
})
export class DeckBuilderStub {
  private readonly bridge = inject(GameBridge);

  onClose(): void {
    this.bridge.closeDeckBuilder();
  }
}
