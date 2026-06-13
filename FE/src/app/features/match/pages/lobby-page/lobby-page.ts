import { DatePipe } from '@angular/common';
import {
  ChangeDetectionStrategy,
  Component,
  DestroyRef,
  inject,
  signal,
} from '@angular/core';
import { takeUntilDestroyed } from '@angular/core/rxjs-interop';
import { Router, RouterLink } from '@angular/router';
import { switchMap, timer } from 'rxjs';

import { DeckService } from '../../../../core/services/deck.service';
import { MatchService } from '../../../../core/services/match.service';
import type { Deck } from '../../../../shared/models/deck.model';
import type { OpenMatch } from '../../../../shared/models/match.model';

/** How often the lobby refreshes the open-match list, in ms. Realtime is Fase 5. */
const POLL_INTERVAL_MS = 3000;

/** A legal deck holds exactly 60 cards (RF-04); only these can start a match. */
const LEGAL_DECK_SIZE = 60;

/**
 * Lobby (#127): the entry point to the match flow. Polls GET /matches/open every
 * {@link POLL_INTERVAL_MS} and lists the matches waiting for a second player.
 * The user can create a match with one of their legal decks, which navigates to
 * the waiting room (`/match/:id/waiting`). Joining an open match is wired in a
 * follow-up slice. The poll is torn down on destroy via takeUntilDestroyed, so
 * navigating away leaks nothing.
 */
@Component({
  selector: 'app-lobby-page',
  imports: [DatePipe, RouterLink],
  templateUrl: './lobby-page.html',
  styleUrl: './lobby-page.scss',
  changeDetection: ChangeDetectionStrategy.OnPush,
})
export class LobbyPage {
  private readonly matches = inject(MatchService);
  private readonly decksService = inject(DeckService);
  private readonly router = inject(Router);
  private readonly destroyRef = inject(DestroyRef);

  protected readonly openMatches = signal<OpenMatch[]>([]);
  protected readonly loading = signal(true);
  protected readonly error = signal(false);

  protected readonly decks = signal<Deck[]>([]);
  protected readonly pickingDeck = signal(false);
  protected readonly creating = signal(false);
  protected readonly createError = signal<string | null>(null);

  constructor() {
    timer(0, POLL_INTERVAL_MS)
      .pipe(
        switchMap(() => this.matches.listOpen()),
        takeUntilDestroyed(this.destroyRef),
      )
      .subscribe({
        next: (matches) => {
          this.openMatches.set(matches);
          this.loading.set(false);
          this.error.set(false);
        },
        error: () => {
          this.error.set(true);
          this.loading.set(false);
        },
      });

    this.decksService
      .list()
      .pipe(takeUntilDestroyed(this.destroyRef))
      .subscribe({ next: (decks) => this.decks.set(decks) });
  }

  /** A deck of exactly 60 cards is legal and may start a match (RF-04). */
  protected isComplete(deck: Deck): boolean {
    return deck.cardCount === LEGAL_DECK_SIZE;
  }

  /** Opens / closes the deck selector used to create a match. */
  protected toggleDeckPicker(): void {
    this.createError.set(null);
    this.pickingDeck.update((open) => !open);
  }

  /**
   * Creates a match with the chosen deck and, on success, navigates to the
   * waiting room. Ignores incomplete decks and concurrent clicks; a failure
   * surfaces an actionable message and keeps the user in the lobby (RNF-06).
   */
  protected createMatch(deck: Deck): void {
    if (this.creating() || !this.isComplete(deck)) {
      return;
    }
    this.creating.set(true);
    this.createError.set(null);
    this.matches
      .create(deck.id)
      .pipe(takeUntilDestroyed(this.destroyRef))
      .subscribe({
        next: (matchId) => void this.router.navigate(['/match', matchId, 'waiting']),
        error: () => {
          this.creating.set(false);
          this.createError.set(
            'No se pudo crear la partida. Intentá de nuevo.',
          );
        },
      });
  }
}
