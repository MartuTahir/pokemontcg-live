import type { PlayerActionMessage } from '../../domain/player-action';
import type { PlayerActionCommand } from './player-action-command';

export class ChooseSideCommand implements PlayerActionCommand {
  readonly action: PlayerActionMessage;

  constructor(side: 'HEADS' | 'TAILS') {
    this.action = { type: 'CHOOSE_SIDE', side };
  }

  execute(send: (action: PlayerActionMessage) => void): void {
    send(this.action);
  }
}
