import type { PlayerActionMessage } from '../../domain/player-action';
import { TakePrizeCommand } from './take-prize.command';

describe('TakePrizeCommand', () => {
  it('construye un PlayerActionMessage TAKE_PRIZE con prizeIndex', () => {
    const command = new TakePrizeCommand(3);

    expect(command.action).toEqual({ type: 'TAKE_PRIZE', prizeIndex: 3 });
  });

  it('execute envia la accion construida', () => {
    const command = new TakePrizeCommand(0);
    const send = jasmine.createSpy<(a: PlayerActionMessage) => void>('send');

    command.execute(send);

    expect(send).toHaveBeenCalledOnceWith({ type: 'TAKE_PRIZE', prizeIndex: 0 });
  });
});
