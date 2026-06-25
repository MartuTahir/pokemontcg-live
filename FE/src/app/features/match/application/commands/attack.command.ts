import type { PlayerActionMessage, TargetRef } from '../../domain/player-action';
import type { PlayerActionCommand } from './player-action-command';

/**
 * GoF ConcreteCommand para la variante `ATTACK` del wire BE
 * (`PlayerActionMessage.Attack`, #216).
 */
export class AttackCommand implements PlayerActionCommand {
  readonly action: PlayerActionMessage;

  constructor(attackName: string, selectedTargets: readonly TargetRef[]) {
    this.action = { type: 'ATTACK', attackName, selectedTargets };
  }

  execute(send: (action: PlayerActionMessage) => void): void {
    send(this.action);
  }
}
