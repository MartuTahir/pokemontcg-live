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

  /**
   * Cantidad de columnas para que TODAS las cartas entren en pantalla sin
   * scroll, achicándose proporcionalmente a medida que la pila crece.
   * `ceil(sqrt(n))` da una grilla cuadrada-ish: 1→1, 4→2, 9→3, 16→4, 25→5,
   * 36→6, 49→7, 60→8. El frame impone alto máximo y `1fr` reparte el ancho.
   */
  protected readonly gridColumns = computed<number>(() =>
    Math.max(1, Math.ceil(Math.sqrt(this.pile().length))),
  );

  protected onClose(): void {
    this.closed.emit();
  }

  protected onCardClick(card: CardView): void {
    this.previewRequested.emit(card);
  }
}
