import { DatePipe } from '@angular/common';
import {
  ChangeDetectionStrategy,
  Component,
  DestroyRef,
  inject,
  signal,
} from '@angular/core';
import { takeUntilDestroyed } from '@angular/core/rxjs-interop';
import { switchMap, timer } from 'rxjs';

import { MatchService } from '../../../../core/services/match.service';
import type { OpenMatch } from '../../../../shared/models/match.model';

/** How often the lobby refreshes the open-match list, in ms. Realtime is Fase 5. */
const POLL_INTERVAL_MS = 3000;

/**
 * Lobby (#127): the entry point to the match flow. Polls GET /matches/open every
 * {@link POLL_INTERVAL_MS} and lists the matches waiting for a second player.
 * Creating a match and joining one are wired in follow-up slices; this slice
 * owns the listing and its loading / error / empty / data states. The poll is
 * torn down on destroy via takeUntilDestroyed, so navigating away leaks nothing.
 */
@Component({
  selector: 'app-lobby-page',
  imports: [DatePipe],
  templateUrl: './lobby-page.html',
  styleUrl: './lobby-page.scss',
  changeDetection: ChangeDetectionStrategy.OnPush,
})
export class LobbyPage {
  private readonly matches = inject(MatchService);
  private readonly destroyRef = inject(DestroyRef);

  protected readonly openMatches = signal<OpenMatch[]>([]);
  protected readonly loading = signal(true);
  protected readonly error = signal(false);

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
  }
}
