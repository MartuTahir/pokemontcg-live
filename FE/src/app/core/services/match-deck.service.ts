import { HttpClient } from '@angular/common/http';
import { Injectable, inject } from '@angular/core';
import { Observable, map } from 'rxjs';

import { environment } from '../../../environments/environment';
import type { CardDto } from '../api/generated/model/card-dto';
import type { AttackDto } from '../api/generated/model/attack-dto';
import type { CardView } from '../../features/match/match-board/board.models';
import type { AttackView } from '../../features/match/match-board/board.models';

@Injectable({ providedIn: 'root' })
export class MatchDeckService {
  private readonly http = inject(HttpClient);
  private readonly baseUrl = `${environment.apiBaseUrl}/api/v1/matches`;

  getEligibleCards(matchId: number, trainerCardId: string): Observable<CardView[]> {
    return this.http
      .get<CardDto[]>(`${this.baseUrl}/${matchId}/deck/eligible`, {
        params: { trainerCardId },
      })
      .pipe(map((dtos) => dtos.map(toCardView)));
  }
}

function toAttackView(dto: AttackDto): AttackView {
  return {
    name: dto.name ?? '',
    baseDamage: dto.baseDamage ?? null,
    energyCost: dto.energyCost ?? [],
    effectText: dto.effectText ?? null,
  };
}

function toCardView(dto: CardDto): CardView {
  return {
    id: dto.id ?? '',
    name: dto.name ?? '',
    kind: dto.type ?? '',
    elementType: dto.elementType ?? '',
    hp: dto.hp ?? null,
    weaknessType: dto.weaknessType ?? null,
    resistanceType: dto.resistanceType ?? null,
    retreatCost: dto.retreatCost ?? null,
    evolvesFrom: dto.evolvesFrom ?? null,
    imageUrl: dto.imageUrl ?? '',
    imageUrlEs: dto.imageUrlEs ?? null,
    attacks: (dto.attacks ?? []).map(toAttackView),
  };
}
