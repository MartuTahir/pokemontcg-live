import type { PlayerActionMessage, TargetRef } from '../../domain/player-action';
import type { PlayerActionCommand } from './player-action-command';

/**
 * GoF ConcreteCommand para la variante `PLAY_TRAINER` del wire BE
 * (`PlayerActionMessage.PlayTrainer`, #216).
 *
 * `discardTargetCardId` es opcional y solo lo usan las cartas que apuntan al
 * descarte propio (#402: Max Revive). `deckTargetCardIds` es opcional y solo
 * lo usan las cartas que eligen del mazo (#445: Great Ball / Professor's Letter).
 */
export class PlayTrainerCommand implements PlayerActionCommand {
  readonly action: PlayerActionMessage;

  constructor(
    trainerCardId: string,
    targets: readonly TargetRef[],
    discardTargetCardId?: string,
    deckTargetCardIds?: readonly string[],
  ) {
    this.action = {
      type: 'PLAY_TRAINER',
      trainerCardId,
      targets,
      ...(discardTargetCardId !== undefined ? { discardTargetCardId } : {}),
      ...(deckTargetCardIds?.length ? { deckTargetCardIds } : {}),
    };
  }

  execute(send: (action: PlayerActionMessage) => void): void {
    send(this.action);
  }
}
