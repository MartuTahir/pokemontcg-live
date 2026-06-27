import type { PlayerActionMessage, TargetRef } from '../../domain/player-action';
import type { PlayerActionCommand } from './player-action-command';

/**
 * GoF ConcreteCommand para la variante `PLAY_TRAINER` del wire BE
 * (`PlayerActionMessage.PlayTrainer`, #216).
 *
 * `discardTargetCardId` es opcional y solo lo usan las cartas que apuntan al
 * descarte propio (#402: Max Revive). El resto de las cartas dejan ese campo
 * en `undefined` y el wire lo omite.
 */
export class PlayTrainerCommand implements PlayerActionCommand {
  readonly action: PlayerActionMessage;

  constructor(
    trainerCardId: string,
    targets: readonly TargetRef[],
    discardTargetCardId?: string,
  ) {
    this.action = {
      type: 'PLAY_TRAINER',
      trainerCardId,
      targets,
      ...(discardTargetCardId !== undefined ? { discardTargetCardId } : {}),
    };
  }

  execute(send: (action: PlayerActionMessage) => void): void {
    send(this.action);
  }
}
