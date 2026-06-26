import type { PlayerActionMessage } from '../../domain/player-action';
import type { PlayerActionCommand } from './player-action-command';

export class PlaceActiveSetupCommand implements PlayerActionCommand {
  readonly action: PlayerActionMessage;

  constructor(cardId: string) {
    this.action = { type: 'PLACE_ACTIVE_SETUP', cardId };
  }

  execute(send: (action: PlayerActionMessage) => void): void {
    send(this.action);
  }
}
