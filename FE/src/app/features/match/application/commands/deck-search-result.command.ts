import type { DeckSearchResultAction, PlayerActionMessage, TargetRef } from '../../domain/player-action';
import type { PlayerActionCommand } from './player-action-command';

/**
 * #464 Cat. B — el atacante confirma las cartas elegidas de la búsqueda de
 * mazo (fase `AWAIT_DECK_SEARCH`). `attachTargets` solo es necesario cuando
 * `destination === 'ATTACH_TO_ANY'`; para HAND / BENCH va vacío.
 */
export class DeckSearchResultCommand implements PlayerActionCommand {
  readonly action: DeckSearchResultAction;

  constructor(selectedCardIds: string[], attachTargets: TargetRef[] = []) {
    this.action = { type: 'DECK_SEARCH_RESULT', selectedCardIds, attachTargets };
  }

  execute(send: (action: PlayerActionMessage) => void): void {
    send(this.action);
  }
}
