import { ChangeDetectionStrategy, Component, computed, input, output } from '@angular/core';

import { GbaEnergyIcon } from '../../../../shared/ui-gba/gba-energy-icon/gba-energy-icon';
import { GbaModal } from '../../../../shared/ui-gba/gba-modal/gba-modal';
import type { CardView } from '../board.models';
import { kindToLabel, normalizeElementType } from '../player-hand/hand-card/hand-card';

/**
 * Preview ampliado de carta. MB-01 dejó el esqueleto (overlay + cierre); MB-03
 * proyecta acá la `CardView` real: ícono de energía + nombre + tipo + PS si la
 * carta los declara. Cuando una pieza posterior agregue `imageUrl` al
 * `CardView`, el sprite XY1 reemplaza el marco placeholder en una sola
 * plantilla.
 *
 * Reusa `gba-modal` para el backdrop, ESC/click/× y chrome GBA (FD-02).
 */
@Component({
  selector: 'app-card-preview',
  imports: [GbaModal, GbaEnergyIcon],
  templateUrl: './card-preview.html',
  styleUrl: './card-preview.scss',
  changeDetection: ChangeDetectionStrategy.OnPush,
})
export class CardPreview {
  /** Controla la visibilidad del overlay. Lo maneja el tablero (MatchBoard). */
  readonly open = input(false);

  /** Carta a mostrar. `null` mientras no haya selección — render placeholder. */
  readonly card = input<CardView | null>(null);

  /** Se emite cuando el overlay pide cerrarse (ESC, click fuera, ×). */
  readonly closed = output<void>();

  protected readonly elementType = computed(() => {
    const value = this.card();
    return value ? normalizeElementType(value.elementType) : null;
  });

  protected readonly kindLabel = computed(() => {
    const value = this.card();
    return value ? kindToLabel(value.kind) : '';
  });

  onClose(): void {
    this.closed.emit();
  }
}
