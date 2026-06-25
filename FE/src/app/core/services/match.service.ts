import { HttpClient, HttpErrorResponse } from '@angular/common/http';
import { Injectable, inject } from '@angular/core';
import { Observable, catchError, map, throwError } from 'rxjs';

import { environment } from '../../../environments/environment';
import {
  MatchFullError,
  MatchNotFoundError,
  type MatchState,
  type MatchStatus,
  type OpenMatch,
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

interface OpenMatchDto {
  matchId?: number;
  creatorUsername?: string;
  deckId?: number;
  deckName?: string;
  createdAt?: string;
}

interface MatchCreatedDto {
  matchId?: number;
}

interface JoinMatchDto {
  matchId?: number;
}

/**
 * Data access for matches (#128 waiting room).
 *
 * Anti-corruption boundary between the backend match DTOs and the FE domain
 * (`shared/models/match.model`). A missing match (HTTP 404) surfaces as a typed
 * {@link MatchNotFoundError} and a full match (HTTP 409) as a
 * {@link MatchFullError} so the UI can react with an actionable message instead
 * of a generic failure. Realtime is Fase 5; for now the lobby polls
 * {@link listOpen} and the waiting room polls {@link getState}.
 */
@Injectable({ providedIn: 'root' })
export class MatchService {
  private readonly http = inject(HttpClient);
  private readonly baseUrl = `${environment.apiBaseUrl}/api/v1/matches`;

  /** Open matches waiting for a second player (the lobby list). */
  listOpen(): Observable<OpenMatch[]> {
    return this.http
      .get<OpenMatchDto[]>(`${this.baseUrl}/open`)
      .pipe(map((dtos) => dtos.map(toOpenMatch)));
  }

  /**
   * Creates a match with one of the user's decks, leaving it WAITING for a
   * second player. Resolves to the new match id.
   */
  create(deckId: number): Observable<number> {
    return this.http
      .post<MatchCreatedDto>(this.baseUrl, { deckId })
      .pipe(map((dto) => dto.matchId ?? 0));
  }

  /**
   * Joins an open match with one of the user's decks. Resolves to the match id.
   * Rejects with {@link MatchNotFoundError} on 404 and {@link MatchFullError}
   * on 409 (the match was already filled by someone else).
   */
  join(id: number, deckId: number): Observable<number> {
    return this.http
      .post<JoinMatchDto>(`${this.baseUrl}/${id}/join`, { deckId })
      .pipe(
        map((dto) => dto.matchId ?? id),
        catchError(mapJoinError),
      );
  }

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

/**
 * Maps join failures: 404 -> {@link MatchNotFoundError} (the match vanished),
 * 409 -> {@link MatchFullError} (someone else filled it first); rethrows the rest.
 */
function mapJoinError(error: unknown): Observable<never> {
  if (error instanceof HttpErrorResponse && error.status === 409) {
    return throwError(() => new MatchFullError());
  }
  return mapNotFound(error);
}

function toOpenMatch(dto: OpenMatchDto): OpenMatch {
  return {
    id: dto.matchId ?? 0,
    creatorUsername: dto.creatorUsername ?? '',
    deckId: dto.deckId ?? 0,
    deckName: dto.deckName ?? '',
    createdAt: dto.createdAt ?? '',
  };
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
