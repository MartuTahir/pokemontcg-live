import type { PlayerActionMessage } from '../../domain/player-action';
import type { PlayerActionCommand } from './player-action-command';

describe('PlayerActionCommand — contract', () => {
  it('una implementación canónica llama send(this.action) una sola vez', () => {
    const action: PlayerActionMessage = { type: 'END_TURN' };
    const command: PlayerActionCommand = {
      action,
      execute: (send) => send(action),
    };

    const send = jasmine.createSpy<(a: PlayerActionMessage) => void>('send');
    command.execute(send);

    expect(send).toHaveBeenCalledOnceWith(action);
    expect(command.action).toBe(action);
  });
});
