import { HttpClient, HttpErrorResponse } from '@angular/common/http';
import { Injectable, inject } from '@angular/core';
import { Observable, catchError, map, throwError } from 'rxjs';

import { environment } from '../../../environments/environment';
import {
  MatchNotFoundError,
  type MatchState,
  type MatchStatus,
  type SurrenderOutcome,
} from '../../shared/models/match.model';

// The match endpoints are not in the published swagger.json yet, so the
// generator (core/api/generated) has no Match DTOs. We declare the transport
// shapes locally — every field optional, matching how the generator models a
// response body — and only the waiting room's fields are read.
interface MatchStateDto {
  matchId?: number;
  state?: string;
}

interface SurrenderResponseDto {
  matchId?: number;
  state?: string;
  winner?: number;
  endReason?: string;
}

/**
 * Data access for matches (#128 waiting room).
 *
 * Anti-corruption boundary between the backend match DTOs and the FE domain
 * (`shared/models/match.model`). A missing match (HTTP 404) surfaces as a typed
 * {@link MatchNotFoundError} so the UI can route back to the lobby instead of
 * showing a generic failure. Realtime is Fase 5; for now the waiting room
 * polls {@link getState}.
 */
@Injectable({ providedIn: 'root' })
export class MatchService {
  private readonly http = inject(HttpClient);
  private readonly baseUrl = `${environment.apiBaseUrl}/api/v1/matches`;

  /** Current state of a match. Rejects with {@link MatchNotFoundError} on 404. */
  getState(id: number): Observable<MatchState> {
    return this.http
      .get<MatchStateDto>(`${this.baseUrl}/${id}`)
      .pipe(map(toMatchState), catchError(mapNotFound));
  }

  /**
   * Surrenders a match, ending it (the creator cancelling the waiting room).
   * Rejects with {@link MatchNotFoundError} on 404.
   */
  surrender(id: number): Observable<SurrenderOutcome> {
    return this.http
      .post<SurrenderResponseDto>(`${this.baseUrl}/${id}/surrender`, null)
      .pipe(map(toSurrenderOutcome), catchError(mapNotFound));
  }
}

/** Turns a 404 into a typed {@link MatchNotFoundError}; rethrows anything else. */
function mapNotFound(error: unknown): Observable<never> {
  if (error instanceof HttpErrorResponse && error.status === 404) {
    return throwError(() => new MatchNotFoundError());
  }
  return throwError(() => error);
}

function toMatchState(dto: MatchStateDto): MatchState {
  return {
    id: dto.matchId ?? 0,
    status: (dto.state ?? 'WAITING') as MatchStatus,
  };
}

function toSurrenderOutcome(dto: SurrenderResponseDto): SurrenderOutcome {
  return {
    id: dto.matchId ?? 0,
    status: (dto.state ?? 'FINISHED') as MatchStatus,
    winner: dto.winner ?? 0,
    endReason: dto.endReason ?? '',
  };
}
