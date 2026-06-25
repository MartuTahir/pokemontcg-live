import type { BoardPosition, PlayerActionMessage } from '../../domain/player-action';
import type { PlayerActionCommand } from './player-action-command';

/**
 * GoF ConcreteCommand para la variante `EVOLVE` del wire BE
 * (`PlayerActionMessage.Evolve`, #216).
 */
export class EvolveCommand implements PlayerActionCommand {
  readonly action: PlayerActionMessage;

  constructor(evolutionCardId: string, target: BoardPosition) {
    this.action = { type: 'EVOLVE', evolutionCardId, target };
  }

  execute(send: (action: PlayerActionMessage) => void): void {
    send(this.action);
  }
}
