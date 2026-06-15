import { ComponentFixture, TestBed } from '@angular/core/testing';
import { By } from '@angular/platform-browser';

import { GameBridge } from '../../../core/services/game-bridge';

import { MatchmakingOverlay } from './matchmaking-overlay';

describe('MatchmakingOverlay (FD-21)', () => {
  let fixture: ComponentFixture<MatchmakingOverlay>;
  let bridge: GameBridge;

  beforeEach(() => {
    TestBed.configureTestingModule({ imports: [MatchmakingOverlay] });
    bridge = TestBed.inject(GameBridge);
  });

  afterEach(() => {
    bridge.closeMatchmaking();
    localStorage.clear();
  });

  function mount(): void {
    fixture = TestBed.createComponent(MatchmakingOverlay);
    fixture.detectChanges();
  }

  function placeholder(view: 'browse' | 'create' | 'waiting'): HTMLElement | null {
    return fixture.nativeElement.querySelector(`[data-testid="${view}-placeholder"]`);
  }

  function tab(id: string): HTMLButtonElement | null {
    return fixture.nativeElement.querySelector(`[data-testid="gba-tab-${id}"]`);
  }

  it('abre en BROWSE cuando el bridge dice "browse"', () => {
    bridge.openMatchmaking('browse');

    mount();

    expect(placeholder('browse')).not.toBeNull();
    expect(placeholder('create')).toBeNull();
    expect(fixture.debugElement.query(By.css('gba-tabs'))).not.toBeNull();
  });

  it('abre en CREATE cuando el bridge dice "create"', () => {
    bridge.openMatchmaking('create');

    mount();

    expect(placeholder('create')).not.toBeNull();
    expect(placeholder('browse')).toBeNull();
  });

  it('cambia de sub-vista al alternar las pestañas', () => {
    bridge.openMatchmaking('browse');
    mount();

    tab('create')?.click();
    fixture.detectChanges();

    expect(placeholder('create')).not.toBeNull();
    expect(placeholder('browse')).toBeNull();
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
});
