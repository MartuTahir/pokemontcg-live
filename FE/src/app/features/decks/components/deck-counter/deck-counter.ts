import { ChangeDetectionStrategy, Component, computed, input } from '@angular/core';

import { DECK_SIZE } from '../../domain/deck-draft';

/**
 * Live counters of the deck draft (#72): total cards against the RF-04 target
 * of 60 and Basic Pokémon count. Pure presentation — the page computes the
 * numbers from the draft signals.
 */
@Component({
  selector: 'app-deck-counter',
  imports: [],
  templateUrl: './deck-counter.html',
  styleUrl: './deck-counter.scss',
  changeDetection: ChangeDetectionStrategy.OnPush,
})
export class DeckCounter {
  readonly total = input.required<number>();
  readonly basics = input.required<number>();

  protected readonly deckSize = DECK_SIZE;
  protected readonly complete = computed(() => this.total() === DECK_SIZE);
  protected readonly over = computed(() => this.total() > DECK_SIZE);
}
