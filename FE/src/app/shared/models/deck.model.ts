// FE view models for decks. Mirror the backend deck DTOs (BE/.../dtos/decks)
// served by the deck CRUD + validation endpoints. The FE only presents this
// data and collects user input; deck-legality rules live in the backend (RF-04).

import type { Card } from './card.model';

/**
 * Deck-legality rule identifiers (RF-04). Mirror the backend
 * `DeckRuleViolation` rule enum; used to tag a violation so the UI can
 * optionally style or group by rule. The human-facing text is `message`.
 */
export const DECK_RULES = ['SIZE_60', 'MAX_COPIES_PER_NAME', 'MIN_ONE_BASIC'] as const;

export type DeckRule = (typeof DECK_RULES)[number];

/** Summary of a deck as returned by the list endpoint. */
export interface Deck {
  id: number;
  name: string;
  /** Total number of cards across all lines (RF-04: a legal deck has 60). */
  cardCount: number;
  createdAt?: string;
  updatedAt?: string;
}

/** A single line of a deck: a card plus how many copies it holds. */
export interface DeckCard {
  card: Card;
  quantity: number;
}

/** Full deck with its expanded lines, as returned by get/create/update. */
export interface DeckDetail {
  id: number;
  name: string;
  lines: DeckCard[];
  createdAt?: string;
  updatedAt?: string;
}

/** One line of a create/update request: the card id and its quantity. */
export interface DeckLineInput {
  cardId: string;
  quantity: number;
}

/** Payload sent to create or update a deck. */
export interface DeckInput {
  name: string;
  lines: DeckLineInput[];
}

/** A single broken rule, ready to show to the user. */
export interface DeckViolation {
  rule: DeckRule | string;
  message: string;
}

/** Outcome of validating a deck against RF-04. */
export interface DeckValidationResult {
  valid: boolean;
  violations: DeckViolation[];
}

/**
 * Thrown by {@link DeckService} create/update when the backend rejects the
 * payload with HTTP 422. Carries the rule violations so the UI can surface
 * them inline instead of a generic error.
 */
export class DeckInvalidError extends Error {
  constructor(
    readonly violations: DeckViolation[],
    message?: string,
  ) {
    super(message ?? 'El mazo no cumple las reglas de validación.');
    this.name = 'DeckInvalidError';
  }
}
