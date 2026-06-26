import {
  ChangeDetectionStrategy,
  Component,
  DestroyRef,
  inject,
  signal,
} from '@angular/core';
import { takeUntilDestroyed } from '@angular/core/rxjs-interop';
import { timer } from 'rxjs';
import { HttpErrorResponse } from '@angular/common/http';

import { DeckService } from '../../../../core/services/deck.service';
import { GameBridge } from '../../../../core/services/game-bridge';
import { CardCell } from '../../../../shared/components/card-cell/card-cell';
import { CardDetail } from '../../../../shared/components/card-detail/card-detail';
import { type Card } from '../../../../shared/models/card.model';
import { Deck, DeckDetail } from '../../../../shared/models/deck.model';
import { GbaButton } from '../../../../shared/ui-gba/gba-button/gba-button';
import { GbaConfirm } from '../../../../shared/ui-gba/gba-confirm/gba-confirm';

/** Total cards in a deck (sum of line quantities), for the detail header. */
function deckTotal(deck: DeckDetail): number {
  return deck.lines.reduce((sum, line) => sum + line.quantity, 0);
}

/**
 * Pokédex · Mis Mazos tab (FD-19). Lists the player's decks (read-only) and
 * lets them jump to the Centro Pokémon via {@link GameBridge.requestTeleport}.
 * Clicking a deck loads its detail ({@link DeckService.get}); editing lives in
 * the deck builder (FD-20).
 */
@Component({
  selector: 'app-pokedex-decks-tab',
  imports: [CardCell, CardDetail, GbaButton, GbaConfirm],
  templateUrl: './decks-tab.html',
  styleUrl: './decks-tab.scss',
  changeDetection: ChangeDetectionStrategy.OnPush,
})
export class PokedexDecksTab {
  private readonly decks = inject(DeckService);
  private readonly bridge = inject(GameBridge);
  private readonly destroyRef = inject(DestroyRef);

  protected readonly loading = signal(true);
  protected readonly error = signal(false);
  protected readonly list = signal<readonly Deck[]>([]);
  protected readonly focused = signal<DeckDetail | null>(null);
  protected readonly focusedCard = signal<Card | null>(null);
  protected readonly deletePending = signal(false);
  protected readonly deleteLoading = signal(false);
  protected readonly deleteSuccess = signal(false);
  protected readonly deleteError = signal<string | null>(null);

  constructor() {
    this.decks
      .list()
      .pipe(takeUntilDestroyed(this.destroyRef))
      .subscribe({
        next: (decks) => {
          this.list.set(decks);
          this.loading.set(false);
        },
        error: () => {
          this.error.set(true);
          this.loading.set(false);
        },
      });
  }

  protected open(deck: Deck): void {
    this.decks
      .get(deck.id)
      .pipe(takeUntilDestroyed(this.destroyRef))
      .subscribe({ next: (detail) => this.focused.set(detail) });
  }

  protected readonly deckTotal = deckTotal;

  protected focusCard(card: Card): void {
    this.focusedCard.set(card);
  }

  protected clearFocusedCard(): void {
    this.focusedCard.set(null);
  }

  protected back(): void {
    this.focused.set(null);
    this.focusedCard.set(null);
  }

  /** H3: closes the Pokédex and walks the trainer to the Centro Pokémon. */
  /** Opens the selected deck in the builder and closes the Pokédex overlay. */
  protected editFocused(): void {
    const deck = this.focused();
    if (deck === null) return;

    this.bridge.closePokedex();
    this.bridge.openDeckBuilder(deck.id, 'pokedex');
  }

  protected requestDelete(): void {
    this.deleteError.set(null);
    this.deletePending.set(true);
  }

  protected cancelDelete(): void {
    if (this.deleteSuccess()) {
      this.closeDeleteModal();
      return;
    }
    this.deleteError.set(null);
    this.deletePending.set(false);
  }

  protected confirmDelete(): void {
    const deck = this.focused();
    if (deck === null) return;

    this.deleteError.set(null);
    this.deleteLoading.set(true);
    this.decks
      .delete(deck.id)
      .pipe(takeUntilDestroyed(this.destroyRef))
      .subscribe({
        next: () => {
          this.deleteLoading.set(false);
          this.deleteSuccess.set(true);
          this.decks
            .list()
            .pipe(takeUntilDestroyed(this.destroyRef))
            .subscribe({ next: (decks) => this.list.set(decks) });
          timer(1500)
            .pipe(takeUntilDestroyed(this.destroyRef))
            .subscribe(() => this.closeDeleteModal());
        },
        error: (err: HttpErrorResponse) => {
          this.deleteLoading.set(false);
          const msg =
            err.status === 404
              ? 'El mazo no existe o ya fue eliminado.'
              : 'No pudimos eliminar el mazo. Intentá de nuevo.';
          this.deleteError.set(msg);
        },
      });
  }

  private closeDeleteModal(): void {
    this.deletePending.set(false);
    this.deleteSuccess.set(false);
    this.deleteError.set(null);
    this.back();
  }

  protected goToCentro(): void {
    this.bridge.closePokedex();
    this.bridge.requestTeleport('centro');
  }
}
