// Local draft model for the deck builder (#72). Mirrors the RF-04 deck rules
// so the UI can give instant feedback on every click, without a server round
// trip. The backend stays the single source of truth: the same rules run
// authoritatively on save (HTTP 422 → DeckInvalidError) and on
// POST /decks/{id}/validate for persisted decks.

import type { Card } from '../../../shared/models/card.model';
import type { DeckLineInput, DeckViolation } from '../../../shared/models/deck.model';

/** One line of the draft: a catalog card and how many copies it holds. */
export interface DraftLine {
  card: Card;
  quantity: number;
}

/** RF-04: a legal deck has exactly 60 cards. */
export const DECK_SIZE = 60;
/** RF-04: at most 4 copies per card name — Basic Energy is exempt. */
export const MAX_COPIES = 4;

const BASIC_ENERGY = 'ENERGIA_BASICA';
const BASIC_POKEMON = 'POKEMON_BASICO';
const POKEMON_EX = 'POKEMON_EX';

/** Total cards across all lines. */
export function totalCards(lines: readonly DraftLine[]): number {
  return lines.reduce((sum, line) => sum + line.quantity, 0);
}

/** Total Basic Pokémon or Pokémon EX copies in the draft (RF-04: at least 1). */
export function basicPokemonCount(lines: readonly DraftLine[]): number {
  return lines
    .filter((line) => line.card.type === BASIC_POKEMON || line.card.type === POKEMON_EX)
    .reduce((sum, line) => sum + line.quantity, 0);
}

/**
 * Card names exceeding the 4-copies limit (RF-04), counted across lines of
 * the same name and skipping Basic Energy. Used to highlight offending lines.
 */
export function overLimitNames(lines: readonly DraftLine[]): ReadonlySet<string> {
  const copiesByName = new Map<string, number>();
  for (const line of lines) {
    if (line.card.type === BASIC_ENERGY) continue;
    copiesByName.set(line.card.name, (copiesByName.get(line.card.name) ?? 0) + line.quantity);
  }
  const over = new Set<string>();
  for (const [name, copies] of copiesByName) {
    if (copies > MAX_COPIES) over.add(name);
  }
  return over;
}

/** Copias de una carta en el draft contadas por NOMBRE (RF-04 cuenta por nombre). */
export function copiesOfName(lines: readonly DraftLine[], name: string): number {
  return lines
    .filter((line) => line.card.name === name)
    .reduce((sum, line) => sum + line.quantity, 0);
}

/**
 * ¿Se puede agregar otra copia de `card`? Aplica dos topes duros de RF-04:
 * 1. El mazo no puede pasar de {@link DECK_SIZE} (60) cartas: al llegar a 60 no
 *    se agrega NADA más (ni siquiera Energía Básica).
 * 2. Como máximo {@link MAX_COPIES} (4) copias por nombre; la Energía Básica
 *    está exenta de este segundo tope (pero igual cuenta para los 60).
 * El builder lo usa para clavar el conteo (no dejar agregar de más), en vez de
 * solo reportarlo después de pasarse.
 */
export function canAddCopy(lines: readonly DraftLine[], card: Card): boolean {
  if (totalCards(lines) >= DECK_SIZE) {
    return false;
  }
  if (card.type === BASIC_ENERGY) {
    return true;
  }
  return copiesOfName(lines, card.name) < MAX_COPIES;
}

/**
 * Local mirror of the RF-04 deck-legality rules, producing the same rule ids
 * the backend reports (`DECK_RULES`) with actionable messages (RNF-06): each
 * one says what is wrong AND what to do about it.
 */
export function validateDraft(lines: readonly DraftLine[]): DeckViolation[] {
  const violations: DeckViolation[] = [];

  const total = totalCards(lines);
  if (total !== DECK_SIZE) {
    const diff = DECK_SIZE - total;
    violations.push({
      rule: 'SIZE_60',
      message:
        diff > 0
          ? `El mazo tiene ${total} cartas: agregá ${diff} más para llegar a ${DECK_SIZE}.`
          : `El mazo tiene ${total} cartas: quitá ${-diff} para quedar en ${DECK_SIZE}.`,
    });
  }

  for (const name of overLimitNames(lines)) {
    violations.push({
      rule: 'MAX_COPIES_PER_NAME',
      message: `"${name}" supera las ${MAX_COPIES} copias permitidas: quitá las que sobran (la Energía Básica no tiene límite).`,
    });
  }

  if (basicPokemonCount(lines) === 0) {
    violations.push({
      rule: 'MIN_ONE_BASIC',
      message: 'El mazo no tiene ningún Pokémon Básico o Pokémon EX: agregá al menos 1 para poder empezar una partida.',
    });
  }

  return violations;
}

/** Maps the draft to the create/update payload consumed by `DeckService`. */
export function toDeckLines(lines: readonly DraftLine[]): DeckLineInput[] {
  return lines.map((line) => ({ cardId: line.card.id, quantity: line.quantity }));
}
