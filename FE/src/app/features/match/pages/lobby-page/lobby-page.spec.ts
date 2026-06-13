import {
  ComponentFixture,
  TestBed,
  discardPeriodicTasks,
  fakeAsync,
  tick,
} from '@angular/core/testing';
import { provideRouter } from '@angular/router';
import { of, throwError } from 'rxjs';

import { MatchService } from '../../../../core/services/match.service';
import type { OpenMatch } from '../../../../shared/models/match.model';
import { LobbyPage } from './lobby-page';

const OPEN_MATCHES: OpenMatch[] = [
  {
    id: 7,
    creatorUsername: 'ash',
    deckId: 3,
    deckName: 'Venusaur stall',
    createdAt: '2026-06-13T20:00:00Z',
  },
];

describe('LobbyPage (#127)', () => {
  let matches: jasmine.SpyObj<MatchService>;

  function element<T extends HTMLElement>(
    fixture: ComponentFixture<LobbyPage>,
    testId: string,
  ): T | null {
    return fixture.nativeElement.querySelector(`[data-testid="${testId}"]`);
  }

  function createComponent(): ComponentFixture<LobbyPage> {
    TestBed.configureTestingModule({
      imports: [LobbyPage],
      providers: [
        provideRouter([]),
        { provide: MatchService, useValue: matches },
      ],
    });
    return TestBed.createComponent(LobbyPage);
  }

  beforeEach(() => {
    matches = jasmine.createSpyObj<MatchService>('MatchService', [
      'listOpen',
      'create',
      'join',
    ]);
  });

  it('renders a row per open match returned by listOpen()', fakeAsync(() => {
    matches.listOpen.and.returnValue(of(OPEN_MATCHES));

    const fixture = createComponent();
    tick(0);
    fixture.detectChanges();

    const rows = fixture.nativeElement.querySelectorAll(
      '[data-testid="match-row"]',
    );
    expect(rows.length).toBe(1);
    expect(element(fixture, 'match-creator-7')?.textContent).toContain('ash');

    discardPeriodicTasks();
  }));

  it('shows the empty state when there are no open matches', fakeAsync(() => {
    matches.listOpen.and.returnValue(of([]));

    const fixture = createComponent();
    tick(0);
    fixture.detectChanges();

    expect(element(fixture, 'empty')).not.toBeNull();

    discardPeriodicTasks();
  }));

  it('shows the error state when listOpen() fails', fakeAsync(() => {
    matches.listOpen.and.returnValue(throwError(() => new Error('network')));

    const fixture = createComponent();
    tick(0);
    fixture.detectChanges();

    expect(element(fixture, 'error')).not.toBeNull();
  }));

  it('polls listOpen() again after the 3s interval', fakeAsync(() => {
    matches.listOpen.and.returnValue(of(OPEN_MATCHES));

    createComponent();
    tick(0);
    expect(matches.listOpen).toHaveBeenCalledTimes(1);

    tick(3000);
    expect(matches.listOpen).toHaveBeenCalledTimes(2);

    discardPeriodicTasks();
  }));
});
