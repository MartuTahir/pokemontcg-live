import { HttpClient, HttpParams } from '@angular/common/http';
import { Injectable, inject } from '@angular/core';
import { Observable, map } from 'rxjs';

import {
  AttackResponseDto,
  CardResponseDto,
  PageResponse,
} from '../api/generated';
import { environment } from '../../../environments/environment';
import type {
  Attack,
  Card,
  CardType,
  ElementType,
  PagedResponse,
} from '../../shared/models/card.model';

export interface CardSearchFilters {
  set?: string;
  type?: CardType;
  page?: number;
  size?: number;
}

/**
 * Read access to the local card catalog.
 *
 * Acts as the anti-corruption boundary between the auto-generated transport
 * DTOs (`core/api/generated`, regenerated from the BE swagger — every field
 * optional) and the strict FE domain `Card` (`shared/models/card.model`). The
 * rest of the app only ever sees the domain model.
 */
@Injectable({ providedIn: 'root' })
export class CardService {
  private readonly http = inject(HttpClient);
  private readonly baseUrl = `${environment.apiBaseUrl}/api/v1/cards`;

  searchCards(filters: CardSearchFilters = {}): Observable<PagedResponse<Card>> {
    let params = new HttpParams();
    if (filters.set) params = params.set('set', filters.set);
    if (filters.type) params = params.set('type', filters.type);
    if (filters.page !== undefined) params = params.set('page', filters.page);
    if (filters.size !== undefined) params = params.set('size', filters.size);

    return this.http.get<PageResponse>(this.baseUrl, { params }).pipe(
      map((res) => ({
        content: ((res.content ?? []) as CardResponseDto[]).map(toCard),
        total: res.total ?? 0,
        page: res.page ?? 1,
        size: res.size ?? 0,
      })),
    );
  }

  getCard(id: string): Observable<Card> {
    return this.http
      .get<CardResponseDto>(`${this.baseUrl}/${encodeURIComponent(id)}`)
      .pipe(map(toCard));
  }
}

/**
 * Maps a transport DTO to the domain `Card`. Required domain fields are
 * coerced from the optional DTO trusting the BE catalog invariants (every
 * xy1 card always carries id/name/type/imageUrl/setCode).
 */
export function toCard(dto: CardResponseDto): Card {
  return {
    id: dto.id ?? '',
    name: dto.name ?? '',
    type: (dto.type ?? 'POKEMON_BASICO') as CardType,
    elementType: dto.elementType as ElementType | undefined,
    hp: dto.hp,
    attacks: dto.attacks?.map(toAttack),
    weaknessType: dto.weaknessType as ElementType | undefined,
    resistanceType: dto.resistanceType as ElementType | undefined,
    retreatCost: dto.retreatCost,
    imageUrl: dto.imageUrl ?? '',
    imageUrlEs: dto.imageUrlEs ?? undefined,
    setCode: dto.setCode ?? '',
    cardNumber: dto.cardNumber,
  };
}

function toAttack(dto: AttackResponseDto): Attack {
  return {
    name: dto.name ?? '',
    cost: dto.cost ?? [],
    damage: dto.damage,
    text: dto.text,
    nameEs: dto.nameEs ?? undefined,
    textEs: dto.textEs ?? undefined,
  };
}
