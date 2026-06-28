import { ComponentFixture, TestBed } from '@angular/core/testing';
import { BehaviorSubject } from 'rxjs';

import type { MulliganDeclaredEvent } from '../../domain/match-event';
import { MatchBoardFacadeService } from '../match-board.facade';
import { MulliganOverlay } from './mulligan-overlay';

function declared(revealedHand: string[]): MulliganDeclaredEvent {
  return { type: 'MULLIGAN_DECLARED', player: 'ONE', revealedHand };
}

describe('MulliganOverlay (RF-01a, #395)', () => {
  let stream: BehaviorSubject<MulliganDeclaredEvent[]>;

  function setup(initial: MulliganDeclaredEvent[]): ComponentFixture<MulliganOverlay> {
    stream = new BehaviorSubject<MulliganDeclaredEvent[]>(initial);

    const facade: Partial<MatchBoardFacadeService> = {
      myMulligansDeclared$: stream.asObservable(),
    };

    TestBed.configureTestingModule({
      imports: [MulliganOverlay],
      providers: [{ provide: MatchBoardFacadeService, useValue: facade }],
    });

    const fixture = TestBed.createComponent(MulliganOverlay);
    fixture.detectChanges();
    return fixture;
  }

  const q = (fixture: ComponentFixture<MulliganOverlay>, testid: string): HTMLElement | null =>
    fixture.nativeElement.querySelector(`[data-testid="${testid}"]`);

  const qAll = (
    fixture: ComponentFixture<MulliganOverlay>,
    testid: string,
  ): NodeListOf<HTMLElement> =>
    fixture.nativeElement.querySelectorAll(`[data-testid="${testid}"]`);

  it('no se muestra sin eventos', () => {
    const fixture = setup([]);
    expect(q(fixture, 'mulligan-overlay')).toBeNull();
  });

  it('se muestra con un evento y pinta sus cartas reveladas', () => {
    const fixture = setup([declared(['xy1-1', 'xy1-2', 'xy1-3'])]);

    expect(q(fixture, 'mulligan-overlay')).not.toBeNull();
    expect(qAll(fixture, 'mulligan-overlay-card').length).toBe(3);
  });

  it('ACEPTAR avanza al siguiente de la cola y cierra al vaciarse', () => {
    const fixture = setup([declared(['xy1-1'])]);

    q(fixture, 'mulligan-overlay-accept')!.querySelector('button')!.click();
    fixture.detectChanges();

    expect(q(fixture, 'mulligan-overlay')).toBeNull();
  });

  it('con 2 eventos los muestra de a uno', () => {
    const fixture = setup([declared(['xy1-1']), declared(['xy1-2', 'xy1-3'])]);

    // Primero el inicial (1 carta).
    expect(q(fixture, 'mulligan-overlay')).not.toBeNull();
    expect(qAll(fixture, 'mulligan-overlay-card').length).toBe(1);

    // Aceptar muestra el segundo (2 cartas), sin re-encolar el primero.
    q(fixture, 'mulligan-overlay-accept')!.querySelector('button')!.click();
    fixture.detectChanges();

    expect(q(fixture, 'mulligan-overlay')).not.toBeNull();
    expect(qAll(fixture, 'mulligan-overlay-card').length).toBe(2);

    // Aceptar el segundo cierra el overlay.
    q(fixture, 'mulligan-overlay-accept')!.querySelector('button')!.click();
    fixture.detectChanges();

    expect(q(fixture, 'mulligan-overlay')).toBeNull();
  });
});
