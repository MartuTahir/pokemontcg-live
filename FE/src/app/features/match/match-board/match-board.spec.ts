import { ComponentFixture, TestBed } from '@angular/core/testing';

import { MatchBoard } from './match-board';

describe('MatchBoard (MB-01)', () => {
  let fixture: ComponentFixture<MatchBoard>;

  beforeEach(() => {
    TestBed.configureTestingModule({
      imports: [MatchBoard],
    });
    fixture = TestBed.createComponent(MatchBoard);
    fixture.detectChanges();
  });

  function el(testId: string): HTMLElement | null {
    return fixture.nativeElement.querySelector(`[data-testid="${testId}"]`);
  }

  it('se monta y expone el contenedor raíz del tablero', () => {
    expect(el('match-board')).not.toBeNull();
  });

  it('arranca con `state()` en null (sin frame del WS todavía)', () => {
    expect(fixture.componentInstance.state()).toBeNull();
  });

  it('expone las tres regiones del root grid (board, side, hand)', () => {
    expect(el('match-board-board')).not.toBeNull();
    expect(el('match-board-side')).not.toBeNull();
    expect(el('match-board-hand')).not.toBeNull();
  });

  it('dibuja las 9 celdas del board grid 3×3 mirror', () => {
    const cells = Array.from<HTMLElement>(
      fixture.nativeElement.querySelectorAll('[data-board-cell]'),
    ).map((node) => node.dataset['boardCell']);

    const expected = [
      '1-1', '1-2', '1-3',
      '2-1', '2-2', '2-3',
      '3-1', '3-2', '3-3',
    ];

    for (const cell of expected) {
      expect(cells).toContain(cell);
    }
    expect(cells.length).toBe(9);
  });

  it('marca las celdas de la fila 2 como costura central', () => {
    const seamCells = fixture.nativeElement.querySelectorAll(
      '.match-board__cell--seam',
    );
    expect(seamCells.length).toBe(3);
  });
});
