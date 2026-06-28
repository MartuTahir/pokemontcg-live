import {
  ChangeDetectionStrategy,
  Component,
  computed,
  input,
  output,
} from '@angular/core';

import { GbaBox } from '../../../../shared/ui-gba/gba-box/gba-box';
import { GbaButton } from '../../../../shared/ui-gba/gba-button/gba-button';
import { GbaModal } from '../../../../shared/ui-gba/gba-modal/gba-modal';
import type { CardView } from '../board.models';

/**
 * Panel modal con todas las cartas de una pila de descarte. Dos modos:
 *  - **Lectura**: `eligibleIds === null` — todas las cartas se muestran
 *    decorativas. Al tocar una, se emite `previewRequested` para que el
 *    padre abra el card-preview ampliado (#441).
 *  - **Selección** (#402, Max Revive): `eligibleIds` es un array con los ids
 *    de cartas elegibles. Las que están en la lista se resaltan y son
 *    clickeables; las demás se atenúan y no responden al puntero. Al tocar
 *    una elegible se emite `cardSelected`. Las más recientes se muestran
 *    primero.
 */
@Component({
  selector: 'app-discard-preview',
  imports: [GbaModal, GbaBox, GbaButton],
  templateUrl: './discard-preview.html',
  styleUrl: './discard-preview.scss',
  changeDetection: ChangeDetectionStrategy.OnPush,
})
export class DiscardPreview {
  readonly open = input<boolean>(false);
  readonly pile = input<readonly CardView[]>([]);
  readonly ownerLabel = input<string>('jugador');
  /**
   * `null` = preview de solo lectura. Array (incluso vacío) = modo selección;
   * sólo las cartas cuyo id esté en la lista responden al click.
   */
  readonly eligibleIds = input<readonly string[] | null>(null);

  readonly closed = output<void>();
  /** #402 — emitido al elegir una carta elegible en modo selección. */
  readonly cardSelected = output<CardView>();
  /** #441 — emitido al tocar una carta en modo lectura para abrir el preview ampliado. */
  readonly previewRequested = output<CardView>();

  protected readonly orderedPile = computed<CardView[]>(() =>
    [...this.pile()].reverse(),
  );

  protected readonly title = computed(() => {
    const base = `Descarte de ${this.ownerLabel()} (${this.pile().length})`;
    return this.eligibleIds() === null ? base : `${base} — elegí una carta`;
  });

  protected readonly subtitle = computed(() => {
    const count = this.pile().length;
    if (this.eligibleIds() !== null) return `${count} carta${count !== 1 ? 's' : ''} — elegí una`;
    return `${count} carta${count !== 1 ? 's' : ''}`;
  });

  protected readonly selectionMode = computed<boolean>(
    () => this.eligibleIds() !== null,
  );

  private readonly eligibleSet = computed<ReadonlySet<string>>(
    () => new Set(this.eligibleIds() ?? []),
  );

  protected isEligible(cardId: string): boolean {
    return this.eligibleSet().has(cardId);
  }

  protected onClose(): void {
    this.closed.emit();
  }

  /**
   * En modo selección sólo emite si la carta es elegible. En modo lectura
   * emite `previewRequested` para que el padre abra el card-preview ampliado.
   */
  protected onCardClick(card: CardView): void {
    if (this.selectionMode()) {
      if (!this.isEligible(card.id)) return;
      this.cardSelected.emit(card);
      return;
    }
    this.previewRequested.emit(card);
  }
}
