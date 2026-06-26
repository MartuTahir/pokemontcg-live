import type { PlayerActionMessage } from '../../domain/player-action';
import type { PlayerActionCommand } from './player-action-command';

/**
 * GoF ConcreteCommand para la variante `PLACE_BASIC` del wire BE
 * (`PlayerActionMessage.PlaceBasic`, #216).
 */
export class PlaceBasicCommand implements PlayerActionCommand {
  readonly action: PlayerActionMessage;

  constructor(cardId: string, benchIndex: number) {
    this.action = { type: 'PLACE_BASIC', cardId, benchIndex };
  }

  execute(send: (action: PlayerActionMessage) => void): void {
    send(this.action);
  }
}
