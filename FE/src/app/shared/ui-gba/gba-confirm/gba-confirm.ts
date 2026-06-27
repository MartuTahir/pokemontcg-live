import { ChangeDetectionStrategy, Component, input, output } from '@angular/core';

import { GbaBox } from '../gba-box/gba-box';
import { GbaButton } from '../gba-button/gba-button';
import { GbaModal } from '../gba-modal/gba-modal';

/**
 * GBA confirm dialog — helper para diálogos "1 pregunta + N botones"
 * (rendirse, borrar deck, salir sin guardar). Bundlea el sándwich
 * `gba-modal` + `gba-box variant="box"` + × `ghost-close` + slot de
 * acciones, así ninguna feature reinventa los tokens tipográficos,
 * paddings ni layout. Para overlays con layout interno propio
 * (tabs, formularios, listas) usá `<gba-modal>` directo.
 *
 * Inputs: `open`, `label` (aria), `title`, `body`.
 * Output: `closed` — emitido por ×, click en overlay o ESC.
 * Slot: `[actions]` para los botones del confirm.
 *
 * Ver docs/design-system.md.
 */
@Component({
  selector: 'gba-confirm',
  imports: [GbaModal, GbaBox, GbaButton],
  templateUrl: './gba-confirm.html',
  styleUrl: './gba-confirm.scss',
  changeDetection: ChangeDetectionStrategy.OnPush,
})
export class GbaConfirm {
  readonly open = input(false);
  readonly label = input<string>('Confirmación');
  readonly title = input<string>('');
  readonly body = input<string>('');
  readonly size = input<'default' | 'sm'>('default');
  readonly closed = output<void>();

  close(): void {
    this.closed.emit();
  }
}
