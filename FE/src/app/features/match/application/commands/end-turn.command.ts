import type { PlayerActionMessage } from '../../domain/player-action';
import type { PlayerActionCommand } from './player-action-command';

/**
 * GoF ConcreteCommand para la variante `END_TURN` del wire BE
 * (`PlayerActionMessage.EndTurn`, #216). Única acción sin payload.
 */
export class EndTurnCommand implements PlayerActionCommand {
  readonly action: PlayerActionMessage;

  constructor() {
    this.action = { type: 'END_TURN' };
  }

  execute(send: (action: PlayerActionMessage) => void): void {
    send(this.action);
  }
}
