import type { PlayerActionMessage } from '../../domain/player-action';
import { MulliganBonusCommand } from './mulligan-bonus.command';

describe('MulliganBonusCommand', () => {
  it('construye un PlayerActionMessage MULLIGAN_BONUS con cardsToDraw', () => {
    const command = new MulliganBonusCommand(2);

    expect(command.action).toEqual({ type: 'MULLIGAN_BONUS', cardsToDraw: 2 });
  });

  it('execute envia la accion construida', () => {
    const command = new MulliganBonusCommand(1);
    const send = jasmine.createSpy<(a: PlayerActionMessage) => void>('send');

    command.execute(send);

    expect(send).toHaveBeenCalledOnceWith({ type: 'MULLIGAN_BONUS', cardsToDraw: 1 });
  });
});
