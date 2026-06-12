import { TestBed } from '@angular/core/testing';
import { provideHttpClient } from '@angular/common/http';
import {
  HttpTestingController,
  provideHttpClientTesting,
} from '@angular/common/http/testing';

import { environment } from '../../../environments/environment';
import type { CardType } from '../../shared/models/card.model';
import { CardService } from './card.service';

const POKEMON_BASICO = 'POKEMON_BASICO' as CardType;
const POKEMON_EX = 'POKEMON_EX' as CardType;

describe('CardService', () => {
  let service: CardService;
  let http: HttpTestingController;

  beforeEach(() => {
    TestBed.configureTestingModule({
      providers: [
        provideHttpClient(),
        provideHttpClientTesting(),
        CardService,
      ],
    });
    service = TestBed.inject(CardService);
    http = TestBed.inject(HttpTestingController);
  });

  afterEach(() => http.verify());

  it('GET /api/v1/cards without filters does not send query params', () => {
    service.searchCards().subscribe();
    const req = http.expectOne(`${environment.apiBaseUrl}/api/v1/cards`);
    expect(req.request.method).toBe('GET');
    expect(req.request.params.keys().length).toBe(0);
    req.flush({ content: [], total: 0, page: 1, size: 20 });
  });

  it('forwards set, type, page and size as query params', () => {
    service
      .searchCards({ set: 'xy1', type: POKEMON_BASICO, page: 2, size: 50 })
      .subscribe();

    const req = http.expectOne(
      (r) => r.url === `${environment.apiBaseUrl}/api/v1/cards`,
    );
    expect(req.request.params.get('set')).toBe('xy1');
    expect(req.request.params.get('type')).toBe('POKEMON_BASICO');
    expect(req.request.params.get('page')).toBe('2');
    expect(req.request.params.get('size')).toBe('50');
    req.flush({ content: [], total: 0, page: 2, size: 50 });
  });

  it('emits the paged response from the backend', (done) => {
    const payload = {
      content: [
        {
          id: 'xy1-1',
          name: 'Venusaur-EX',
          type: POKEMON_EX,
          elementType: 'GRASS',
          hp: 180,
          weaknessType: 'FIRE',
          resistanceType: null,
          retreatCost: 4,
          imageUrl: 'https://images.pokemontcg.io/xy1/1.png',
          setCode: 'xy1',
          cardNumber: '1',
          attacks: [
            {
              name: 'Solar Beam',
              cost: ['Grass', 'Grass', 'Colorless'],
              damage: '80',
              text: '',
            },
          ],
        },
      ],
      total: 1,
      page: 1,
      size: 20,
    };

    service.searchCards({ set: 'xy1' }).subscribe((res) => {
      expect(res.total).toBe(1);
      expect(res.content[0].id).toBe('xy1-1');
      expect(res.content[0].attacks?.[0].name).toBe('Solar Beam');
      expect(res.content[0].attacks?.[0].cost).toEqual(['Grass', 'Grass', 'Colorless']);
      done();
    });

    http.expectOne(
      (r) => r.url === `${environment.apiBaseUrl}/api/v1/cards`,
    ).flush(payload);
  });

  it('normalizes a DTO with missing optional fields into a well-formed Card', (done) => {
    const payload = {
      content: [{ id: 'xy1-7', name: 'Squirtle', type: POKEMON_BASICO }],
      total: 1,
      page: 1,
      size: 20,
    };

    service.searchCards({ set: 'xy1' }).subscribe((res) => {
      const card = res.content[0];
      expect(card.id).toBe('xy1-7');
      expect(card.imageUrl).toBe('');
      expect(card.setCode).toBe('');
      expect(card.attacks).toBeUndefined();
      done();
    });

    http
      .expectOne((r) => r.url === `${environment.apiBaseUrl}/api/v1/cards`)
      .flush(payload);
  });

  it('getCard hits /api/v1/cards/{id} and URL-encodes the id', () => {
    service.getCard('xy1-1').subscribe();
    const req = http.expectOne(`${environment.apiBaseUrl}/api/v1/cards/xy1-1`);
    expect(req.request.method).toBe('GET');
    req.flush({
      id: 'xy1-1',
      name: 'Venusaur-EX',
      type: POKEMON_EX,
      setCode: 'xy1',
      imageUrl: '',
    });
  });
});
