import type { PromoteAction, PlayerActionMessage } from '../../domain/player-action';
import type { PlayerActionCommand } from './player-action-command';

export class PromoteCommand implements PlayerActionCommand {
  readonly action: PromoteAction;

  constructor(benchIndex: number) {
    this.action = { type: 'PROMOTE', benchIndex };
  }

  execute(send: (action: PlayerActionMessage) => void): void {
    send(this.action);
  }
}
