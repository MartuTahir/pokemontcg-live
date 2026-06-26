import { AsyncPipe } from '@angular/common';
import {
  ChangeDetectionStrategy,
  Component,
  DestroyRef,
  OnDestroy,
  OnInit,
  inject,
  signal,
} from '@angular/core';
import { combineLatest, map } from 'rxjs';

import { ChooseStarterCommand } from '../../application/commands/choose-starter.command';
import { PlayerActionService } from '../../application/player-action.service';
import { GbaBox } from '../../../../shared/ui-gba/gba-box/gba-box';
import { GbaButton } from '../../../../shared/ui-gba/gba-button/gba-button';
import { GbaModal } from '../../../../shared/ui-gba/gba-modal/gba-modal';
import { MatchBoardFacadeService } from '../match-board.facade';

const TIMEOUT_SECONDS = 15;

/**
 * Setup overlay RF-01a paso 2 — el ganador de la moneda elige quién empieza (#349).
 *
 * Solo visible para el jugador cuyo `youSlot === coinFlipWinnerSlot` mientras
 * `setupPhase === 'CHOOSE_STARTER_PENDING'`. Cuenta regresiva de 15 s.
 */
@Component({
  selector: 'app-setup-choose-starter',
  imports: [AsyncPipe, GbaModal, GbaBox, GbaButton],
  templateUrl: './setup-choose-starter.html',
  styleUrl: './setup-choose-starter.scss',
  changeDetection: ChangeDetectionStrategy.OnPush,
})
export class SetupChooseStarter implements OnInit, OnDestroy {
  private readonly facade = inject(MatchBoardFacadeService);
  private readonly actions = inject(PlayerActionService);
  private readonly destroyRef = inject(DestroyRef);

  protected readonly secondsLeft = signal(TIMEOUT_SECONDS);

  /** Visible solo para el ganador del flip. */
  protected readonly open$ = combineLatest([
    this.facade.setupPhase$,
    this.facade.coinFlipWinnerSlot$,
    this.facade.youSlot$,
  ]).pipe(
    map(([phase, winnerSlot, youSlot]) =>
      phase === 'CHOOSE_STARTER_PENDING' && winnerSlot === youSlot,
    ),
  );

  /** Visible para el perdedor del flip mientras el rival decide quién empieza. */
  protected readonly waiting$ = combineLatest([
    this.facade.setupPhase$,
    this.facade.coinFlipWinnerSlot$,
    this.facade.youSlot$,
  ]).pipe(
    map(([phase, winnerSlot, youSlot]) =>
      phase === 'CHOOSE_STARTER_PENDING' && winnerSlot !== null && winnerSlot !== youSlot,
    ),
  );

  private countdownHandle: ReturnType<typeof setInterval> | null = null;

  ngOnInit(): void {
    this.countdownHandle = setInterval(() => {
      this.secondsLeft.update((s) => Math.max(0, s - 1));
    }, 1000);
    this.destroyRef.onDestroy(() => this.clearCountdown());
  }

  ngOnDestroy(): void {
    this.clearCountdown();
  }

  protected chooseSelf(): void {
    this.actions.dispatch(new ChooseStarterCommand('SELF'));
  }

  protected chooseOpponent(): void {
    this.actions.dispatch(new ChooseStarterCommand('OPPONENT'));
  }

  private clearCountdown(): void {
    if (this.countdownHandle !== null) {
      clearInterval(this.countdownHandle);
      this.countdownHandle = null;
    }
  }
}
