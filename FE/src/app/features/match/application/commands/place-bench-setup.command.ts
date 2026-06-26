import type { PlayerActionMessage } from '../../domain/player-action';
import type { PlayerActionCommand } from './player-action-command';

export class PlaceBenchSetupCommand implements PlayerActionCommand {
  readonly action: PlayerActionMessage;

  constructor(cardId: string, benchIndex: number) {
    this.action = { type: 'PLACE_BENCH_SETUP', cardId, benchIndex };
  }

  execute(send: (action: PlayerActionMessage) => void): void {
    send(this.action);
  }
}
