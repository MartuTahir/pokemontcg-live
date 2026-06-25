import type { BoardPosition, PlayerActionMessage } from '../../domain/player-action';
import { RetreatCommand } from './retreat.command';

describe('RetreatCommand', () => {
  const replacement: BoardPosition = { slot: 'BENCH', benchIndex: 1 };
  const energies: readonly string[] = ['xy1-en-fire-001', 'xy1-en-fire-002'];

  it('construye un PlayerActionMessage con type RETREAT y los args del constructor', () => {
    const cmd = new RetreatCommand(replacement, energies);
    expect(cmd.action).toEqual({
      type: 'RETREAT',
      replacement,
      energiesToDiscardIds: energies,
    });
  });

  it('execute() llama send(this.action) una sola vez', () => {
    const cmd = new RetreatCommand(replacement, energies);
    const send = jasmine.createSpy<(a: PlayerActionMessage) => void>('send');
    cmd.execute(send);
    expect(send).toHaveBeenCalledOnceWith(cmd.action);
  });

  it('acepta lista vacía para Pokémon con costo de retirada 0', () => {
    const cmd = new RetreatCommand(replacement, []);
    expect(cmd.action).toEqual({
      type: 'RETREAT',
      replacement,
      energiesToDiscardIds: [],
    });
  });
});
