import { ChangeDetectionStrategy, Component, inject } from '@angular/core';

import { GameBridge } from '../../../core/services/game-bridge';
import { GbaModal } from '../../../shared/ui-gba/gba-modal/gba-modal';

/**
 * Placeholder del overlay de matchmaking (FD-04, #228).
 *
 * Stub para wiring del shell; FD-21 (#229) entrega el overlay real (buscar /
 * crear / waiting).
 */
@Component({
  selector: 'app-matchmaking-stub',
  imports: [GbaModal],
  template: `
    <gba-modal [open]="true" label="Matchmaking (placeholder)" (closed)="onClose()">
      <h3>MATCHMAKING</h3>
      <p>Placeholder — FD-21 (#229) reemplaza esto.</p>
      <p><small>Apretá ESC o el botón ×.</small></p>
    </gba-modal>
  `,
  changeDetection: ChangeDetectionStrategy.OnPush,
})
export class MatchmakingStub {
  private readonly bridge = inject(GameBridge);

  onClose(): void {
    this.bridge.closeMatchmaking();
  }
}
