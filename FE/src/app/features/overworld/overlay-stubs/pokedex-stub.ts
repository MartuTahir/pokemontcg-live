import { ChangeDetectionStrategy, Component, inject } from '@angular/core';

import { GameBridge } from '../../../core/services/game-bridge';
import { GbaModal } from '../../../shared/ui-gba/gba-modal/gba-modal';

/**
 * Placeholder de la Pokédex (FD-04, #228).
 *
 * Stub mínimo para que el shell sea demoable end-to-end sin esperar a FD-19.
 * Cuando #238 entregue el overlay real, el shell hace swap del componente
 * en su `@if (bridge.pokedexOpen())`.
 */
@Component({
  selector: 'app-pokedex-stub',
  imports: [GbaModal],
  template: `
    <gba-modal [open]="true" label="Pokédex (placeholder)" (closed)="onClose()">
      <h3>POKÉDEX</h3>
      <p>Placeholder — FD-19 (#238) reemplaza esto con la overlay real.</p>
      <p><small>Apretá ESC o el botón ×.</small></p>
    </gba-modal>
  `,
  changeDetection: ChangeDetectionStrategy.OnPush,
})
export class PokedexStub {
  private readonly bridge = inject(GameBridge);

  onClose(): void {
    this.bridge.closePokedex();
  }
}
