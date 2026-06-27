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

import { GbaBox } from '../../../../shared/ui-gba/gba-box/gba-box';
import { GbaModal } from '../../../../shared/ui-gba/gba-modal/gba-modal';
import { MatchBoardFacadeService } from '../match-board.facade';

const AUTO_DISMISS_MS = 4000;

@Component({
  selector: 'app-sudden-death-overlay',
  imports: [GbaModal, GbaBox],
  templateUrl: './sudden-death-overlay.html',
  styleUrl: './sudden-death-overlay.scss',
  changeDetection: ChangeDetectionStrategy.OnPush,
})
export class SuddenDeathOverlay {
  private readonly facade = inject(MatchBoardFacadeService);
  private readonly destroyRef = inject(DestroyRef);

  protected readonly roundNumber = signal<number | null>(null);
  protected readonly open = computed(() => this.roundNumber() !== null);

  constructor() {
    this.facade.suddenDeathRound$
      .pipe(
        takeUntilDestroyed(this.destroyRef),
        switchMap((round) => {
          this.roundNumber.set(round);
          return timer(AUTO_DISMISS_MS);
        }),
      )
      .subscribe(() => this.roundNumber.set(null));
  }

  protected onClosed(): void {
    this.roundNumber.set(null);
  }
}
