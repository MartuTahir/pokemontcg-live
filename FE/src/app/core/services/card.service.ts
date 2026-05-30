import { HttpClient, HttpParams } from '@angular/common/http';
import { Injectable, inject } from '@angular/core';
import { Observable } from 'rxjs';

import { environment } from '../../../environments/environment';
import type { Card, CardType, PagedResponse } from '../models/card.model';

export interface CardSearchFilters {
  set?: string;
  type?: CardType;
  page?: number;
  size?: number;
}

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

    return this.http.get<PagedResponse<Card>>(this.baseUrl, { params });
  }

  getCard(id: string): Observable<Card> {
    return this.http.get<Card>(`${this.baseUrl}/${encodeURIComponent(id)}`);
  }
}
