import { NO_ERRORS_SCHEMA } from '@angular/core';
import { ComponentFixture, TestBed } from '@angular/core/testing';

import { MatchPage } from './match-page';

/**
 * T4 smoke tests — REQ-6 (MB-12 #317).
 *
 * MatchPage is a pure composition shell with no logic of its own.
 * NO_ERRORS_SCHEMA is used intentionally so the board and banner child
 * components are not bootstrapped (they pull in WebSocketService, Router,
 * MatchBoardFacadeService, etc.), keeping this as a true shell smoke test.
 */
describe('MatchPage (MB-12 shell)', () => {
  let fixture: ComponentFixture<MatchPage>;

  beforeEach(() => {
    TestBed.configureTestingModule({
      imports: [MatchPage],
      schemas: [NO_ERRORS_SCHEMA],
    });
    fixture = TestBed.createComponent(MatchPage);
    fixture.detectChanges();
  });

  it('should create', () => {
    expect(fixture.componentInstance).toBeTruthy();
  });

  it('should render <app-match-reconnection-banner /> in the template', () => {
    const el = fixture.nativeElement.querySelector('app-match-reconnection-banner');
    expect(el).not.toBeNull();
  });

  it('should render <app-match-board /> in the template', () => {
    const el = fixture.nativeElement.querySelector('app-match-board');
    expect(el).not.toBeNull();
  });
});
