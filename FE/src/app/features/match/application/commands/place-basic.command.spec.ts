import type { PlayerActionMessage } from '../../domain/player-action';
import { PlaceBasicCommand } from './place-basic.command';

describe('PlaceBasicCommand', () => {
  it('construye un PlayerActionMessage con type PLACE_BASIC, cardId y benchIndex', () => {
    const cmd = new PlaceBasicCommand('xy1-1', 3);
    expect(cmd.action).toEqual({ type: 'PLACE_BASIC', cardId: 'xy1-1', benchIndex: 3 });
  });

  it('execute() llama send(this.action) una sola vez', () => {
    const cmd = new PlaceBasicCommand('xy1-1', 0);
    const send = jasmine.createSpy<(a: PlayerActionMessage) => void>('send');
    cmd.execute(send);
    expect(send).toHaveBeenCalledOnceWith(cmd.action);
  });
});
