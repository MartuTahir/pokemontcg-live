import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { TestBed } from '@angular/core/testing';
import { provideHttpClient } from '@angular/common/http';

import { MatchDeckService } from './match-deck.service';

describe('MatchDeckService', () => {
  let service: MatchDeckService;
  let http: HttpTestingController;

  beforeEach(() => {
    TestBed.configureTestingModule({
      providers: [MatchDeckService, provideHttpClient(), provideHttpClientTesting()],
    });
    service = TestBed.inject(MatchDeckService);
    http = TestBed.inject(HttpTestingController);
  });

  afterEach(() => http.verify());

  it('llama al endpoint correcto y mapea CardDto[] a CardView[]', () => {
    let result: unknown;
    service.getEligibleCards(42, 'xy1-118').subscribe((cards) => (result = cards));

    const req = http.expectOne(
      (r) => r.url.includes('/matches/42/deck/eligible') && r.params.get('trainerCardId') === 'xy1-118',
    );
    expect(req.request.method).toBe('GET');

    req.flush([
      {
        id: 'xy1-58',
        name: 'Pikachu',
        type: 'POKEMON_BASICO',
        elementType: 'lightning',
        hp: 60,
        weaknessType: 'fighting',
        resistanceType: null,
        retreatCost: 1,
        evolvesFrom: null,
        imageUrl: 'https://images.pokemontcg.io/xy1/58.png',
        imageUrlEs: null,
        attacks: [{ name: 'Thunder Shock', baseDamage: 10, energyCost: ['lightning'], effectText: null }],
      },
    ]);

    expect(result).toEqual([
      {
        id: 'xy1-58',
        name: 'Pikachu',
        kind: 'POKEMON_BASICO',
        elementType: 'lightning',
        hp: 60,
        weaknessType: 'fighting',
        resistanceType: null,
        retreatCost: 1,
        evolvesFrom: null,
        imageUrl: 'https://images.pokemontcg.io/xy1/58.png',
        imageUrlEs: null,
        attacks: [{ name: 'Thunder Shock', baseDamage: 10, energyCost: ['lightning'], effectText: null }],
      },
    ]);
  });

  it('devuelve [] cuando el BE responde con lista vacía', () => {
    let result: unknown;
    service.getEligibleCards(42, 'xy1-118').subscribe((cards) => (result = cards));
    http.expectOne((r) => r.url.includes('/matches/42/deck/eligible')).flush([]);
    expect(result).toEqual([]);
  });

  it('propaga el error HTTP sin transformarlo', () => {
    let err: unknown;
    service.getEligibleCards(42, 'xy1-999').subscribe({ error: (e) => (err = e) });
    http.expectOne((r) => r.url.includes('/deck/eligible')).flush('Bad Request', {
      status: 400,
      statusText: 'Bad Request',
    });
    expect(err).toBeTruthy();
  });
});
