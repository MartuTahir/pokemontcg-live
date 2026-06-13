import { TestBed } from '@angular/core/testing';
import { provideHttpClient } from '@angular/common/http';
import {
  HttpTestingController,
  provideHttpClientTesting,
} from '@angular/common/http/testing';

import { environment } from '../../../environments/environment';
import { MatchNotFoundError } from '../../shared/models/match.model';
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
