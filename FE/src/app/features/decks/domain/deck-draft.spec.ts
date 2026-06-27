import type { Card } from '../../../shared/models/card.model';
import {
  basicPokemonCount,
  canAddCopy,
  overLimitNames,
  totalCards,
  validateDraft,
  type DraftLine,
} from './deck-draft';

function card(id: string, name: string, type: Card['type']): Card {
  return { id, name, type, imageUrl: '', setCode: 'xy1' };
}

const PIKACHU = card('xy1-1', 'Pikachu', 'POKEMON_BASICO');
const CHARIZARD_EX = card('xy1-2', 'Charizard-EX', 'POKEMON_EX');
const FIRE_ENERGY = card('xy1-90', 'Energía Fuego', 'ENERGIA_BASICA');

function line(c: Card, quantity: number): DraftLine {
  return { card: c, quantity };
}

describe('deck-draft (RF-04 local mirror)', () => {
  it('a 60-card deck with a Basic Pokémon and legal copies is valid', () => {
    const lines = [line(PIKACHU, 4), line(FIRE_ENERGY, 56)];

    expect(totalCards(lines)).toBe(60);
    expect(validateDraft(lines)).toEqual([]);
  });

  it('reports SIZE_60 with the exact number of cards to add', () => {
    const violations = validateDraft([line(PIKACHU, 4)]);

    const size = violations.find((v) => v.rule === 'SIZE_60');
    expect(size).toBeDefined();
    expect(size!.message).toContain('agregá 56');
  });

  it('reports SIZE_60 with the exact number of cards to remove when over 60', () => {
    const violations = validateDraft([line(PIKACHU, 4), line(FIRE_ENERGY, 58)]);

    const size = violations.find((v) => v.rule === 'SIZE_60');
    expect(size!.message).toContain('quitá 2');
  });

  it('reports MAX_COPIES_PER_NAME above 4 copies, counting by name', () => {
    const lines = [line(CHARIZARD_EX, 5), line(PIKACHU, 1), line(FIRE_ENERGY, 54)];

    const violations = validateDraft(lines);

    expect(violations.some((v) => v.rule === 'MAX_COPIES_PER_NAME')).toBeTrue();
    expect(overLimitNames(lines).has('Charizard-EX')).toBeTrue();
    expect(overLimitNames(lines).has('Pikachu')).toBeFalse();
  });

  it('Basic Energy is exempt from the 4-copies limit', () => {
    const lines = [line(PIKACHU, 4), line(FIRE_ENERGY, 56)];

    expect(overLimitNames(lines).size).toBe(0);
    expect(validateDraft(lines).some((v) => v.rule === 'MAX_COPIES_PER_NAME')).toBeFalse();
  });

  it('does not report MIN_ONE_BASIC when a Pokémon EX is present', () => {
    const lines = [line(CHARIZARD_EX, 4), line(FIRE_ENERGY, 56)];

    expect(basicPokemonCount(lines)).toBe(4);
    expect(validateDraft(lines).some((v) => v.rule === 'MIN_ONE_BASIC')).toBeFalse();
  });

  it('reports MIN_ONE_BASIC when only evolution Pokémon (e.g. Stage 1) are present', () => {
    const WARTORTLE = card('xy1-3', 'Wartortle', 'POKEMON_FASE_1');
    const lines = [line(WARTORTLE, 4), line(FIRE_ENERGY, 56)];

    expect(basicPokemonCount(lines)).toBe(0);
    expect(validateDraft(lines).some((v) => v.rule === 'MIN_ONE_BASIC')).toBeTrue();
  });

  describe('canAddCopy (topes duros RF-04: 60 cartas y 4 copias)', () => {
    it('permite agregar mientras hay menos de 4 copias por nombre', () => {
      expect(canAddCopy([line(PIKACHU, 3)], PIKACHU)).toBeTrue();
    });

    it('bloquea agregar al llegar a 60 cartas, ni siquiera Energía Básica', () => {
      const full = [line(PIKACHU, 4), line(FIRE_ENERGY, 56)]; // 60 en total
      expect(totalCards(full)).toBe(60);
      expect(canAddCopy(full, FIRE_ENERGY)).toBeFalse();
      expect(canAddCopy(full, PIKACHU)).toBeFalse();
    });

    it('permite agregar la carta nº 60 (con 59 todavía deja)', () => {
      const lines = [line(PIKACHU, 3), line(FIRE_ENERGY, 56)]; // 59 en total
      expect(totalCards(lines)).toBe(59);
      expect(canAddCopy(lines, FIRE_ENERGY)).toBeTrue();
    });

    it('bloquea la 5ª copia: con 4 ya no deja agregar', () => {
      expect(canAddCopy([line(CHARIZARD_EX, 4)], CHARIZARD_EX)).toBeFalse();
    });

    it('cuenta por nombre, no por id (mismo nombre en distintas líneas suma)', () => {
      const pikachuAlt = card('xy1-99', 'Pikachu', 'POKEMON_BASICO');
      expect(canAddCopy([line(PIKACHU, 2), line(pikachuAlt, 2)], pikachuAlt)).toBeFalse();
    });

    it('la Energía Básica no tiene tope', () => {
      expect(canAddCopy([line(FIRE_ENERGY, 10)], FIRE_ENERGY)).toBeTrue();
    });
  });
});
