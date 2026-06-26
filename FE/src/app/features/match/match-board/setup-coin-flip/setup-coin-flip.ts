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

import { ChooseSideCommand } from '../../application/commands/choose-side.command';
import { PlayerActionService } from '../../application/player-action.service';
import { GbaBox } from '../../../../shared/ui-gba/gba-box/gba-box';
import { GbaButton } from '../../../../shared/ui-gba/gba-button/gba-button';
import { GbaModal } from '../../../../shared/ui-gba/gba-modal/gba-modal';
import { MatchBoardFacadeService } from '../match-board.facade';

const TIMEOUT_SECONDS = 15;

/**
 * Setup overlay RF-01a paso 1 — elección de cara/sello (#349).
 *
 * Solo visible para el jugador cuyo `youSlot === coinFlipChooserSlot` mientras
 * `setupPhase === 'COIN_FLIP_PENDING'`. Cuenta regresiva de 15 s; si se agota
 * el BE elige automáticamente.
 */
@Component({
  selector: 'app-setup-coin-flip',
  imports: [AsyncPipe, GbaModal, GbaBox, GbaButton],
  templateUrl: './setup-coin-flip.html',
  styleUrl: './setup-coin-flip.scss',
  changeDetection: ChangeDetectionStrategy.OnPush,
})
export class SetupCoinFlip implements OnInit, OnDestroy {
  private readonly facade = inject(MatchBoardFacadeService);
  private readonly actions = inject(PlayerActionService);
  private readonly destroyRef = inject(DestroyRef);

  protected readonly secondsLeft = signal(TIMEOUT_SECONDS);

  /** Visible solo para el jugador elegido para el flip. */
  protected readonly open$ = combineLatest([
    this.facade.setupPhase$,
    this.facade.coinFlipChooserSlot$,
    this.facade.youSlot$,
  ]).pipe(
    map(([phase, chooserSlot, youSlot]) =>
      phase === 'COIN_FLIP_PENDING' && chooserSlot === youSlot,
    ),
  );

  /** Visible para el jugador que espera mientras el rival elige. */
  protected readonly waiting$ = combineLatest([
    this.facade.setupPhase$,
    this.facade.coinFlipChooserSlot$,
    this.facade.youSlot$,
  ]).pipe(
    map(([phase, chooserSlot, youSlot]) =>
      phase === 'COIN_FLIP_PENDING' && chooserSlot !== null && chooserSlot !== youSlot,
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

  protected chooseHeads(): void {
    this.actions.dispatch(new ChooseSideCommand('HEADS'));
  }

  protected chooseTails(): void {
    this.actions.dispatch(new ChooseSideCommand('TAILS'));
  }

  private clearCountdown(): void {
    if (this.countdownHandle !== null) {
      clearInterval(this.countdownHandle);
      this.countdownHandle = null;
    }
  }
}
