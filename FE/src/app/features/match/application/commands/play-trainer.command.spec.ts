import type { PlayerActionMessage, TargetRef } from '../../domain/player-action';
import { PlayTrainerCommand } from './play-trainer.command';

describe('PlayTrainerCommand', () => {
  const targets: readonly TargetRef[] = [
    { ownerSlot: 1, position: { slot: 'BENCH', benchIndex: 3 } },
  ];

  it('construye un PlayerActionMessage con type PLAY_TRAINER y los args del constructor', () => {
    const cmd = new PlayTrainerCommand('xy1-tr-pokebola', targets);
    expect(cmd.action).toEqual({
      type: 'PLAY_TRAINER',
      trainerCardId: 'xy1-tr-pokebola',
      targets,
    });
  });

  it('execute() llama send(this.action) una sola vez', () => {
    const cmd = new PlayTrainerCommand('xy1-tr-pokebola', targets);
    const send = jasmine.createSpy<(a: PlayerActionMessage) => void>('send');
    cmd.execute(send);
    expect(send).toHaveBeenCalledOnceWith(cmd.action);
  });

  it('acepta una lista vacía de targets para Entrenadores sin selección', () => {
    const cmd = new PlayTrainerCommand('xy1-tr-globo', []);
    expect(cmd.action).toEqual({
      type: 'PLAY_TRAINER',
      trainerCardId: 'xy1-tr-globo',
      targets: [],
    });
  });
});
