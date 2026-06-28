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
  'MEGA_EX',
  'ENERGIA_BASICA',
  'ENERGIA_ESPECIAL',
  'ENTRENADOR_OBJETO',
  'ENTRENADOR_PARTIDARIO',
  'ENTRENADOR_ESTADIO',
  'ENTRENADOR_HERRAMIENTA',
] as const;

export type CardType = (typeof CARD_TYPES)[number];

/**
 * Canonical energy/element types. Mirrors the backend `ElementType` enum.
 * Values are the enum names (UPPER_CASE), e.g. `FIRE` — not the pokemontcg.io
 * `"Fire"` form. A Pokémon's type, a basic Energy's element and weakness/
 * resistance all use these.
 */
export const ELEMENT_TYPES = [
  'FIRE',
  'WATER',
  'GRASS',
  'LIGHTNING',
  'PSYCHIC',
  'FIGHTING',
  'DARKNESS',
  'METAL',
  'FAIRY',
  'DRAGON',
  'COLORLESS',
] as const;

export type ElementType = (typeof ELEMENT_TYPES)[number];

const VALID_ELEMENT_TYPES = new Set<string>(ELEMENT_TYPES);

/**
 * Normaliza un símbolo de energía crudo a `ElementType`. Acepta cualquier case
 * (el wire del match manda `'fire'`; los costos impresos del set vienen como
 * `'Fire'`) y cae a `COLORLESS` ante un valor no reconocido.
 */
export function normalizeElementType(raw: string): ElementType {
  const upper = raw.toUpperCase();
  return (VALID_ELEMENT_TYPES.has(upper) ? upper : 'COLORLESS') as ElementType;
}

/**
 * An attack printed on a Pokémon card. `cost` holds the raw energy-symbol
 * strings as printed (e.g. `["Grass","Colorless"]`); it is display-only and is
 * NOT mapped to `ElementType` on the backend.
 */
export interface Attack {
  name: string;
  cost: string[];
  /** Raw printed damage, e.g. "30", "30+", "" for effect-only attacks. */
  damage?: string;
  text?: string;
  /** Spanish attack name from TCGDex; null when unavailable. */
  nameEs?: string;
  /** Spanish effect text from TCGDex; null when unavailable. */
  textEs?: string;
}

/** A card definition as served by the backend (immutable; not a runtime instance). */
export interface Card {
  id: string;
  name: string;
  type: CardType;
  /**
   * Element of the card: a Pokémon's type, or the element a basic Energy
   * provides; absent for Trainers and special energies.
   */
  elementType?: ElementType;
  hp?: number;
  attacks?: Attack[];
  weaknessType?: ElementType;
  resistanceType?: ElementType;
  retreatCost?: number;
  imageUrl: string;
  /** Spanish image URL from TCGDex; null when cardNumber is absent. Falls back to imageUrl. */
  imageUrlEs?: string;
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
