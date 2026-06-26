import { ComponentFixture, TestBed } from '@angular/core/testing';
import { signal } from '@angular/core';
import { of } from 'rxjs';

import type { SetupPhase } from '../../domain/match-state';
import { MulliganBonusCommand } from '../../application/commands/mulligan-bonus.command';
import { PlayerActionService } from '../../application/player-action.service';
import { MatchBoardFacadeService } from '../match-board.facade';
import { SetupMulliganBonus } from './setup-mulligan-bonus';

interface SetupOptions {
  phase: SetupPhase | null;
  available?: number | null;
  opponent?: string;
}

describe('SetupMulliganBonus (RF-01a, #395)', () => {
  let dispatch: jasmine.Spy;

  function setup(opts: SetupOptions): ComponentFixture<SetupMulliganBonus> {
    dispatch = jasmine.createSpy('dispatch');

    const facade: Partial<MatchBoardFacadeService> = {
      setupPhase$: of(opts.phase),
      mulliganBonusAvailable$: of(opts.available ?? null),
      opponentUsername$: of(opts.opponent ?? 'Rival'),
    };

    const actions: Partial<PlayerActionService> = {
      dispatch,
      pending: signal(false).asReadonly(),
    };

    TestBed.configureTestingModule({
      imports: [SetupMulliganBonus],
      providers: [
        { provide: MatchBoardFacadeService, useValue: facade },
        { provide: PlayerActionService, useValue: actions },
      ],
    });

    const fixture = TestBed.createComponent(SetupMulliganBonus);
    fixture.detectChanges();
    return fixture;
  }

  const q = (
    fixture: ComponentFixture<SetupMulliganBonus>,
    testid: string,
  ): HTMLElement | null =>
    fixture.nativeElement.querySelector(`[data-testid="${testid}"]`);

  it('no se muestra fuera de MULLIGAN_BONUS_PENDING', () => {
    const fixture = setup({ phase: 'COIN_FLIP_PENDING', available: 3 });
    expect(q(fixture, 'setup-mulligan-bonus')).toBeNull();
  });

  it('no se muestra si mulliganBonusAvailable es null', () => {
    const fixture = setup({ phase: 'MULLIGAN_BONUS_PENDING', available: null });
    expect(q(fixture, 'setup-mulligan-bonus')).toBeNull();
  });

  it('no se muestra si mulliganBonusAvailable es 0', () => {
    const fixture = setup({ phase: 'MULLIGAN_BONUS_PENDING', available: 0 });
    expect(q(fixture, 'setup-mulligan-bonus')).toBeNull();
  });

  it('se muestra con N > 0 y ofrece opciones 0..N', () => {
    const fixture = setup({ phase: 'MULLIGAN_BONUS_PENDING', available: 3 });

    expect(q(fixture, 'setup-mulligan-bonus')).not.toBeNull();
    expect(q(fixture, 'setup-mulligan-bonus-opt-0')).not.toBeNull();
    expect(q(fixture, 'setup-mulligan-bonus-opt-3')).not.toBeNull();
    expect(q(fixture, 'setup-mulligan-bonus-opt-4')).toBeNull();
  });

  it('confirmar despacha MulliganBonusCommand con el número elegido', () => {
    const fixture = setup({ phase: 'MULLIGAN_BONUS_PENDING', available: 3 });

    q(fixture, 'setup-mulligan-bonus-opt-2')!.querySelector('button')!.click();
    fixture.detectChanges();
    q(fixture, 'setup-mulligan-bonus-confirm')!.querySelector('button')!.click();
    fixture.detectChanges();

    expect(dispatch).toHaveBeenCalledTimes(1);
    const command = dispatch.calls.mostRecent().args[0] as MulliganBonusCommand;
    expect(command).toBeInstanceOf(MulliganBonusCommand);
    expect(command.action).toEqual({ type: 'MULLIGAN_BONUS', cardsToDraw: 2 });
  });

  it('tras confirmar pasa al overlay de espera', () => {
    const fixture = setup({ phase: 'MULLIGAN_BONUS_PENDING', available: 3 });

    q(fixture, 'setup-mulligan-bonus-confirm')!.querySelector('button')!.click();
    fixture.detectChanges();

    expect(q(fixture, 'setup-mulligan-bonus')).toBeNull();
    expect(q(fixture, 'setup-mulligan-bonus-waiting')).not.toBeNull();
  });
});
