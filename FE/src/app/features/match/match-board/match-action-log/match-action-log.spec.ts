import { ComponentFixture, TestBed } from '@angular/core/testing';
import { BehaviorSubject, of } from 'rxjs';

import type { ActionLogEntry } from '../board.models';
import { MatchBoardFacadeService } from '../match-board.facade';
import { MatchActionLog } from './match-action-log';

function entryStub(
  seq: number,
  eventType: string,
  payload: object | string = { type: eventType },
): ActionLogEntry {
  return {
    seq,
    turnNumber: 1,
    eventType,
    payload: typeof payload === 'string' ? payload : JSON.stringify(payload),
    createdAt: '',
  };
}

interface FacadeOverrides {
  readonly entries?: ActionLogEntry[];
  readonly myUsername?: string;
  readonly opponentUsername?: string;
  readonly youSlot?: 1 | 2;
}

function mountWith(overrides: FacadeOverrides = {}): ComponentFixture<MatchActionLog> {
  const facade = {
    actionLog$: of(overrides.entries ?? []),
    myUsername$: of(overrides.myUsername ?? 'Martina'),
    opponentUsername$: of(overrides.opponentUsername ?? 'Jero'),
    youSlot$: of((overrides.youSlot ?? 1) as 1 | 2),
  };
  TestBed.configureTestingModule({
    imports: [MatchActionLog],
    providers: [{ provide: MatchBoardFacadeService, useValue: facade }],
  });
  const fixture = TestBed.createComponent(MatchActionLog);
  fixture.detectChanges();
  return fixture;
}

describe('MatchActionLog (MB-07/E3)', () => {
  it('muestra el empty state cuando no hay eventos', () => {
    const fixture = mountWith({ entries: [] });
    expect(
      fixture.nativeElement.querySelector('[data-testid="action-log-empty"]'),
    ).not.toBeNull();
  });

  it('renderiza una fila por entry con el texto narrado', () => {
    const fixture = mountWith({
      entries: [
        entryStub(1, 'ATTACK_RESOLVED', {
          type: 'ATTACK_RESOLVED',
          player: 'ONE',
          defenderDamage: 30,
          attackerSelfDamage: 0,
        }),
        entryStub(2, 'KNOCKOUT', {
          type: 'KNOCKOUT',
          player: 'TWO',
          knockedOutCardName: 'Bulbasaur',
          fromActive: true,
          awaitingReplacement: false,
        }),
      ],
    });

    const rows = fixture.nativeElement.querySelectorAll('[data-testid="action-log-entry"]');
    expect(rows.length).toBe(2);
    expect(rows[0].textContent).toContain('Vos atacaste — 30 de daño al rival');
    expect(rows[1].textContent).toContain('El Bulbasaur del rival fue debilitado');
  });

  it('mantiene data-event con el eventType crudo (los e2e lo consumen)', () => {
    const fixture = mountWith({
      entries: [entryStub(1, 'ATTACK_RESOLVED', {
        type: 'ATTACK_RESOLVED',
        player: 'ONE',
        defenderDamage: 10,
        attackerSelfDamage: 0,
      })],
    });
    const row = fixture.nativeElement.querySelector('[data-testid="action-log-entry"]');
    expect(row.getAttribute('data-event')).toBe('ATTACK_RESOLVED');
  });

  it('invierte el actor al cambiar youSlot', () => {
    const fixture = mountWith({
      youSlot: 2,
      entries: [
        entryStub(1, 'PRIZE_TAKEN', {
          type: 'PRIZE_TAKEN',
          player: 'TWO',
          prizesRemaining: 4,
        }),
      ],
    });
    const row = fixture.nativeElement.querySelector('[data-testid="action-log-entry"]');
    expect(row.textContent).toContain('Tomaste un premio (quedan 4)');
  });

  it('no rompe cuando el payload viene corrupto: cae al label genérico', () => {
    const fixture = mountWith({
      entries: [entryStub(1, 'ATTACK_RESOLVED', 'no-es-json')],
    });
    const row = fixture.nativeElement.querySelector('[data-testid="action-log-entry"]');
    expect(row.textContent).toContain('Ataque');
  });

  describe('auto-scroll', () => {
    let actionLog$: BehaviorSubject<ActionLogEntry[]>;
    let fixture: ComponentFixture<MatchActionLog>;
    let scrollSpy: jasmine.Spy;

    beforeEach(() => {
      actionLog$ = new BehaviorSubject<ActionLogEntry[]>([]);
      TestBed.configureTestingModule({
        imports: [MatchActionLog],
        providers: [
          {
            provide: MatchBoardFacadeService,
            useValue: {
              actionLog$,
              myUsername$: of('Martina'),
              opponentUsername$: of('Jero'),
              youSlot$: of(1 as 1 | 2),
            },
          },
        ],
      });
      fixture = TestBed.createComponent(MatchActionLog);
      fixture.detectChanges();
      scrollSpy = spyOn(HTMLElement.prototype, 'scrollIntoView');
    });

    function pushEntry(): Promise<void> {
      actionLog$.next([
        ...actionLog$.value,
        entryStub(actionLog$.value.length + 1, 'TURN_STARTED'),
      ]);
      fixture.detectChanges();
      return new Promise((resolve) => queueMicrotask(resolve));
    }

    function stubScrollMetrics(scrollTop: number, scrollHeight: number, clientHeight: number): void {
      const container: HTMLElement = fixture.nativeElement.querySelector('.action-log');
      Object.defineProperty(container, 'scrollTop', { configurable: true, value: scrollTop });
      Object.defineProperty(container, 'scrollHeight', { configurable: true, value: scrollHeight });
      Object.defineProperty(container, 'clientHeight', { configurable: true, value: clientHeight });
    }

    it('scrollea al final cuando el contenedor ya está abajo y llega un entry nuevo', async () => {
      stubScrollMetrics(80, 100, 20); // distanceFromBottom = 0
      await pushEntry();
      expect(scrollSpy).toHaveBeenCalled();
    });

    it('NO scrollea cuando el usuario está leyendo arriba', async () => {
      stubScrollMetrics(0, 500, 100); // distanceFromBottom = 400 > threshold
      await pushEntry();
      expect(scrollSpy).not.toHaveBeenCalled();
    });
  });
});
