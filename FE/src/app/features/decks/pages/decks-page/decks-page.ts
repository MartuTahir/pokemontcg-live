import { DatePipe } from '@angular/common';
import {
  ChangeDetectionStrategy,
  Component,
  DestroyRef,
  inject,
  signal,
} from '@angular/core';
import { takeUntilDestroyed } from '@angular/core/rxjs-interop';
import { RouterLink } from '@angular/router';

import { DeckService } from '../../../../core/services/deck.service';
import type { Deck } from '../../../../shared/models/deck.model';

/** A legal deck holds exactly 60 cards (RF-04). */
const LEGAL_DECK_SIZE = 60;

/**
 * Deck list page (issue #71): the entry point to the deck builder. Lists the
 * user's decks via {@link DeckService.list} with create / edit / delete
 * actions. Presentation only — deck legality lives in the backend (RF-04);
 * the "completo" badge is a lightweight `cardCount === 60` hint derived from
 * the summary, not a full RF-04 validation.
 */
@Component({
  selector: 'app-decks-page',
  imports: [RouterLink, DatePipe],
  templateUrl: './decks-page.html',
  styleUrl: './decks-page.scss',
  changeDetection: ChangeDetectionStrategy.OnPush,
})
export class DecksPage {
  private readonly deckService = inject(DeckService);
  private readonly destroyRef = inject(DestroyRef);

  protected readonly decks = signal<Deck[]>([]);
  protected readonly loading = signal(true);
  protected readonly error = signal(false);
  /** Id of the deck pending delete confirmation, or null when none. */
  protected readonly pendingDelete = signal<number | null>(null);

  constructor() {
    this.load();
  }

  /** A deck of exactly 60 cards is complete (RF-04 size rule). */
  protected isComplete(deck: Deck): boolean {
    return deck.cardCount === LEGAL_DECK_SIZE;
  }

  protected askDelete(id: number): void {
    this.pendingDelete.set(id);
  }

  protected cancelDelete(): void {
    this.pendingDelete.set(null);
  }

  protected confirmDelete(id: number): void {
    this.deckService
      .delete(id)
      .pipe(takeUntilDestroyed(this.destroyRef))
      .subscribe({
        next: () => {
          this.pendingDelete.set(null);
          this.load();
        },
        error: () => this.error.set(true),
      });
  }

  private load(): void {
    this.loading.set(true);
    this.error.set(false);

    this.deckService
      .list()
      .pipe(takeUntilDestroyed(this.destroyRef))
      .subscribe({
        next: (decks) => {
          this.decks.set(decks);
          this.loading.set(false);
        },
        error: () => {
          this.error.set(true);
          this.loading.set(false);
        },
      });
  }
}
