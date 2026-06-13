import { TestBed } from '@angular/core/testing';
import { provideHttpClient } from '@angular/common/http';
import {
  HttpTestingController,
  provideHttpClientTesting,
} from '@angular/common/http/testing';

import { environment } from '../../../environments/environment';
import {
  MatchFullError,
  MatchNotFoundError,
} from '../../shared/models/match.model';
import { MatchService } from './match.service';

const MATCHES_URL = `${environment.apiBaseUrl}/api/v1/matches`;

describe('MatchService', () => {
  let service: MatchService;
  let http: HttpTestingController;

  beforeEach(() => {
    TestBed.configureTestingModule({
      providers: [
        provideHttpClient(),
        provideHttpClientTesting(),
        MatchService,
      ],
    });
    service = TestBed.inject(MatchService);
    http = TestBed.inject(HttpTestingController);
  });

  afterEach(() => http.verify());

  it('listOpen() GETs /api/v1/matches/open and maps each open match', (done) => {
    service.listOpen().subscribe((matches) => {
      expect(matches).toEqual([
        {
          id: 7,
          creatorUsername: 'ash',
          deckId: 3,
          deckName: 'Venusaur stall',
          createdAt: '2026-06-13T20:00:00Z',
        },
      ]);
      done();
    });

    const req = http.expectOne(`${MATCHES_URL}/open`);
    expect(req.request.method).toBe('GET');
    req.flush([
      {
        matchId: 7,
        creatorUsername: 'ash',
        deckId: 3,
        deckName: 'Venusaur stall',
        createdAt: '2026-06-13T20:00:00Z',
      },
    ]);
  });

  it('create(deckId) POSTs /api/v1/matches and resolves to the new match id', (done) => {
    service.create(3).subscribe((id) => {
      expect(id).toBe(42);
      done();
    });

    const req = http.expectOne(MATCHES_URL);
    expect(req.request.method).toBe('POST');
    expect(req.request.body).toEqual({ deckId: 3 });
    req.flush({ matchId: 42 });
  });

  it('join(id, deckId) POSTs /api/v1/matches/{id}/join and resolves to the match id', (done) => {
    service.join(42, 3).subscribe((id) => {
      expect(id).toBe(42);
      done();
    });

    const req = http.expectOne(`${MATCHES_URL}/42/join`);
    expect(req.request.method).toBe('POST');
    expect(req.request.body).toEqual({ deckId: 3 });
    req.flush({ matchId: 42 });
  });

  it('join(id, deckId) maps a 409 into a MatchFullError', (done) => {
    service.join(42, 3).subscribe({
      next: () => fail('expected the 409 to surface as an error'),
      error: (err: unknown) => {
        expect(err).toBeInstanceOf(MatchFullError);
        done();
      },
    });

    http.expectOne(`${MATCHES_URL}/42/join`).flush(
      { message: 'Match is full' },
      { status: 409, statusText: 'Conflict' },
    );
  });

  it('join(id, deckId) maps a 404 into a MatchNotFoundError', (done) => {
    service.join(42, 3).subscribe({
      next: () => fail('expected the 404 to surface as an error'),
      error: (err: unknown) => {
        expect(err).toBeInstanceOf(MatchNotFoundError);
        done();
      },
    });

    http.expectOne(`${MATCHES_URL}/42/join`).flush(null, {
      status: 404,
      statusText: 'Not Found',
    });
  });

  it('getState(id) GETs /api/v1/matches/{id} and maps id + status', (done) => {
    service.getState(5).subscribe((state) => {
      expect(state).toEqual({ id: 5, status: 'WAITING' });
      done();
    });

    const req = http.expectOne(`${MATCHES_URL}/5`);
    expect(req.request.method).toBe('GET');
    req.flush({ matchId: 5, state: 'WAITING', you: null, opponent: null });
  });

  it('getState(id) reports SETUP once the second player has joined', (done) => {
    service.getState(5).subscribe((state) => {
      expect(state.status).toBe('SETUP');
      done();
    });
    http.expectOne(`${MATCHES_URL}/5`).flush({ matchId: 5, state: 'SETUP' });
  });

  it('getState(id) maps a 404 into a MatchNotFoundError', (done) => {
    service.getState(5).subscribe({
      next: () => fail('expected the 404 to surface as an error'),
      error: (err: unknown) => {
        expect(err).toBeInstanceOf(MatchNotFoundError);
        done();
      },
    });

    http.expectOne(`${MATCHES_URL}/5`).flush(
      { message: 'Match not found' },
      { status: 404, statusText: 'Not Found' },
    );
  });

  it('surrender(id) POSTs /api/v1/matches/{id}/surrender and maps the outcome', (done) => {
    service.surrender(5).subscribe((outcome) => {
      expect(outcome).toEqual({
        id: 5,
        status: 'FINISHED',
        winner: 2,
        endReason: 'SURRENDER',
      });
      done();
    });

    const req = http.expectOne(`${MATCHES_URL}/5/surrender`);
    expect(req.request.method).toBe('POST');
    expect(req.request.body).toBeNull();
    req.flush({ matchId: 5, state: 'FINISHED', winner: 2, endReason: 'SURRENDER' });
  });

  it('surrender(id) maps a 404 into a MatchNotFoundError', (done) => {
    service.surrender(5).subscribe({
      next: () => fail('expected the 404 to surface as an error'),
      error: (err: unknown) => {
        expect(err).toBeInstanceOf(MatchNotFoundError);
        done();
      },
    });

    http.expectOne(`${MATCHES_URL}/5/surrender`).flush(null, {
      status: 404,
      statusText: 'Not Found',
    });
  });
});
