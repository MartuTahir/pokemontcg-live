import { TestBed } from '@angular/core/testing';
import { provideHttpClient } from '@angular/common/http';
import {
  HttpTestingController,
  provideHttpClientTesting,
} from '@angular/common/http/testing';

import { environment } from '../../../environments/environment';
import { DeckInvalidError, type DeckInput } from '../../shared/models/deck.model';
import { DeckService } from './deck.service';

const DECKS_URL = `${environment.apiBaseUrl}/api/v1/decks`;

describe('DeckService', () => {
  let service: DeckService;
  let http: HttpTestingController;

  beforeEach(() => {
    TestBed.configureTestingModule({
      providers: [
        provideHttpClient(),
        provideHttpClientTesting(),
        DeckService,
      ],
    });
    service = TestBed.inject(DeckService);
    http = TestBed.inject(HttpTestingController);
  });

  afterEach(() => http.verify());

  it('list() GETs /api/v1/decks and maps the summaries', (done) => {
    service.list().subscribe((decks) => {
      expect(decks.length).toBe(1);
      expect(decks[0]).toEqual({
        id: 1,
        name: 'Mi mazo',
        cardCount: 60,
        createdAt: '2026-06-01T00:00:00Z',
        updatedAt: undefined,
      });
      done();
    });

    const req = http.expectOne(DECKS_URL);
    expect(req.request.method).toBe('GET');
    req.flush([
      { id: 1, name: 'Mi mazo', cardCount: 60, createdAt: '2026-06-01T00:00:00Z' },
    ]);
  });

  it('list() tolerates a null body and an empty list', (done) => {
    service.list().subscribe((decks) => {
      expect(decks).toEqual([]);
      done();
    });
    http.expectOne(DECKS_URL).flush(null);
  });

  it('get(id) GETs /api/v1/decks/{id} and expands the lines into domain cards', (done) => {
    service.get(7).subscribe((deck) => {
      expect(deck.id).toBe(7);
      expect(deck.lines.length).toBe(1);
      expect(deck.lines[0].quantity).toBe(4);
      expect(deck.lines[0].card.id).toBe('xy1-1');
      expect(deck.lines[0].card.imageUrl).toBe(''); // normalized from a sparse DTO
      done();
    });

    const req = http.expectOne(`${DECKS_URL}/7`);
    expect(req.request.method).toBe('GET');
    req.flush({
      id: 7,
      name: 'Mi mazo',
      lines: [{ card: { id: 'xy1-1', name: 'Venusaur-EX' }, quantity: 4 }],
    });
  });

  it('create(deck) POSTs the request payload and maps the created deck', (done) => {
    const input: DeckInput = {
      name: 'Nuevo',
      lines: [{ cardId: 'xy1-1', quantity: 4 }],
    };

    service.create(input).subscribe((deck) => {
      expect(deck.id).toBe(10);
      expect(deck.name).toBe('Nuevo');
      done();
    });

    const req = http.expectOne(DECKS_URL);
    expect(req.request.method).toBe('POST');
    expect(req.request.body).toEqual({
      name: 'Nuevo',
      lines: [{ cardId: 'xy1-1', quantity: 4 }],
    });
    req.flush({ id: 10, name: 'Nuevo', lines: [] }, { status: 201, statusText: 'Created' });
  });

  it('create(deck) maps a 422 response into a DeckInvalidError with violations', (done) => {
    const input: DeckInput = { name: 'Inválido', lines: [] };

    service.create(input).subscribe({
      next: () => fail('expected the 422 to surface as an error'),
      error: (err: unknown) => {
        expect(err).toBeInstanceOf(DeckInvalidError);
        const invalid = err as DeckInvalidError;
        expect(invalid.violations).toEqual([
          { rule: 'SIZE_60', message: 'El mazo debe tener exactamente 60 cartas.' },
          { rule: 'MIN_ONE_BASIC', message: 'El mazo debe incluir al menos 1 Pokémon Básico o Pokémon EX.' },
        ]);
        done();
      },
    });

    http.expectOne(DECKS_URL).flush(
      {
        timestamp: '2026-06-01T00:00:00Z',
        status: 422,
        error: 'Unprocessable Entity',
        message: 'El mazo no es válido.',
        violations: [
          { rule: 'SIZE_60', message: 'El mazo debe tener exactamente 60 cartas.' },
          { rule: 'MIN_ONE_BASIC', message: 'El mazo debe incluir al menos 1 Pokémon Básico o Pokémon EX.' },
        ],
      },
      { status: 422, statusText: 'Unprocessable Entity' },
    );
  });

  it('update(id, deck) PUTs the payload to /api/v1/decks/{id}', (done) => {
    const input: DeckInput = { name: 'Editado', lines: [{ cardId: 'xy1-2', quantity: 2 }] };

    service.update(7, input).subscribe((deck) => {
      expect(deck.id).toBe(7);
      done();
    });

    const req = http.expectOne(`${DECKS_URL}/7`);
    expect(req.request.method).toBe('PUT');
    expect(req.request.body).toEqual({
      name: 'Editado',
      lines: [{ cardId: 'xy1-2', quantity: 2 }],
    });
    req.flush({ id: 7, name: 'Editado', lines: [] });
  });

  it('update(id, deck) maps a 422 response into a DeckInvalidError with violations', (done) => {
    service.update(7, { name: 'Inválido', lines: [] }).subscribe({
      next: () => fail('expected the 422 to surface as an error'),
      error: (err: unknown) => {
        expect(err).toBeInstanceOf(DeckInvalidError);
        expect((err as DeckInvalidError).violations).toEqual([
          { rule: 'SIZE_60', message: 'El mazo debe tener exactamente 60 cartas.' },
        ]);
        done();
      },
    });

    http.expectOne(`${DECKS_URL}/7`).flush(
      {
        status: 422,
        violations: [
          { rule: 'SIZE_60', message: 'El mazo debe tener exactamente 60 cartas.' },
        ],
      },
      { status: 422, statusText: 'Unprocessable Entity' },
    );
  });

  it('delete(id) DELETEs /api/v1/decks/{id} and completes on 204', (done) => {
    service.delete(7).subscribe(() => done());

    const req = http.expectOne(`${DECKS_URL}/7`);
    expect(req.request.method).toBe('DELETE');
    req.flush(null, { status: 204, statusText: 'No Content' });
  });

  it('validate(id) POSTs to /api/v1/decks/{id}/validate and maps the report', (done) => {
    service.validate(7).subscribe((result) => {
      expect(result.valid).toBe(false);
      expect(result.violations).toEqual([
        { rule: 'MAX_COPIES_PER_NAME', message: 'Máximo 4 copias por nombre.' },
      ]);
      done();
    });

    const req = http.expectOne(`${DECKS_URL}/7/validate`);
    expect(req.request.method).toBe('POST');
    expect(req.request.body).toBeNull();
    req.flush({
      valid: false,
      violations: [{ rule: 'MAX_COPIES_PER_NAME', message: 'Máximo 4 copias por nombre.' }],
    });
  });
});
