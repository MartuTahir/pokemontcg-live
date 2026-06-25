import type { PlayerActionMessage, TargetRef } from '../../domain/player-action';
import type { PlayerActionCommand } from './player-action-command';

/**
 * GoF ConcreteCommand para la variante `PLAY_TRAINER` del wire BE
 * (`PlayerActionMessage.PlayTrainer`, #216).
 */
export class PlayTrainerCommand implements PlayerActionCommand {
  readonly action: PlayerActionMessage;

  constructor(trainerCardId: string, targets: readonly TargetRef[]) {
    this.action = { type: 'PLAY_TRAINER', trainerCardId, targets };
  }

  execute(send: (action: PlayerActionMessage) => void): void {
    send(this.action);
  }
}
