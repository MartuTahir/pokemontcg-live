import type { PlayerActionMessage } from '../../domain/player-action';
import { EndTurnCommand } from './end-turn.command';

describe('EndTurnCommand', () => {
  it('construye un PlayerActionMessage con type END_TURN sin payload', () => {
    const cmd = new EndTurnCommand();
    expect(cmd.action).toEqual({ type: 'END_TURN' });
  });

  it('execute() llama send(this.action) una sola vez', () => {
    const cmd = new EndTurnCommand();
    const send = jasmine.createSpy<(a: PlayerActionMessage) => void>('send');
    cmd.execute(send);
    expect(send).toHaveBeenCalledOnceWith(cmd.action);
  });
});
