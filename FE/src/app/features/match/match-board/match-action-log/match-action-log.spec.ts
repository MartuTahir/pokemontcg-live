import { ComponentFixture, TestBed } from '@angular/core/testing';
import { of } from 'rxjs';

import type { ActionLogEntry } from '../board.models';
import { MatchBoardFacadeService } from '../match-board.facade';
import { MatchActionLog } from './match-action-log';

describe('MatchActionLog (MB-07)', () => {
  function mount(entries: ActionLogEntry[]): ComponentFixture<MatchActionLog> {
    TestBed.configureTestingModule({
      imports: [MatchActionLog],
      providers: [{ provide: MatchBoardFacadeService, useValue: { actionLog$: of(entries) } }],
    });
    const fixture = TestBed.createComponent(MatchActionLog);
    fixture.detectChanges();
    return fixture;
  }

  function entry(eventType: string, seq: number): ActionLogEntry {
    return { seq, turnNumber: 2, eventType, payload: '{}', createdAt: '' };
  }

  it('muestra el empty state cuando no hay eventos', () => {
    const fixture = mount([]);
    expect(
      fixture.nativeElement.querySelector('[data-testid="action-log-empty"]'),
    ).not.toBeNull();
  });

  it('renderiza una fila por evento, con etiqueta conocida y fallback al tipo crudo', () => {
    const fixture = mount([entry('ATTACK_RESOLVED', 1), entry('UNKNOWN_EVENT', 2)]);

    const rows = fixture.nativeElement.querySelectorAll('[data-testid="action-log-entry"]');
    expect(rows.length).toBe(2);
    expect(rows[0].textContent).toContain('Ataque');
    expect(rows[0].getAttribute('data-event')).toBe('ATTACK_RESOLVED');
    // Tipo desconocido → la etiqueta cae al eventType crudo.
    expect(rows[1].textContent).toContain('UNKNOWN_EVENT');
  });
});
