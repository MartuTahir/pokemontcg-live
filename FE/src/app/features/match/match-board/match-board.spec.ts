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

  it('se monta y expone el contenedor raíz del tablero', () => {
    const root = fixture.nativeElement.querySelector(
      '[data-testid="match-board"]',
    );
    expect(root).not.toBeNull();
  });

  it('arranca con `state()` en null (sin frame del WS todavía)', () => {
    expect(fixture.componentInstance.state()).toBeNull();
  });
});
