import {
  ChangeDetectionStrategy,
  Component,
  DestroyRef,
  inject,
  signal,
} from '@angular/core';
import { takeUntilDestroyed } from '@angular/core/rxjs-interop';
import { ActivatedRoute, Router } from '@angular/router';
import { switchMap, takeWhile, timer } from 'rxjs';

import { MatchService } from '../../../../core/services/match.service';
import {
  MatchNotFoundError,
  type MatchStatus,
} from '../../../../shared/models/match.model';

/** How often the room re-checks the match state, in ms. Realtime is Fase 5. */
const POLL_INTERVAL_MS = 2000;

/**
 * Waiting room for the match creator (#128). While the match is WAITING it
 * polls GET /matches/{id}; as soon as the second player joins and the match
 * transitions to SETUP it navigates to the match screen (`/match/:id`).
 * Cancelling surrenders the match and returns to the lobby; a cancelled/missing
 * match (404) does the same with a notice. The poll is torn down on destroy via
 * takeUntilDestroyed, so navigating away leaks nothing.
 */
@Component({
  selector: 'app-match-waiting-page',
  imports: [],
  templateUrl: './match-waiting-page.html',
  styleUrl: './match-waiting-page.scss',
  changeDetection: ChangeDetectionStrategy.OnPush,
})
export class MatchWaitingPage {
  private readonly matches = inject(MatchService);
  private readonly router = inject(Router);
  private readonly route = inject(ActivatedRoute);
  private readonly destroyRef = inject(DestroyRef);

  protected readonly matchId = Number(this.route.snapshot.paramMap.get('id'));

  protected readonly status = signal<MatchStatus>('WAITING');
  protected readonly cancelling = signal(false);

  constructor() {
    timer(0, POLL_INTERVAL_MS)
      .pipe(
        switchMap(() => this.matches.getState(this.matchId)),
        // Keep polling while WAITING; emit the first non-WAITING state, then stop.
        takeWhile((state) => state.status === 'WAITING', true),
        takeUntilDestroyed(this.destroyRef),
      )
      .subscribe({
        next: (state) => {
          this.status.set(state.status);
          if (state.status === 'SETUP') {
            void this.router.navigate(['/match', this.matchId]);
          }
        },
        error: (err: unknown) => {
          if (err instanceof MatchNotFoundError) {
            void this.router.navigate(['/lobby'], {
              queryParams: { notice: 'match-cancelled' },
            });
          }
        },
      });
  }

  /** Cancels the match: surrenders it and returns to the lobby either way. */
  protected cancel(): void {
    if (this.cancelling()) {
      return;
    }
    this.cancelling.set(true);
    this.matches
      .surrender(this.matchId)
      .pipe(takeUntilDestroyed(this.destroyRef))
      .subscribe({
        next: () => void this.router.navigate(['/lobby']),
        error: () => void this.router.navigate(['/lobby']),
      });
  }
}
