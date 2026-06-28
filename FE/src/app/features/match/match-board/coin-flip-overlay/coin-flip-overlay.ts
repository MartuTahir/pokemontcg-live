import {
  ChangeDetectionStrategy,
  Component,
  DestroyRef,
  computed,
  inject,
  signal,
} from '@angular/core';
import { takeUntilDestroyed } from '@angular/core/rxjs-interop';
import { merge, timer } from 'rxjs';
import { map, switchMap } from 'rxjs/operators';

import { GbaModal } from '../../../../shared/ui-gba/gba-modal/gba-modal';
import { MatchBoardFacadeService } from '../match-board.facade';

const AUTO_DISMISS_MS = 2000;

@Component({
  selector: 'app-coin-flip-overlay',
  imports: [GbaModal],
  templateUrl: './coin-flip-overlay.html',
  styleUrl: './coin-flip-overlay.scss',
  changeDetection: ChangeDetectionStrategy.OnPush,
})
export class CoinFlipOverlay {
  private readonly facade = inject(MatchBoardFacadeService);
  private readonly destroyRef = inject(DestroyRef);

  protected readonly flipResults = signal<string[]>([]);
  protected readonly open = computed(() => this.flipResults().length > 0);

  constructor() {
    merge(
      this.facade.coinFlipForEffect$.pipe(map((e) => e.flipResults)),
      this.facade.coinFlipSetup$.pipe(map((e) => e.flipResults)),
    )
      .pipe(
        takeUntilDestroyed(this.destroyRef),
        switchMap((results) => {
          this.flipResults.set(results);
          return timer(AUTO_DISMISS_MS);
        }),
      )
      .subscribe(() => this.flipResults.set([]));
  }

  protected label(result: string): string {
    return result === 'HEADS' ? '¡Cara!' : '¡Cruz!';
  }

  protected imgSrc(result: string): string {
    return result === 'HEADS' ? 'assets/ui/coin/heads.png' : 'assets/ui/coin/tails.png';
  }
}
