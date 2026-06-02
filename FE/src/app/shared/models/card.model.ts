// FE view model for a Pokémon TCG card. Mirrors the backend `CardEntity`
// (BE/.../entities/CardEntity.java), the single source of truth populated from
// pokemontcg.io (set xy1). The FE only presents this data — it never decides
// game logic (see AGENTS.md §2).

/** Canonical card categories. Mirrors the backend `CardType` enum. */
export const CARD_TYPES = [
  'POKEMON_BASICO',
  'POKEMON_FASE_1',
  'POKEMON_FASE_2',
  'POKEMON_EX',
  'ENERGIA_BASICA',
  'ENERGIA_ESPECIAL',
  'ENTRENADOR_OBJETO',
  'ENTRENADOR_AS_TACTICO',
  'ENTRENADOR_PARTIDARIO',
  'ENTRENADOR_ESTADIO',
  'ENTRENADOR_HERRAMIENTA',
] as const;

export type CardType = (typeof CARD_TYPES)[number];

/** An attack printed on a Pokémon card. `cost` holds energy-type symbols. */
export interface Attack {
  name: string;
  cost: string[];
  /** Raw printed damage, e.g. "30", "30+", "" for effect-only attacks. */
  damage?: string;
  text?: string;
}

/** A card definition as served by the backend (immutable; not a runtime instance). */
export interface Card {
  id: string;
  name: string;
  type: CardType;
  /** Energy type of a Pokémon (Fire, Water, ...); absent for Trainers/Energy. */
  pokemonType?: string;
  hp?: number;
  attacks?: Attack[];
  weaknessType?: string;
  resistanceType?: string;
  retreatCost?: number;
  imageUrl: string;
  setCode: string;
  cardNumber?: string;
}

/** Cards attached to a Pokémon in play (energies and tools). */
export interface AttachedCards {
  energies: Card[];
  tools: Card[];
}

/**
 * Paginated envelope returned by the cards API. Mirrors the backend
 * `PageResponse<T>` (1-indexed `page`). `CardService` maps the raw transport
 * DTO into this domain shape at the HTTP boundary.
 */
export interface PagedResponse<T> {
  content: T[];
  total: number;
  page: number;
  size: number;
}
