import {
  ComponentFixture,
  TestBed,
  discardPeriodicTasks,
  fakeAsync,
  tick,
} from '@angular/core/testing';
import { Router, provideRouter } from '@angular/router';
import { of, throwError } from 'rxjs';

import { DeckService } from '../../../../core/services/deck.service';
import { MatchService } from '../../../../core/services/match.service';
import type { Deck } from '../../../../shared/models/deck.model';
import {
  MatchFullError,
  type OpenMatch,
} from '../../../../shared/models/match.model';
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

const COMPLETE_DECK: Deck = { id: 3, name: 'Venusaur stall', cardCount: 60 };
const INCOMPLETE_DECK: Deck = { id: 4, name: 'WIP', cardCount: 40 };

describe('LobbyPage (#127)', () => {
  let matches: jasmine.SpyObj<MatchService>;
  let decks: jasmine.SpyObj<DeckService>;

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
        { provide: DeckService, useValue: decks },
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
    decks = jasmine.createSpyObj<DeckService>('DeckService', ['list']);
    decks.list.and.returnValue(of([]));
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

  it('lists the user decks in the picker, disabling incomplete ones', fakeAsync(() => {
    matches.listOpen.and.returnValue(of([]));
    decks.list.and.returnValue(of([COMPLETE_DECK, INCOMPLETE_DECK]));

    const fixture = createComponent();
    tick(0);
    fixture.detectChanges();

    element(fixture, 'create-match')?.click();
    fixture.detectChanges();

    const complete = element<HTMLButtonElement>(fixture, 'pick-deck-3');
    const incomplete = element<HTMLButtonElement>(fixture, 'pick-deck-4');
    expect(complete?.disabled).toBeFalse();
    expect(incomplete?.disabled).toBeTrue();

    discardPeriodicTasks();
  }));

  it('creates a match with the chosen deck and navigates to its waiting room', fakeAsync(() => {
    matches.listOpen.and.returnValue(of([]));
    matches.create.and.returnValue(of(42));
    decks.list.and.returnValue(of([COMPLETE_DECK]));

    const fixture = createComponent();
    const router = TestBed.inject(Router);
    const navigate = spyOn(router, 'navigate');
    tick(0);
    fixture.detectChanges();

    element(fixture, 'create-match')?.click();
    fixture.detectChanges();
    element(fixture, 'pick-deck-3')?.click();

    expect(matches.create).toHaveBeenCalledWith(3);
    expect(navigate).toHaveBeenCalledWith(['/match', 42, 'waiting']);

    discardPeriodicTasks();
  }));

  it('shows an actionable error when creating a match fails', fakeAsync(() => {
    matches.listOpen.and.returnValue(of([]));
    matches.create.and.returnValue(throwError(() => new Error('boom')));
    decks.list.and.returnValue(of([COMPLETE_DECK]));

    const fixture = createComponent();
    tick(0);
    fixture.detectChanges();

    element(fixture, 'create-match')?.click();
    fixture.detectChanges();
    element(fixture, 'pick-deck-3')?.click();
    fixture.detectChanges();

    expect(element(fixture, 'pick-error')).not.toBeNull();

    discardPeriodicTasks();
  }));

  it('joins the chosen match with a deck and navigates to its waiting room', fakeAsync(() => {
    matches.listOpen.and.returnValue(of(OPEN_MATCHES));
    matches.join.and.returnValue(of(7));
    decks.list.and.returnValue(of([COMPLETE_DECK]));

    const fixture = createComponent();
    const router = TestBed.inject(Router);
    const navigate = spyOn(router, 'navigate');
    tick(0);
    fixture.detectChanges();

    element(fixture, 'join-7')?.click();
    fixture.detectChanges();
    element(fixture, 'pick-deck-3')?.click();

    expect(matches.join).toHaveBeenCalledWith(7, 3);
    expect(navigate).toHaveBeenCalledWith(['/match', 7, 'waiting']);

    discardPeriodicTasks();
  }));

  it('shows the full-match error when joining a match that filled up (409)', fakeAsync(() => {
    matches.listOpen.and.returnValue(of(OPEN_MATCHES));
    matches.join.and.returnValue(throwError(() => new MatchFullError()));
    decks.list.and.returnValue(of([COMPLETE_DECK]));

    const fixture = createComponent();
    tick(0);
    fixture.detectChanges();

    element(fixture, 'join-7')?.click();
    fixture.detectChanges();
    element(fixture, 'pick-deck-3')?.click();
    fixture.detectChanges();

    const error = element(fixture, 'pick-error');
    expect(error).not.toBeNull();
    expect(error?.textContent).toContain('completa');

    discardPeriodicTasks();
  }));
});
