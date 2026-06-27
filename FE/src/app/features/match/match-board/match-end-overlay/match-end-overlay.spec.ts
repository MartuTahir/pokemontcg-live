import { ComponentFixture, TestBed } from '@angular/core/testing';
import { Router } from '@angular/router';
import { of } from 'rxjs';

import type { MatchEndReason } from '../../domain/match-state';
import type { MatchOutcome } from '../board.models';
import { MatchBoardFacadeService } from '../match-board.facade';
import { MatchEndOverlay } from './match-end-overlay';

interface SetupOptions {
  finished: boolean;
  outcome?: MatchOutcome | null;
  reason?: MatchEndReason;
  username?: string;
}

describe('MatchEndOverlay (MB-11, #308)', () => {
  let leaveMatch: jasmine.Spy;
  let router: jasmine.SpyObj<Router>;

  function setup(opts: SetupOptions): ComponentFixture<MatchEndOverlay> {
    leaveMatch = jasmine.createSpy('leaveMatch');
    router = jasmine.createSpyObj<Router>('Router', ['navigate']);
    router.navigate.and.resolveTo(true);

    const facade: Partial<MatchBoardFacadeService> = {
      isMatchFinished$: of(opts.finished),
      matchOutcome$: of(opts.outcome ?? null),
      matchEndReason$: of(opts.reason ?? null),
      myUsername$: of(opts.username ?? 'Ash'),
      leaveMatch,
    };

    TestBed.configureTestingModule({
      imports: [MatchEndOverlay],
      providers: [
        { provide: MatchBoardFacadeService, useValue: facade },
        { provide: Router, useValue: router },
      ],
    });

    const fixture = TestBed.createComponent(MatchEndOverlay);
    fixture.detectChanges();
    return fixture;
  }

  const q = (fixture: ComponentFixture<MatchEndOverlay>, testid: string): HTMLElement | null =>
    fixture.nativeElement.querySelector(`[data-testid="${testid}"]`);

  it('no muestra el overlay mientras la partida no terminó', () => {
    const fixture = setup({ finished: false, outcome: null });
    expect(q(fixture, 'match-end')).toBeNull();
  });

  it('al ganar muestra el título y un subtítulo con el nombre del jugador', () => {
    const fixture = setup({ finished: true, outcome: 'WIN', username: 'Ash' });
    expect(q(fixture, 'match-end-title')?.textContent).toContain('¡Ganaste!');
    expect(q(fixture, 'match-end-subtitle')?.textContent).toContain('Ash');
  });

  it('al perder muestra "Perdiste"', () => {
    const fixture = setup({ finished: true, outcome: 'LOSE' });
    expect(q(fixture, 'match-end-title')?.textContent).toContain('Perdiste');
  });

  it('narra la razón de fin desde la perspectiva del jugador', () => {
    const fixture = setup({ finished: true, outcome: 'LOSE', reason: 'SURRENDER' });
    expect(q(fixture, 'match-end-reason')?.textContent).toContain('Te rendiste.');
  });

  it('sin razón conocida no renderiza la línea de razón', () => {
    const fixture = setup({ finished: true, outcome: 'WIN', reason: null });
    expect(q(fixture, 'match-end-reason')).toBeNull();
  });

  it('"Volver al overworld" corta el match y navega reemplazando el historial', () => {
    const fixture = setup({ finished: true, outcome: 'WIN' });

    q(fixture, 'match-end-leave')!.querySelector('button')!.click();

    expect(leaveMatch).toHaveBeenCalledTimes(1);
    expect(router.navigate).toHaveBeenCalledWith(['/overworld'], { replaceUrl: true });
  });

  it('finished=true con outcome=null no renderiza contenido (muerte súbita intermedia, #489)', () => {
    const fixture = setup({ finished: true, outcome: null });
    expect(q(fixture, 'match-end')).toBeNull();
  });

  it('narra la razón SUDDEN_DEATH al ganador definitivo (#489)', () => {
    const fixture = setup({ finished: true, outcome: 'WIN', reason: 'SUDDEN_DEATH' });
    expect(q(fixture, 'match-end-reason')?.textContent).toContain('Ganaste la ronda de muerte súbita.');
  });
});
