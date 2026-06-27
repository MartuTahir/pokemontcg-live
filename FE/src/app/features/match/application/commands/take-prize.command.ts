import type { TakePrizeAction, PlayerActionMessage } from '../../domain/player-action';
import type { PlayerActionCommand } from './player-action-command';

/**
 * #409 — el atacante elige una carta de su pila de premios después de causar
 * un KO. El `prizeIndex` es la posición visual que tapeó. El BE valida y
 * mueve la carta a la mano; la pila se ve actualizada cuando llega el próximo
 * frame del state.
 */
export class TakePrizeCommand implements PlayerActionCommand {
  readonly action: TakePrizeAction;

  constructor(prizeIndex: number) {
    this.action = { type: 'TAKE_PRIZE', prizeIndex };
  }

  execute(send: (action: PlayerActionMessage) => void): void {
    send(this.action);
  }
}
