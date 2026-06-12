import { HttpClient, HttpErrorResponse } from '@angular/common/http';
import { Injectable, inject } from '@angular/core';
import { Observable, catchError, map, throwError } from 'rxjs';

import {
  DeckDetailResponseDto,
  DeckInvalidResponseDto,
  DeckLineResponseDto,
  DeckRequestDto,
  DeckResponseDto,
  DeckRuleViolationDto,
  DeckValidationResponseDto,
} from '../api/generated';
import { environment } from '../../../environments/environment';
import { toCard } from './card.service';
import {
  DeckInvalidError,
  type Deck,
  type DeckCard,
  type DeckDetail,
  type DeckInput,
  type DeckValidationResult,
  type DeckViolation,
} from '../../shared/models/deck.model';

/**
 * Data access for decks (RF-04).
 *
 * Anti-corruption boundary between the auto-generated transport DTOs
 * (`core/api/generated`, every field optional) and the strict FE domain
 * (`shared/models/deck.model`). The rest of the app only sees the domain model.
 *
 * Deck legality lives in the backend: `create`/`update` surface a rejected
 * payload (HTTP 422) as a typed {@link DeckInvalidError} carrying the
 * violations, while `validate` reports the rule check of an existing deck.
 */
@Injectable({ providedIn: 'root' })
export class DeckService {
  private readonly http = inject(HttpClient);
  private readonly baseUrl = `${environment.apiBaseUrl}/api/v1/decks`;

  /** All decks (summary view). */
  list(): Observable<Deck[]> {
    return this.http
      .get<DeckResponseDto[]>(this.baseUrl)
      .pipe(map((dtos) => (dtos ?? []).map(toDeck)));
  }

  /** A single deck with its expanded lines. */
  get(id: number): Observable<DeckDetail> {
    return this.http
      .get<DeckDetailResponseDto>(`${this.baseUrl}/${id}`)
      .pipe(map(toDeckDetail));
  }

  /** Creates a deck. Rejects with {@link DeckInvalidError} on HTTP 422. */
  create(deck: DeckInput): Observable<DeckDetail> {
    return this.http
      .post<DeckDetailResponseDto>(this.baseUrl, toRequest(deck))
      .pipe(map(toDeckDetail), catchError(mapInvalid));
  }

  /** Updates a deck. Rejects with {@link DeckInvalidError} on HTTP 422. */
  update(id: number, deck: DeckInput): Observable<DeckDetail> {
    return this.http
      .put<DeckDetailResponseDto>(`${this.baseUrl}/${id}`, toRequest(deck))
      .pipe(map(toDeckDetail), catchError(mapInvalid));
  }

  /** Deletes a deck (204 No Content). */
  delete(id: number): Observable<void> {
    return this.http.delete<void>(`${this.baseUrl}/${id}`);
  }

  /** Validates an existing deck against RF-04, returning the rule report. */
  validate(id: number): Observable<DeckValidationResult> {
    return this.http
      .post<DeckValidationResponseDto>(`${this.baseUrl}/${id}/validate`, null)
      .pipe(map(toValidationResult));
  }
}

/**
 * Translates a rejected request into a typed error: HTTP 422 carries deck
 * rule violations, mapped to {@link DeckInvalidError}; anything else is
 * rethrown unchanged.
 */
function mapInvalid(error: unknown): Observable<never> {
  if (error instanceof HttpErrorResponse && error.status === 422) {
    // The 422 body is normally a DeckInvalidResponseDto, but guard against a
    // non-JSON body (proxy/WAF) so we never read fields off a string/null.
    const body: DeckInvalidResponseDto | null =
      error.error && typeof error.error === 'object' ? error.error : null;
    return throwError(
      () =>
        new DeckInvalidError(
          (body?.violations ?? []).map(toViolation),
          body?.message,
        ),
    );
  }
  return throwError(() => error);
}

function toDeck(dto: DeckResponseDto): Deck {
  return {
    id: dto.id ?? 0,
    name: dto.name ?? '',
    cardCount: dto.cardCount ?? 0,
    createdAt: dto.createdAt,
    updatedAt: dto.updatedAt,
  };
}

function toDeckDetail(dto: DeckDetailResponseDto): DeckDetail {
  return {
    id: dto.id ?? 0,
    name: dto.name ?? '',
    lines: (dto.lines ?? []).map(toDeckCard),
    createdAt: dto.createdAt,
    updatedAt: dto.updatedAt,
  };
}

function toDeckCard(dto: DeckLineResponseDto): DeckCard {
  return {
    card: toCard(dto.card ?? {}),
    quantity: dto.quantity ?? 0,
  };
}

function toValidationResult(dto: DeckValidationResponseDto): DeckValidationResult {
  return {
    valid: dto.valid ?? false,
    violations: (dto.violations ?? []).map(toViolation),
  };
}

function toViolation(dto: DeckRuleViolationDto): DeckViolation {
  return {
    rule: dto.rule ?? '',
    message: dto.message ?? '',
  };
}

function toRequest(deck: DeckInput): DeckRequestDto {
  return {
    name: deck.name,
    lines: deck.lines.map((line) => ({
      cardId: line.cardId,
      quantity: line.quantity,
    })),
  };
}
