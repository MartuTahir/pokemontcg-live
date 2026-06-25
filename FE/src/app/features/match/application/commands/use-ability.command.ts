import type { BoardPosition, PlayerActionMessage } from '../../domain/player-action';
import type { PlayerActionCommand } from './player-action-command';

/**
 * GoF ConcreteCommand para la variante `USE_ABILITY` del wire BE
 * (`PlayerActionMessage.UseAbility`, #216).
 */
export class UseAbilityCommand implements PlayerActionCommand {
  readonly action: PlayerActionMessage;

  constructor(source: BoardPosition, abilityId: string) {
    this.action = { type: 'USE_ABILITY', source, abilityId };
  }

  execute(send: (action: PlayerActionMessage) => void): void {
    send(this.action);
  }
}
