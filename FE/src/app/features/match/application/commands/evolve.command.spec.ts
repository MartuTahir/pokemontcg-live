import type { BoardPosition, PlayerActionMessage } from '../../domain/player-action';
import { EvolveCommand } from './evolve.command';

describe('EvolveCommand', () => {
  const target: BoardPosition = { slot: 'ACTIVE', benchIndex: 0 };

  it('construye un PlayerActionMessage con type EVOLVE y los args del constructor', () => {
    const cmd = new EvolveCommand('xy1-2', target);
    expect(cmd.action).toEqual({ type: 'EVOLVE', evolutionCardId: 'xy1-2', target });
  });

  it('execute() llama send(this.action) una sola vez', () => {
    const cmd = new EvolveCommand('xy1-2', target);
    const send = jasmine.createSpy<(a: PlayerActionMessage) => void>('send');
    cmd.execute(send);
    expect(send).toHaveBeenCalledOnceWith(cmd.action);
  });
});
