import type { PlayerActionMessage } from '../../domain/player-action';
import { PromoteCommand } from './promote.command';

describe('PromoteCommand', () => {
  it('construye un PlayerActionMessage PROMOTE con benchIndex', () => {
    const command = new PromoteCommand(2);

    expect(command.action).toEqual({ type: 'PROMOTE', benchIndex: 2 });
  });

  it('execute envia la accion construida', () => {
    const command = new PromoteCommand(1);
    const send = jasmine.createSpy<(a: PlayerActionMessage) => void>('send');

    command.execute(send);

    expect(send).toHaveBeenCalledOnceWith({ type: 'PROMOTE', benchIndex: 1 });
  });
});
