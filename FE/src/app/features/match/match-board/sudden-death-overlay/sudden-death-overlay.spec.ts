import { ComponentFixture, TestBed, fakeAsync, tick } from '@angular/core/testing';
import { Subject } from 'rxjs';

import { MatchBoardFacadeService } from '../match-board.facade';
import { SuddenDeathOverlay } from './sudden-death-overlay';

describe('SuddenDeathOverlay (#489)', () => {
  let roundSubject: Subject<number>;
  let fixture: ComponentFixture<SuddenDeathOverlay>;

  function setup(): ComponentFixture<SuddenDeathOverlay> {
    roundSubject = new Subject<number>();

    const facade: Partial<MatchBoardFacadeService> = {
      suddenDeathRound$: roundSubject.asObservable(),
    };

    TestBed.configureTestingModule({
      imports: [SuddenDeathOverlay],
      providers: [{ provide: MatchBoardFacadeService, useValue: facade }],
    });

    fixture = TestBed.createComponent(SuddenDeathOverlay);
    fixture.detectChanges();
    return fixture;
  }

  const q = (testid: string): HTMLElement | null =>
    fixture.nativeElement.querySelector(`[data-testid="${testid}"]`);

  it('no muestra el overlay antes de recibir ningún evento', () => {
    setup();
    expect(q('sudden-death-overlay')).toBeNull();
  });

  it('muestra el overlay al recibir un SUDDEN_DEATH_ROUND_START', fakeAsync(() => {
    setup();
    roundSubject.next(1);
    fixture.detectChanges();

    expect(q('sudden-death-overlay')).not.toBeNull();
    tick(4000);
  }));

  it('muestra el roundNumber en pantalla', fakeAsync(() => {
    setup();
    roundSubject.next(2);
    fixture.detectChanges();

    expect(q('sudden-death-round')?.textContent).toContain('2');
    tick(4000);
  }));

  it('se auto-descarta después de 4 segundos', fakeAsync(() => {
    setup();
    roundSubject.next(1);
    fixture.detectChanges();
    expect(q('sudden-death-overlay')).not.toBeNull();

    tick(4000);
    fixture.detectChanges();
    expect(q('sudden-death-overlay')).toBeNull();
  }));
});
