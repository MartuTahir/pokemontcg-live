import {
  ComponentFixture,
  TestBed,
  discardPeriodicTasks,
  fakeAsync,
  tick,
} from '@angular/core/testing';
import {
  ActivatedRoute,
  Router,
  convertToParamMap,
  provideRouter,
} from '@angular/router';
import { of, throwError } from 'rxjs';

import { MatchService } from '../../../../core/services/match.service';
import {
  MatchNotFoundError,
  type MatchState,
} from '../../../../shared/models/match.model';
import { MatchWaitingPage } from './match-waiting-page';

describe('MatchWaitingPage (#128)', () => {
  let fixture: ComponentFixture<MatchWaitingPage>;
  let matches: jasmine.SpyObj<MatchService>;
  let router: Router;

  function configure(matchId = '5'): void {
    matches = jasmine.createSpyObj<MatchService>('MatchService', [
      'getState',
      'surrender',
    ]);
    TestBed.configureTestingModule({
      imports: [MatchWaitingPage],
      providers: [
        provideRouter([]),
        { provide: MatchService, useValue: matches },
        {
          provide: ActivatedRoute,
          useValue: { snapshot: { paramMap: convertToParamMap({ id: matchId }) } },
        },
      ],
    });
    router = TestBed.inject(Router);
    spyOn(router, 'navigate');
  }

  function build(): HTMLElement {
    fixture = TestBed.createComponent(MatchWaitingPage);
    fixture.detectChanges();
    return fixture.nativeElement as HTMLElement;
  }

  it('renderiza el indicador de espera en estado WAITING', fakeAsync(() => {
    configure();
    matches.getState.and.returnValue(of(state('WAITING')));

    const el = build();
    tick();
    fixture.detectChanges();

    expect(el.querySelector('[data-testid="waiting-indicator"]')).not.toBeNull();
    expect(router.navigate).not.toHaveBeenCalled();

    discardPeriodicTasks();
  }));

  it('navega a la partida cuando el polling detecta SETUP', fakeAsync(() => {
    configure('5');
    matches.getState.and.returnValues(of(state('WAITING')), of(state('SETUP')));

    build();
    tick(); // primer poll -> WAITING, sigue esperando
    tick(2000); // segundo poll -> SETUP
    fixture.detectChanges();

    expect(router.navigate).toHaveBeenCalledWith(['/match', 5]);

    discardPeriodicTasks();
  }));

  it('cancelar rinde la partida y vuelve al lobby', fakeAsync(() => {
    configure('5');
    matches.getState.and.returnValue(of(state('WAITING')));
    matches.surrender.and.returnValue(
      of({ id: 5, status: 'FINISHED' as const, winner: 2, endReason: 'SURRENDER' }),
    );

    const el = build();
    tick();

    el.querySelector<HTMLButtonElement>('[data-testid="cancel"]')!.click();
    fixture.detectChanges();

    expect(matches.surrender).toHaveBeenCalledWith(5);
    expect(router.navigate).toHaveBeenCalledWith(['/lobby']);

    discardPeriodicTasks();
  }));

  it('una partida inexistente (404) vuelve al lobby con aviso', fakeAsync(() => {
    configure('5');
    matches.getState.and.returnValue(throwError(() => new MatchNotFoundError()));

    build();
    tick();

    expect(router.navigate).toHaveBeenCalledWith(['/lobby'], {
      queryParams: { notice: 'match-cancelled' },
    });

    discardPeriodicTasks();
  }));
});

function state(status: MatchState['status']): MatchState {
  return { id: 5, status };
}
