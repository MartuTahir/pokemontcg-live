import {
  ChangeDetectionStrategy,
  Component,
  DestroyRef,
  inject,
  signal,
} from '@angular/core';
import { takeUntilDestroyed } from '@angular/core/rxjs-interop';

import { DeckService } from '../../../../core/services/deck.service';
import { GameBridge } from '../../../../core/services/game-bridge';
import { CardCell } from '../../../../shared/components/card-cell/card-cell';
import { CardDetail } from '../../../../shared/components/card-detail/card-detail';
import { type Card } from '../../../../shared/models/card.model';
import { Deck, DeckDetail } from '../../../../shared/models/deck.model';
import { GbaButton } from '../../../../shared/ui-gba/gba-button/gba-button';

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
  imports: [CardCell, CardDetail, GbaButton],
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

  protected goToCentro(): void {
    this.bridge.closePokedex();
    this.bridge.requestTeleport('centro');
  }
}
