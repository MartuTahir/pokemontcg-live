import type { BoardPosition, PlayerActionMessage } from '../../domain/player-action';
import type { PlayerActionCommand } from './player-action-command';

/**
 * GoF ConcreteCommand para la variante `ATTACH_ENERGY` del wire BE
 * (`PlayerActionMessage.AttachEnergy`, #216).
 */
export class AttachEnergyCommand implements PlayerActionCommand {
  readonly action: PlayerActionMessage;

  constructor(energyCardId: string, target: BoardPosition) {
    this.action = { type: 'ATTACH_ENERGY', energyCardId, target };
  }

  execute(send: (action: PlayerActionMessage) => void): void {
    send(this.action);
  }
}
