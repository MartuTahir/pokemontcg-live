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
import {
  MatchFullError,
  type OpenMatch,
} from '../../../../shared/models/match.model';

/** How often the lobby refreshes the open-match list, in ms. Realtime is Fase 5. */
const POLL_INTERVAL_MS = 3000;

/** A legal deck holds exactly 60 cards (RF-04); only these can start a match. */
const LEGAL_DECK_SIZE = 60;

/**
 * Lobby (#127): the entry point to the match flow. Polls GET /matches/open every
 * {@link POLL_INTERVAL_MS} and lists the matches waiting for a second player.
 * The user can create a match with one of their legal decks, or join an open
 * one — both pick a deck through the same selector and navigate to the waiting
 * room (`/match/:id/waiting`) on success. Joining a match that filled up first
 * (409) surfaces an actionable message (RNF-06). The poll is torn down on
 * destroy via takeUntilDestroyed, so navigating away leaks nothing.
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
  protected readonly busy = signal(false);
  protected readonly pickError = signal<string | null>(null);
  /** Match being joined, or null when the picker is in "create" mode. */
  protected readonly joinTargetId = signal<number | null>(null);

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

  /** Opens / closes the deck selector in "create a new match" mode. */
  protected toggleDeckPicker(): void {
    this.pickError.set(null);
    this.joinTargetId.set(null);
    this.pickingDeck.update((open) => !open);
  }

  /** Opens the deck selector in "join this match" mode. */
  protected startJoin(match: OpenMatch): void {
    this.pickError.set(null);
    this.joinTargetId.set(match.id);
    this.pickingDeck.set(true);
  }

  /**
   * Dispatches the chosen deck to create a new match or join the targeted one.
   * Ignores incomplete decks and concurrent clicks.
   */
  protected pickDeck(deck: Deck): void {
    if (this.busy() || !this.isComplete(deck)) {
      return;
    }
    const target = this.joinTargetId();
    if (target === null) {
      this.createMatch(deck.id);
    } else {
      this.joinMatch(target, deck.id);
    }
  }

  private createMatch(deckId: number): void {
    this.busy.set(true);
    this.pickError.set(null);
    this.matches
      .create(deckId)
      .pipe(takeUntilDestroyed(this.destroyRef))
      .subscribe({
        next: (matchId) => void this.router.navigate(['/match', matchId, 'waiting']),
        error: () => {
          this.busy.set(false);
          this.pickError.set('No se pudo crear la partida. Intentá de nuevo.');
        },
      });
  }

  private joinMatch(matchId: number, deckId: number): void {
    this.busy.set(true);
    this.pickError.set(null);
    this.matches
      .join(matchId, deckId)
      .pipe(takeUntilDestroyed(this.destroyRef))
      .subscribe({
        next: (id) => void this.router.navigate(['/match', id, 'waiting']),
        error: (err: unknown) => {
          this.busy.set(false);
          this.pickError.set(
            err instanceof MatchFullError
              ? 'La partida ya está completa. Probá con otra.'
              : 'No se pudo unir a la partida. Intentá de nuevo.',
          );
        },
      });
  }
}
