import type { PlayerActionMessage, TargetRef } from '../../domain/player-action';
import { AttackCommand } from './attack.command';

describe('AttackCommand', () => {
  const targets: readonly TargetRef[] = [
    { ownerSlot: 2, position: { slot: 'ACTIVE', benchIndex: 0 } },
  ];

  it('construye un PlayerActionMessage con type ATTACK y los args del constructor', () => {
    const cmd = new AttackCommand('fire-spin', targets);
    expect(cmd.action).toEqual({
      type: 'ATTACK',
      attackName: 'fire-spin',
      selectedTargets: targets,
    });
  });

  it('execute() llama send(this.action) una sola vez', () => {
    const cmd = new AttackCommand('fire-spin', targets);
    const send = jasmine.createSpy<(a: PlayerActionMessage) => void>('send');
    cmd.execute(send);
    expect(send).toHaveBeenCalledOnceWith(cmd.action);
  });

  it('acepta lista vacía cuando el ataque no requiere selección de target', () => {
    const cmd = new AttackCommand('tackle', []);
    expect(cmd.action).toEqual({
      type: 'ATTACK',
      attackName: 'tackle',
      selectedTargets: [],
    });
  });
});
