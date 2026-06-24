import type { BoardPosition, PlayerActionMessage } from '../../domain/player-action';
import { UseAbilityCommand } from './use-ability.command';

describe('UseAbilityCommand', () => {
  const source: BoardPosition = { slot: 'ACTIVE', benchIndex: 0 };

  it('construye un PlayerActionMessage con type USE_ABILITY y los args del constructor', () => {
    const cmd = new UseAbilityCommand(source, 'poison-fang');
    expect(cmd.action).toEqual({
      type: 'USE_ABILITY',
      source,
      abilityId: 'poison-fang',
    });
  });

  it('execute() llama send(this.action) una sola vez', () => {
    const cmd = new UseAbilityCommand(source, 'poison-fang');
    const send = jasmine.createSpy<(a: PlayerActionMessage) => void>('send');
    cmd.execute(send);
    expect(send).toHaveBeenCalledOnceWith(cmd.action);
  });
});
