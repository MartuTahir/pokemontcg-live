import {
  ChangeDetectionStrategy,
  Component,
  DestroyRef,
  computed,
  inject,
  signal,
} from '@angular/core';
import { takeUntilDestroyed } from '@angular/core/rxjs-interop';
import { timer } from 'rxjs';
import { switchMap } from 'rxjs/operators';

import { GbaModal } from '../../../../shared/ui-gba/gba-modal/gba-modal';
import type { CoinFlipForEffectEvent } from '../../domain/match-event';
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

  protected readonly event = signal<CoinFlipForEffectEvent | null>(null);
  protected readonly open = computed(() => this.event() !== null);

  protected readonly results = computed(() => this.event()?.flipResults ?? []);

  constructor() {
    this.facade.coinFlipForEffect$
      .pipe(
        takeUntilDestroyed(this.destroyRef),
        switchMap((e) => {
          this.event.set(e);
          return timer(AUTO_DISMISS_MS);
        }),
      )
      .subscribe(() => this.event.set(null));
  }

  protected label(result: string): string {
    return result === 'HEADS' ? '¡Cara!' : '¡Cruz!';
  }

  protected imgSrc(result: string): string {
    return result === 'HEADS' ? 'assets/ui/coin/heads.png' : 'assets/ui/coin/tails.png';
  }
}
