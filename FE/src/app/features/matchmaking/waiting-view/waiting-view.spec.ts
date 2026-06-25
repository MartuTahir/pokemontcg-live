import { ComponentFixture, TestBed, fakeAsync, tick } from '@angular/core/testing';
import { provideHttpClient } from '@angular/common/http';
import { provideHttpClientTesting } from '@angular/common/http/testing';
import { Subject, of, throwError } from 'rxjs';

import { MatchService } from '../../../core/services/match.service';
import {
  MatchNotFoundError,
  type MatchState,
  type OpenMatch,
} from '../../../shared/models/match.model';

import { WaitingView } from './waiting-view';

describe('WaitingView (FD-21)', () => {
  let fixture: ComponentFixture<WaitingView>;

  function mockMatches(opens: OpenMatch[], stateStream$: Subject<MatchState>):
    jasmine.SpyObj<MatchService> {
    const spy = jasmine.createSpyObj<MatchService>('MatchService', [
      'listOpen',
      'getState',
      'surrender',
    ]);
    spy.listOpen.and.returnValue(of(opens));
    spy.getState.and.returnValue(stateStream$.asObservable());
    spy.surrender.and.returnValue(of({ id: 1, status: 'FINISHED', winner: 0, endReason: 'CANCELLED' }));
    return spy;
  }

  function mount(spy: jasmine.SpyObj<MatchService>, matchId: number): void {
    TestBed.configureTestingModule({
      imports: [WaitingView],
      providers: [
        provideHttpClient(),
        provideHttpClientTesting(),
        { provide: MatchService, useValue: spy },
      ],
    });
    fixture = TestBed.createComponent(WaitingView);
    fixture.componentRef.setInput('matchId', matchId);
    fixture.detectChanges();
  }

  function el(testId: string): HTMLElement | null {
    return fixture.nativeElement.querySelector(`[data-testid="${testId}"]`);
  }

  it('muestra username + nombre del mazo del creador de la mesa', fakeAsync(() => {
    const state$ = new Subject<MatchState>();
    const spy = mockMatches(
      [{ id: 1, creatorUsername: 'juan', deckId: 7, deckName: 'Charizard Burn', createdAt: '' }],
      state$,
    );

    mount(spy, 1);
    tick();
    fixture.detectChanges();

    expect(el('waiting-my-username')!.textContent!.trim()).toBe('juan');
    expect(el('waiting-deck')!.textContent).toContain('Charizard Burn');
  }));

  it('emite setupReady cuando el state pasa a SETUP', fakeAsync(() => {
    const state$ = new Subject<MatchState>();
    const spy = mockMatches([], state$);
    mount(spy, 42);

    const spyEvent = jasmine.createSpy('setupReady');
    fixture.componentInstance.setupReady.subscribe(spyEvent);

    tick();
    state$.next({ id: 42, status: 'SETUP' });
    fixture.detectChanges();

    expect(spyEvent).toHaveBeenCalledOnceWith(42);
  }));

  it('emite setupReady cuando el state salta directo a ACTIVE (auto-setup #319)', fakeAsync(() => {
    const state$ = new Subject<MatchState>();
    const spy = mockMatches([], state$);
    mount(spy, 42);

    const spyEvent = jasmine.createSpy('setupReady');
    fixture.componentInstance.setupReady.subscribe(spyEvent);

    tick();
    state$.next({ id: 42, status: 'ACTIVE' });
    fixture.detectChanges();

    expect(spyEvent).toHaveBeenCalledOnceWith(42);
  }));

  it('no emite setupReady mientras el state es WAITING', fakeAsync(() => {
    const state$ = new Subject<MatchState>();
    const spy = mockMatches([], state$);
    mount(spy, 42);

    const spyEvent = jasmine.createSpy('setupReady');
    fixture.componentInstance.setupReady.subscribe(spyEvent);

    tick();
    state$.next({ id: 42, status: 'WAITING' });
    fixture.detectChanges();

    expect(spyEvent).not.toHaveBeenCalled();
  }));

  it('emite cancelled al apretar CANCELAR (surrender ok)', fakeAsync(() => {
    const state$ = new Subject<MatchState>();
    const spy = mockMatches([], state$);
    mount(spy, 42);

    const spyEvent = jasmine.createSpy('cancelled');
    fixture.componentInstance.cancelled.subscribe(spyEvent);

    el('waiting-cancel')!.querySelector('button')!.click();
    tick();

    expect(spy.surrender).toHaveBeenCalledOnceWith(42);
    expect(spyEvent).toHaveBeenCalled();
  }));

  it('emite cancelled si la mesa fue borrada (404 en polling)', fakeAsync(() => {
    const spy = jasmine.createSpyObj<MatchService>('MatchService', [
      'listOpen',
      'getState',
      'surrender',
    ]);
    spy.listOpen.and.returnValue(of([]));
    spy.getState.and.returnValue(throwError(() => new MatchNotFoundError()));
    spy.surrender.and.returnValue(
      of({ id: 42, status: 'FINISHED', winner: 0, endReason: 'CANCELLED' }),
    );

    mount(spy, 42);

    const spyEvent = jasmine.createSpy('cancelled');
    fixture.componentInstance.cancelled.subscribe(spyEvent);

    tick();

    expect(spyEvent).toHaveBeenCalled();
  }));
});
