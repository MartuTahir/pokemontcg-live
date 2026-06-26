import type { PlayerActionMessage } from '../../domain/player-action';
import type { PlayerActionCommand } from './player-action-command';

export class ConfirmPlacementCommand implements PlayerActionCommand {
  readonly action: PlayerActionMessage;

  constructor() {
    this.action = { type: 'CONFIRM_PLACEMENT' };
  }

  execute(send: (action: PlayerActionMessage) => void): void {
    send(this.action);
  }
}
