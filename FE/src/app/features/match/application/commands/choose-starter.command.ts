import type { PlayerActionMessage } from '../../domain/player-action';
import type { PlayerActionCommand } from './player-action-command';

export class ChooseStarterCommand implements PlayerActionCommand {
  readonly action: PlayerActionMessage;

  constructor(choice: 'SELF' | 'OPPONENT') {
    this.action = { type: 'CHOOSE_STARTER', choice };
  }

  execute(send: (action: PlayerActionMessage) => void): void {
    send(this.action);
  }
}
