import type { BoardPosition, PlayerActionMessage } from '../../domain/player-action';
import { AttachEnergyCommand } from './attach-energy.command';

describe('AttachEnergyCommand', () => {
  const target: BoardPosition = { slot: 'BENCH', benchIndex: 2 };

  it('construye un PlayerActionMessage con type ATTACH_ENERGY y los args del constructor', () => {
    const cmd = new AttachEnergyCommand('xy1-en-fire', target);
    expect(cmd.action).toEqual({
      type: 'ATTACH_ENERGY',
      energyCardId: 'xy1-en-fire',
      target,
    });
  });

  it('execute() llama send(this.action) una sola vez', () => {
    const cmd = new AttachEnergyCommand('xy1-en-fire', target);
    const send = jasmine.createSpy<(a: PlayerActionMessage) => void>('send');
    cmd.execute(send);
    expect(send).toHaveBeenCalledOnceWith(cmd.action);
  });
});
