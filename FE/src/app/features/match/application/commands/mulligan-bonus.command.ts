import type { MulliganBonusAction, PlayerActionMessage } from '../../domain/player-action';
import type { PlayerActionCommand } from './player-action-command';

export class MulliganBonusCommand implements PlayerActionCommand {
  readonly action: MulliganBonusAction;

  constructor(cardsToDraw: number) {
    this.action = { type: 'MULLIGAN_BONUS', cardsToDraw };
  }

  execute(send: (action: PlayerActionMessage) => void): void {
    send(this.action);
  }
}
