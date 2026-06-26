import { Component } from '@angular/core';
import { ComponentFixture, TestBed } from '@angular/core/testing';
import { ActivatedRoute, convertToParamMap } from '@angular/router';

import { MatchBoard } from '../match-board/match-board';
import { MatchReconnectionBanner } from '../match-reconnection-banner/match-reconnection-banner';
import { MatchStateService } from '../../../core/services/match-state.service';
import { MatchPage } from './match-page';

@Component({ selector: 'app-match-reconnection-banner', standalone: true, template: '' })
class StubMatchReconnectionBanner {}

@Component({ selector: 'app-match-board', standalone: true, template: '' })
class StubMatchBoard {}

/**
 * T4 smoke tests — REQ-6 (MB-12 #317).
 *
 * MatchPage reads the matchId from the route and delegates to MatchStateService.
 * Stub child components prevent WebSocketService / MatchBoardFacadeService from
 * being bootstrapped in this shell-only smoke test.
 */
describe('MatchPage (MB-12 shell)', () => {
  let fixture: ComponentFixture<MatchPage>;

  beforeEach(() => {
    TestBed.configureTestingModule({
      imports: [MatchPage],
      providers: [
        {
          provide: ActivatedRoute,
          useValue: { snapshot: { paramMap: convertToParamMap({ id: '42' }) } },
        },
        {
          provide: MatchStateService,
          useValue: { connect: jasmine.createSpy('connect'), disconnect: jasmine.createSpy('disconnect') },
        },
      ],
    })
    .overrideComponent(MatchPage, {
      remove: { imports: [MatchReconnectionBanner, MatchBoard] },
      add: { imports: [StubMatchReconnectionBanner, StubMatchBoard] },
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
