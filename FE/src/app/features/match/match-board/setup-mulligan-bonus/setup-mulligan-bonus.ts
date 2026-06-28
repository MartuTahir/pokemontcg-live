import {
  ChangeDetectionStrategy,
  Component,
  computed,
  inject,
  signal,
} from '@angular/core';
import { toSignal } from '@angular/core/rxjs-interop';

import { MulliganBonusCommand } from '../../application/commands/mulligan-bonus.command';
import { PlayerActionService } from '../../application/player-action.service';
import { GbaBox } from '../../../../shared/ui-gba/gba-box/gba-box';
import { GbaButton } from '../../../../shared/ui-gba/gba-button/gba-button';
import { GbaModal } from '../../../../shared/ui-gba/gba-modal/gba-modal';
import { MatchBoardFacadeService } from '../match-board.facade';

/**
 * Setup overlay del bono por mulligan del rival (RF-01a, #395).
 *
 * Solo visible para el jugador al que le corresponde robar cartas extra mientras
 * `setupPhase === 'MULLIGAN_BONUS_PENDING'` y `mulliganBonusAvailable > 0`.
 * Permite elegir cuántas cartas (0..N) robar y confirmar; tras confirmar muestra
 * la espera hasta que el BE/el otro jugador avancen.
 *
 * <p>La visibilidad se resuelve con `computed` (no con observables) para que el
 * cambio del signal local `chosen` re-evalúe los modales sin esperar otro frame
 * del WS — al confirmar, el overlay activo se reemplaza por el de espera.</p>
 */
@Component({
  selector: 'app-setup-mulligan-bonus',
  imports: [GbaModal, GbaBox, GbaButton],
  templateUrl: './setup-mulligan-bonus.html',
  styleUrl: './setup-mulligan-bonus.scss',
  changeDetection: ChangeDetectionStrategy.OnPush,
})
export class SetupMulliganBonus {
  private readonly facade = inject(MatchBoardFacadeService);
  private readonly actions = inject(PlayerActionService);

  /** `true` una vez que el jugador confirmó su elección. */
  protected readonly chosen = signal(false);

  /** Cantidad de cartas bonus elegidas (0..N). */
  protected readonly selected = signal(0);

  private readonly setupPhase = toSignal(this.facade.setupPhase$, { initialValue: null });

  /** Máximo que el viewer puede robar (`N`), o `null`/`0` si no le corresponde elegir. */
  protected readonly max = toSignal(this.facade.mulliganBonusAvailable$, { initialValue: null });

  /** Username del rival que sufrió el mulligan (alimenta el copy del overlay). */
  protected readonly opponentUsername = toSignal(this.facade.opponentUsername$, {
    initialValue: 'Rival',
  });

  /** Opciones del selector: `[0, 1, ..., N]`. */
  protected readonly options = computed(() =>
    Array.from({ length: (this.max() ?? 0) + 1 }, (_, n) => n),
  );

  /** Visible cuando le toca elegir y todavía no confirmó. */
  protected readonly open = computed(
    () =>
      this.setupPhase() === 'MULLIGAN_BONUS_PENDING' &&
      (this.max() ?? 0) > 0 &&
      !this.chosen(),
  );

  /** Visible mientras espera al BE/al rival tras confirmar. */
  protected readonly waiting = computed(
    () => this.setupPhase() === 'MULLIGAN_BONUS_PENDING' && this.chosen(),
  );

  protected selectAmount(n: number): void {
    this.selected.set(n);
  }

  protected onConfirm(): void {
    this.actions.dispatch(new MulliganBonusCommand(this.selected()));
    this.chosen.set(true);
  }
}
