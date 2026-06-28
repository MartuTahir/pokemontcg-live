import { ComponentFixture, TestBed, fakeAsync, tick } from '@angular/core/testing';
import { Subject } from 'rxjs';

import type { CoinFlipForEffectEvent, CoinFlipResolvedEvent } from '../../domain/match-event';
import { MatchBoardFacadeService } from '../match-board.facade';
import { CoinFlipOverlay } from './coin-flip-overlay';

describe('CoinFlipOverlay (#509)', () => {
  let effectSubject: Subject<CoinFlipForEffectEvent>;
  let setupSubject: Subject<CoinFlipResolvedEvent>;
  let fixture: ComponentFixture<CoinFlipOverlay>;

  function setup(): ComponentFixture<CoinFlipOverlay> {
    effectSubject = new Subject<CoinFlipForEffectEvent>();
    setupSubject = new Subject<CoinFlipResolvedEvent>();

    const facade: Partial<MatchBoardFacadeService> = {
      coinFlipForEffect$: effectSubject.asObservable(),
      coinFlipSetup$: setupSubject.asObservable(),
    };

    TestBed.configureTestingModule({
      imports: [CoinFlipOverlay],
      providers: [{ provide: MatchBoardFacadeService, useValue: facade }],
    });

    fixture = TestBed.createComponent(CoinFlipOverlay);
    fixture.detectChanges();
    return fixture;
  }

  const q = (testid: string): HTMLElement | null =>
    fixture.nativeElement.querySelector(`[data-testid="${testid}"]`);

  const effectEvent = (flipResults: string[]): CoinFlipForEffectEvent => ({
    type: 'COIN_FLIP_FOR_EFFECT',
    player: 'ONE',
    attackName: 'Giant Wave',
    flipResults,
    tally: flipResults.filter((r) => r === 'HEADS').length,
  });

  const setupEvent = (flipResult: string): CoinFlipResolvedEvent => ({
    type: 'COIN_FLIP_RESOLVED',
    player: 'TWO',
    flipResults: [flipResult],
  });

  it('no muestra el overlay antes de recibir ningún evento', () => {
    setup();
    expect(q('coin-flip-overlay')).toBeNull();
  });

  it('muestra el overlay al recibir un COIN_FLIP_FOR_EFFECT', fakeAsync(() => {
    setup();
    effectSubject.next(effectEvent(['HEADS']));
    fixture.detectChanges();

    expect(q('coin-flip-overlay')).not.toBeNull();
    tick(2000);
  }));

  it('muestra el overlay al recibir un COIN_FLIP_RESOLVED (inicio de partida)', fakeAsync(() => {
    setup();
    setupSubject.next(setupEvent('TAILS'));
    fixture.detectChanges();

    expect(q('coin-flip-overlay')).not.toBeNull();
    tick(2000);
  }));

  it('muestra la imagen de cara cuando el resultado es HEADS', fakeAsync(() => {
    setup();
    effectSubject.next(effectEvent(['HEADS']));
    fixture.detectChanges();

    const img = q('coin-flip-overlay')?.querySelector('img');
    expect(img?.getAttribute('src')).toContain('heads.png');
    tick(2000);
  }));

  it('muestra la imagen de sello cuando el resultado es TAILS (setup flip)', fakeAsync(() => {
    setup();
    setupSubject.next(setupEvent('TAILS'));
    fixture.detectChanges();

    const img = q('coin-flip-overlay')?.querySelector('img');
    expect(img?.getAttribute('src')).toContain('tails.png');
    tick(2000);
  }));

  it('muestra texto ¡Cara! para HEADS', fakeAsync(() => {
    setup();
    effectSubject.next(effectEvent(['HEADS']));
    fixture.detectChanges();

    expect(q('coin-flip-overlay')?.textContent).toContain('¡Cara!');
    tick(2000);
  }));

  it('muestra texto ¡Cruz! para TAILS', fakeAsync(() => {
    setup();
    effectSubject.next(effectEvent(['TAILS']));
    fixture.detectChanges();

    expect(q('coin-flip-overlay')?.textContent).toContain('¡Cruz!');
    tick(2000);
  }));

  it('muestra múltiples monedas cuando hay varios flipResults', fakeAsync(() => {
    setup();
    effectSubject.next(effectEvent(['HEADS', 'TAILS', 'HEADS']));
    fixture.detectChanges();

    const coins = fixture.nativeElement.querySelectorAll('[data-testid="coin-result"]');
    expect(coins.length).toBe(3);
    tick(2000);
  }));

  it('se auto-descarta después de 2 segundos', fakeAsync(() => {
    setup();
    effectSubject.next(effectEvent(['HEADS']));
    fixture.detectChanges();
    expect(q('coin-flip-overlay')).not.toBeNull();

    tick(2000);
    fixture.detectChanges();
    expect(q('coin-flip-overlay')).toBeNull();
  }));

  it('se auto-descarta el setup flip después de 2 segundos', fakeAsync(() => {
    setup();
    setupSubject.next(setupEvent('HEADS'));
    fixture.detectChanges();
    expect(q('coin-flip-overlay')).not.toBeNull();

    tick(2000);
    fixture.detectChanges();
    expect(q('coin-flip-overlay')).toBeNull();
  }));
});
