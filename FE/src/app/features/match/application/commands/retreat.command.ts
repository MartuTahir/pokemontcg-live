import type { BoardPosition, PlayerActionMessage } from '../../domain/player-action';
import type { PlayerActionCommand } from './player-action-command';

/**
 * GoF ConcreteCommand para la variante `RETREAT` del wire BE
 * (`PlayerActionMessage.Retreat`, #216).
 */
export class RetreatCommand implements PlayerActionCommand {
  readonly action: PlayerActionMessage;

  constructor(replacement: BoardPosition, energiesToDiscardIds: readonly string[]) {
    this.action = { type: 'RETREAT', replacement, energiesToDiscardIds };
  }

  execute(send: (action: PlayerActionMessage) => void): void {
    send(this.action);
  }
}
