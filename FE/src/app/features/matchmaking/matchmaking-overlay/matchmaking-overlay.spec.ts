import { ComponentFixture, TestBed } from '@angular/core/testing';
import { By } from '@angular/platform-browser';
import { Router, provideRouter } from '@angular/router';
import { of } from 'rxjs';

import { DeckService } from '../../../core/services/deck.service';
import { GameBridge } from '../../../core/services/game-bridge';
import { MatchService } from '../../../core/services/match.service';

import { MatchmakingOverlay } from './matchmaking-overlay';

describe('MatchmakingOverlay (FD-21)', () => {
  let fixture: ComponentFixture<MatchmakingOverlay>;
  let bridge: GameBridge;

  beforeEach(() => {
    const matchService = jasmine.createSpyObj<MatchService>('MatchService', [
      'listOpen',
      'create',
      'join',
    ]);
    matchService.listOpen.and.returnValue(of([]));
    matchService.create.and.returnValue(of(123));
    matchService.join.and.returnValue(of(123));

    const deckService = jasmine.createSpyObj<DeckService>('DeckService', [
      'list',
    ]);
    deckService.list.and.returnValue(of([]));

    TestBed.configureTestingModule({
      imports: [MatchmakingOverlay],
      providers: [
        provideRouter([]),
        { provide: MatchService, useValue: matchService },
        { provide: DeckService, useValue: deckService },
      ],
    });
    bridge = TestBed.inject(GameBridge);
  });

  afterEach(() => {
    bridge.closeMatchmaking();
    localStorage.clear();
    sessionStorage.clear();
  });

  function mount(): void {
    fixture = TestBed.createComponent(MatchmakingOverlay);
    fixture.detectChanges();
  }

  function isBrowseVisible(): boolean {
    return (
      fixture.debugElement.query(By.css('app-matchmaking-browse-view')) !== null
    );
  }

  function isCreateVisible(): boolean {
    return (
      fixture.debugElement.query(By.css('app-matchmaking-create-view')) !== null
    );
  }

  function tab(id: string): HTMLButtonElement | null {
    return fixture.nativeElement.querySelector(`[data-testid="gba-tab-${id}"]`);
  }

  it('abre en BROWSE cuando el bridge dice "browse"', () => {
    bridge.openMatchmaking('browse');

    mount();

    expect(isBrowseVisible()).toBeTrue();
    expect(isCreateVisible()).toBeFalse();
    expect(fixture.debugElement.query(By.css('gba-tabs'))).not.toBeNull();
  });

  it('abre en CREATE cuando el bridge dice "create"', () => {
    bridge.openMatchmaking('create');

    mount();

    expect(isCreateVisible()).toBeTrue();
    expect(isBrowseVisible()).toBeFalse();
  });

  it('cambia de sub-vista al alternar las pestañas', () => {
    bridge.openMatchmaking('browse');
    mount();

    tab('create')?.click();
    fixture.detectChanges();

    expect(isCreateVisible()).toBeTrue();
    expect(isBrowseVisible()).toBeFalse();
  });

  it('cierra el overlay vía el bridge cuando se dispara el modal', () => {
    bridge.openMatchmaking('browse');
    spyOn(bridge, 'closeMatchmaking').and.callThrough();
    mount();

    // Click sobre el backdrop del modal dispara su close() (mismo flujo que
    // el botón ×) — simula el cierre sin depender del DOM interno del botón.
    const overlay = fixture.nativeElement.querySelector(
      '[data-testid="overlay"]',
    );
    overlay.click();

    expect(bridge.closeMatchmaking).toHaveBeenCalled();
  });

  it('round-trip: abrir builder desde matchmaking setea returnTo "matchmaking"', () => {
    bridge.openMatchmaking('create');
    spyOn(bridge, 'openDeckBuilder').and.callThrough();
    mount();

    // Simula que CreateView emite requestDeckBuilder con null (empty state)
    const createView = fixture.debugElement.query(
      By.css('app-matchmaking-create-view'),
    );
    createView.triggerEventHandler('requestDeckBuilder', null);

    expect(bridge.openDeckBuilder).toHaveBeenCalledWith(null, 'matchmaking');
    expect(bridge.deckBuilderOpen()).toBeTrue();
    expect(bridge.deckBuilderReturnTo()).toBe('matchmaking');
  });

  it('al entrar a una mesa marca "gym" como origen para volver allí post-partida (#364)', async () => {
    bridge.openMatchmaking('create');
    mount();

    const router = TestBed.inject(Router);
    spyOn(router, 'navigate').and.resolveTo(true);
    const setOrigin = spyOn(bridge, 'setMatchOrigin').and.callThrough();

    // Simulamos que WaitingView detectó SETUP llamando al handler del overlay.
    const overlay = fixture.componentInstance as unknown as {
      onWaitingSetup(id: number): Promise<void>;
    };
    await overlay.onWaitingSetup(42);

    expect(setOrigin).toHaveBeenCalledWith('gym');
    expect(router.navigate).toHaveBeenCalledWith(['/match', 42]);
  });

  it('round-trip: al cerrar el builder con returnTo "matchmaking" se reabre matchmaking', () => {
    bridge.openDeckBuilder(null, 'matchmaking');

    bridge.closeDeckBuilder();

    expect(bridge.deckBuilderOpen()).toBeFalse();
    expect(bridge.matchmaking()).toBe('create');
  });
});
