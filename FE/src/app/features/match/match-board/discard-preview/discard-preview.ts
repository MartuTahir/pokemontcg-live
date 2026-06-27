import {
  ChangeDetectionStrategy,
  Component,
  computed,
  input,
  output,
} from '@angular/core';

import { GbaModal } from '../../../../shared/ui-gba/gba-modal/gba-modal';
import type { CardView } from '../board.models';
import { HandCard } from '../player-hand/hand-card/hand-card';

/**
 * Panel modal con todas las cartas de una pila de descarte. Solo lectura por
 * defecto (la pila es información pública). Las cartas se muestran con la más
 * reciente primero.
 *
 * Hook para #402 (no implementado todavía): cuando llegue, `eligibleIds` pasa
 * de `null` a un array con los ids elegibles y el componente entra en modo
 * selección — las inelegibles se vuelven opacas, las elegibles emiten
 * `cardSelected` al tocarlas.
 */
@Component({
  selector: 'app-discard-preview',
  imports: [GbaModal, HandCard],
  templateUrl: './discard-preview.html',
  styleUrl: './discard-preview.scss',
  changeDetection: ChangeDetectionStrategy.OnPush,
})
export class DiscardPreview {
  readonly open = input<boolean>(false);
  readonly pile = input<readonly CardView[]>([]);
  readonly ownerLabel = input<string>('jugador');

  readonly closed = output<void>();
  readonly previewRequested = output<CardView>();

  protected readonly orderedPile = computed<CardView[]>(() =>
    [...this.pile()].reverse(),
  );

  protected readonly title = computed(
    () => `Descarte de ${this.ownerLabel()} (${this.pile().length})`,
  );

  protected readonly gridColumns = 4;

  protected onClose(): void {
    this.closed.emit();
  }

  protected onCardClick(card: CardView): void {
    this.previewRequested.emit(card);
  }
}
