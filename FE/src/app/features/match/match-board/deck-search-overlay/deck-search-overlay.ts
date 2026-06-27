import {
  ChangeDetectionStrategy,
  Component,
  computed,
  inject,
  signal,
} from '@angular/core';
import { toSignal } from '@angular/core/rxjs-interop';

import { DeckSearchResultCommand } from '../../application/commands/deck-search-result.command';
import { PlayerActionService } from '../../application/player-action.service';
import { GbaBox } from '../../../../shared/ui-gba/gba-box/gba-box';
import { GbaButton } from '../../../../shared/ui-gba/gba-button/gba-button';
import { GbaModal } from '../../../../shared/ui-gba/gba-modal/gba-modal';
import { cardImageUrl, MatchBoardFacadeService } from '../match-board.facade';

/**
 * #464 Cat. B — overlay de búsqueda de mazo (fase `AWAIT_DECK_SEARCH`).
 *
 * Solo visible para el atacante (el BE ya filtra: `pendingDeckSearch` es `null`
 * para el defensor). Muestra las cartas elegibles del mazo del atacante y le
 * permite seleccionar hasta `maxCount`. Al confirmar despacha
 * `DeckSearchResultCommand`; si el jugador no quiere elegir ninguna puede
 * confirmar con selección vacía.
 */
@Component({
  selector: 'app-deck-search-overlay',
  imports: [GbaModal, GbaBox, GbaButton],
  templateUrl: './deck-search-overlay.html',
  styleUrl: './deck-search-overlay.scss',
  changeDetection: ChangeDetectionStrategy.OnPush,
})
export class DeckSearchOverlay {
  private readonly facade = inject(MatchBoardFacadeService);
  private readonly actions = inject(PlayerActionService);

  protected readonly spec = toSignal(this.facade.pendingDeckSearch$, { initialValue: null });

  protected readonly open = computed(() => this.spec() !== null);

  /** IDs de cartas seleccionadas por el jugador. */
  protected readonly selectedIds = signal<Set<string>>(new Set());

  /** Cards a mostrar en el grid, enriquecidas con la imagen derivada del id. */
  protected readonly eligibleCards = computed(() => {
    const s = this.spec();
    if (!s) return [];
    return s.eligibleCardIds.map((id) => ({ id, imageUrl: cardImageUrl(id) }));
  });

  protected readonly maxCount = computed(() => this.spec()?.maxCount ?? 0);

  protected readonly selectedCount = computed(() => this.selectedIds().size);

  protected readonly canConfirm = computed(
    () => this.selectedIds().size <= this.maxCount(),
  );

  protected readonly title = computed(() => {
    const s = this.spec();
    if (!s) return '';
    const dest = s.destination;
    if (dest === 'HAND') return 'Buscá una carta en tu mazo';
    if (dest === 'BENCH') return 'Colocá una carta en tu banca';
    if (dest === 'ATTACH_TO_ANY') return 'Adjuntá una energía';
    return 'Elegí una carta de tu mazo';
  });

  protected readonly subtitle = computed(() => {
    const max = this.maxCount();
    const count = this.selectedCount();
    if (max === 0) return 'No hay cartas elegibles.';
    return `${count} / ${max} seleccionada${max === 1 ? '' : 's'}`;
  });

  protected toggleCard(id: string): void {
    const current = new Set(this.selectedIds());
    if (current.has(id)) {
      current.delete(id);
    } else if (current.size < this.maxCount()) {
      current.add(id);
    }
    this.selectedIds.set(current);
  }

  protected isSelected(id: string): boolean {
    return this.selectedIds().has(id);
  }

  protected onConfirm(): void {
    if (!this.canConfirm()) return;
    this.actions.dispatch(new DeckSearchResultCommand([...this.selectedIds()]));
    this.selectedIds.set(new Set());
  }
}
