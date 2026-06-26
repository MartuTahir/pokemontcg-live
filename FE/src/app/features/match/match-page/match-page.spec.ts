import { NO_ERRORS_SCHEMA, signal } from '@angular/core';
import { ComponentFixture, TestBed } from '@angular/core/testing';
import { ActivatedRoute, convertToParamMap } from '@angular/router';
import { BehaviorSubject, Subject } from 'rxjs';

import { MatchStateService } from '../../../core/services/match-state.service';
import { MatchPage } from './match-page';

class StubMatchState {
  readonly connect = jasmine.createSpy('connect');
  readonly disconnect = jasmine.createSpy('disconnect');
  readonly state = signal(null);
  readonly activeMatchId = signal<number | null>(null);
  readonly errors$ = new Subject<never>().asObservable();
}

describe('MatchPage (MB-12 shell)', () => {
  let fixture: ComponentFixture<MatchPage>;
  let matchState: StubMatchState;
  let paramMap$: BehaviorSubject<ReturnType<typeof convertToParamMap>>;

  beforeEach(() => {
    matchState = new StubMatchState();
    paramMap$ = new BehaviorSubject(convertToParamMap({ id: '42' }));

    TestBed.configureTestingModule({
      imports: [MatchPage],
      schemas: [NO_ERRORS_SCHEMA],
      providers: [
        { provide: MatchStateService, useValue: matchState },
        { provide: ActivatedRoute, useValue: { paramMap: paramMap$.asObservable() } },
      ],
    });
    fixture = TestBed.createComponent(MatchPage);
    fixture.detectChanges();
  });

  it('se monta y renderiza el banner y el board como hijos', () => {
    expect(fixture.componentInstance).toBeTruthy();
    expect(fixture.nativeElement.querySelector('app-match-reconnection-banner')).not.toBeNull();
    expect(fixture.nativeElement.querySelector('app-match-board')).not.toBeNull();
  });

  it('abre la conexión del WS con el :id de la ruta al inicializarse', () => {
    expect(matchState.connect).toHaveBeenCalledOnceWith(42);
  });

  it('no llama connect si el :id no es un número positivo', () => {
    matchState.connect.calls.reset();
    paramMap$.next(convertToParamMap({ id: 'abc' }));
    expect(matchState.connect).not.toHaveBeenCalled();

    paramMap$.next(convertToParamMap({ id: '0' }));
    expect(matchState.connect).not.toHaveBeenCalled();
  });

  it('reconecta cuando el :id de la ruta cambia', () => {
    matchState.connect.calls.reset();
    paramMap$.next(convertToParamMap({ id: '99' }));
    expect(matchState.connect).toHaveBeenCalledOnceWith(99);
  });

  it('cierra la conexión cuando el componente se destruye', () => {
    fixture.destroy();
    expect(matchState.disconnect).toHaveBeenCalledTimes(1);
  });
});
