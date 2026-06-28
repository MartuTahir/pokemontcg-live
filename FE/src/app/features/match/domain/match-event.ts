import { MatchEndReason, PlayerSlot } from './match-state';

/**
 * Mirror del `MatchEventMessage` que el BE broadcastea a
 * `/topic/match/{id}/events` (#218, RF-06). Narración pública del Observer del
 * engine — sin información privada (mano, premios face-down).
 *
 * El BE manda un `record` con muchos campos `null`-ables según `type`; del
 * lado FE usamos una **discriminated union por `type`** para que el TS narrow
 * los campos disponibles en cada caso. Los nombres del wire son los del enum
 * BE (`MatchEventType`) — contrato decoupled del engine.
 */

export const MATCH_EVENT_TYPES = [
  'TURN_STARTED',
  'ATTACK_RESOLVED',
  'CONDITION_APPLIED',
  'KNOCKOUT',
  'PRIZE_TAKEN',
  'MATCH_FINISHED',
  'COIN_FLIP_QUESTION',
  'COIN_FLIP_RESOLVED',
  'CHOOSE_STARTER_QUESTION',
  'SETUP_PLACEMENT_START',
  'MULLIGAN_DECLARED',
  'MULLIGAN_BONUS_DRAWN',
  'MATCH_SETUP_COMPLETED',
  'PLAY_CARD',
  'CARD_DRAWN',
  'HEALED',
  'ENERGY_DISCARDED',
  'ENERGY_ATTACHED',
  'EFFECT_DAMAGE',
  'ENERGY_ATTACHED_BY_EFFECT',
  'ENERGY_MOVED',
  'TOOL_DISCARDED',
  'CARDS_DISCARDED_FROM_DECK',
  'CONDITIONS_REMOVED',
  'HAND_SHUFFLED_INTO_DECK',
  'BENCH_DAMAGED',
  'RECOIL_APPLIED',
  'DAMAGE_COUNTERS_MOVED',
  'MODIFIER_INSTALLED',
  'MODIFIER_EXPIRED',
  'WEAKNESS_RESISTANCE_CANCELLED',
  'COIN_FLIP_FOR_EFFECT',
  'FORCED_SWITCH_RESOLVED',
  'DECK_SEARCH_RESOLVED',
  'SURRENDER',
  'SUDDEN_DEATH_ROUND_START',
] as const;

export type MatchEventType = (typeof MATCH_EVENT_TYPES)[number];

/** Base común — solo `type` (los eventos sin payload caen acá). */
interface BaseMatchEvent<T extends MatchEventType> {
  readonly type: T;
}

export type TurnStartedEvent = BaseMatchEvent<'TURN_STARTED'>;

export interface AttackResolvedEvent extends BaseMatchEvent<'ATTACK_RESOLVED'> {
  readonly player: PlayerSlot;
  readonly defenderDamage: number;
  readonly attackerSelfDamage: number;
}

export type StatusConditionName =
  | 'DORMIDO'
  | 'QUEMADO'
  | 'CONFUNDIDO'
  | 'PARALIZADO'
  | 'ENVENENADO';

export interface ConditionAppliedEvent extends BaseMatchEvent<'CONDITION_APPLIED'> {
  readonly player: PlayerSlot;
  readonly condition: StatusConditionName;
}

export interface KnockoutEvent extends BaseMatchEvent<'KNOCKOUT'> {
  readonly player: PlayerSlot;
  readonly knockedOutCardId: string | null;
  readonly knockedOutCardName: string | null;
  readonly fromActive: boolean;
  readonly awaitingReplacement: boolean;
}

export interface PrizeTakenEvent extends BaseMatchEvent<'PRIZE_TAKEN'> {
  readonly player: PlayerSlot;
  readonly prizesRemaining: number;
}

export interface MulliganBonusDrawnEvent extends BaseMatchEvent<'MULLIGAN_BONUS_DRAWN'> {
  readonly player: PlayerSlot;
  readonly cardsDrawn: number;
}

export interface MulliganDeclaredEvent extends BaseMatchEvent<'MULLIGAN_DECLARED'> {
  readonly player: PlayerSlot;
  /** Card ids that were revealed when the mulligan was declared (#395). */
  readonly revealedHand: string[];
}

export interface MatchFinishedEvent extends BaseMatchEvent<'MATCH_FINISHED'> {
  readonly winner: 1 | 2 | null;
  readonly endReason: MatchEndReason | null;
}

export interface SuddenDeathRoundStartEvent extends BaseMatchEvent<'SUDDEN_DEATH_ROUND_START'> {
  readonly roundNumber: number;
}

/** Un efecto de ataque hizo robar cartas al atacante (#461, RF-01c step 7). */
export interface CardDrawnEvent extends BaseMatchEvent<'CARD_DRAWN'> {
  readonly player: PlayerSlot;
  readonly cardsDrawn: number;
}

/** Un efecto de ataque de la familia Heal (#460) curó HP a un Pokémon (RF-01c step 7). */
export interface HealedEvent extends BaseMatchEvent<'HEALED'> {
  readonly player: PlayerSlot;
  readonly healedCardName: string | null;
  readonly healed: number;
}

/** Un efecto de ataque descartó una energía adjunta (#462, RF-01c step 7). */
export interface EnergyDiscardedEvent extends BaseMatchEvent<'ENERGY_DISCARDED'> {
  readonly player: PlayerSlot;
  /** Nombre del enum BE `ElementType` (`FIRE`, `WATER`, …) o `null` cuando no hay tipo. */
  readonly energyType: string | null;
}

export interface EnergyAttachedByEffectEvent extends BaseMatchEvent<'ENERGY_ATTACHED_BY_EFFECT'> {
  readonly player: PlayerSlot;
  readonly targetCardName: string | null;
  readonly energyType: string | null;
  readonly source: string | null;
  readonly destination: string | null;
}

export interface EnergyMovedEvent extends BaseMatchEvent<'ENERGY_MOVED'> {
  readonly player: PlayerSlot;
  readonly fromCardName: string | null;
  readonly toCardName: string | null;
  readonly energyType: string | null;
}

export interface ToolDiscardedEvent extends BaseMatchEvent<'TOOL_DISCARDED'> {
  readonly player: PlayerSlot;
  readonly targetCardName: string | null;
  readonly cardName: string;
}

export interface CardsDiscardedFromDeckEvent extends BaseMatchEvent<'CARDS_DISCARDED_FROM_DECK'> {
  readonly player: PlayerSlot;
  readonly count: number;
}

export interface ConditionsRemovedEvent extends BaseMatchEvent<'CONDITIONS_REMOVED'> {
  readonly player: PlayerSlot;
  readonly targetCardName: string | null;
  readonly removedConditions: string[];
}

export interface HandShuffledIntoDeckEvent extends BaseMatchEvent<'HAND_SHUFFLED_INTO_DECK'> {
  readonly player: PlayerSlot;
  readonly cardsAffected: number;
}

/** Un efecto de ataque dañó a un Pokémon de la banca (#463 splash, #464 picker). */
export interface BenchDamagedEvent extends BaseMatchEvent<'BENCH_DAMAGED'> {
  readonly player: PlayerSlot;
  readonly targetCardName: string | null;
  readonly amount: number;
}

/** El atacante se hizo daño a sí mismo por un efecto de retroceso (#463). */
export interface RecoilAppliedEvent extends BaseMatchEvent<'RECOIL_APPLIED'> {
  readonly player: PlayerSlot;
  /** Nombre del Pokémon atacante que sufrió el retroceso. */
  readonly targetCardName: string | null;
  readonly amount: number;
}

/** Un efecto de ataque movió contadores de daño entre Pokémon (#464, Dark Corridor). */
export interface DamageCountersMovedEvent extends BaseMatchEvent<'DAMAGE_COUNTERS_MOVED'> {
  readonly player: PlayerSlot;
  readonly fromCardName: string | null;
  readonly toCardName: string | null;
  readonly count: number;
}

/** Un effect de la familia #470 instaló un modifier temporal sobre un Pokémon (#501 PR3). */
export interface ModifierInstalledEvent extends BaseMatchEvent<'MODIFIER_INSTALLED'> {
  readonly player: PlayerSlot;
  readonly modifierTargetCardName: string | null;
  readonly modifierType: string | null;
  readonly turnsRemaining: number | null;
  readonly modifierAmount: number | null;
  readonly attackName: string | null;
}

/** Un modifier temporal expiró al cerrar el turno de su owner (#501 PR3). */
export interface ModifierExpiredEvent extends BaseMatchEvent<'MODIFIER_EXPIRED'> {
  readonly player: PlayerSlot;
  readonly modifierTargetCardName: string | null;
  readonly modifierType: string | null;
}

/** Un ataque canceló la Weakness/Resistencia del defensor (#469, #501 PR3). */
export interface WeaknessResistanceCancelledEvent extends BaseMatchEvent<'WEAKNESS_RESISTANCE_CANCELLED'> {
  readonly player: PlayerSlot;
  readonly attackName: string | null;
  readonly modifierTargetCardName: string | null;
  readonly weaknessCancelled: boolean | null;
  readonly resistanceCancelled: boolean | null;
  readonly allDefenderEffectsCancelled: boolean | null;
}

/** El tiro de moneda de inicio de partida se resolvió (#303, #509). */
export interface CoinFlipResolvedEvent extends BaseMatchEvent<'COIN_FLIP_RESOLVED'> {
  readonly player: PlayerSlot;
  readonly flipResults: string[];
}

/** Un effect tiró una o más monedas para decidir su resultado (#468/#470, #501 PR3). */
export interface CoinFlipForEffectEvent extends BaseMatchEvent<'COIN_FLIP_FOR_EFFECT'> {
  readonly player: PlayerSlot;
  readonly attackName: string | null;
  readonly flipResults: string[];
  readonly tally: number | null;
}

/** El defensor terminó de elegir el Pokémon a promover tras un cambio forzado (#464, #501 PR3). */
export interface ForcedSwitchResolvedEvent extends BaseMatchEvent<'FORCED_SWITCH_RESOLVED'> {
  readonly player: PlayerSlot;
  readonly defendingPlayer: PlayerSlot | null;
  readonly newActiveCardName: string | null;
}

/** El atacante terminó de elegir las cartas en una búsqueda de mazo (#464, #501 PR3). */
export interface DeckSearchResolvedEvent extends BaseMatchEvent<'DECK_SEARCH_RESOLVED'> {
  readonly player: PlayerSlot;
  readonly attackName: string | null;
  readonly pickedCardNames: string[];
  readonly deckSearchDestination: string | null;
}

export interface PlayCardEvent extends BaseMatchEvent<'PLAY_CARD'> {
  readonly player: PlayerSlot;
  /** Played Trainer/Item/Stadium/Tool id (xy1-122, etc.) (#402). */
  readonly cardId: string;
  /** Played card name (Professor Sycamore, …) for the log/registro narration (#402). */
  readonly cardName: string;
  /** Name of the chosen target Pokémon/discard card, or `null` for `mode: 'none'`. */
  readonly targetCardName: string | null;
}

export interface EnergyAttachedEvent extends BaseMatchEvent<'ENERGY_ATTACHED'> {
  readonly player: PlayerSlot;
  readonly cardId: string;
  readonly cardName: string;
  readonly targetCardName: string | null;
}

export interface EffectDamageEvent extends BaseMatchEvent<'EFFECT_DAMAGE'> {
  readonly player: PlayerSlot;
  readonly damagedCardName: string | null;
  readonly damage: number;
  readonly damageSourceName: string | null;
}

/** Unión discriminada de todos los eventos posibles. */
export type MatchEvent =
  | TurnStartedEvent
  | AttackResolvedEvent
  | ConditionAppliedEvent
  | KnockoutEvent
  | PrizeTakenEvent
  | MulliganBonusDrawnEvent
  | MulliganDeclaredEvent
  | PlayCardEvent
  | CardDrawnEvent
  | HealedEvent
  | EnergyDiscardedEvent
  | EnergyAttachedEvent
  | EffectDamageEvent
  | EnergyAttachedByEffectEvent
  | EnergyMovedEvent
  | ToolDiscardedEvent
  | CardsDiscardedFromDeckEvent
  | ConditionsRemovedEvent
  | HandShuffledIntoDeckEvent
  | BenchDamagedEvent
  | RecoilAppliedEvent
  | DamageCountersMovedEvent
  | ModifierInstalledEvent
  | ModifierExpiredEvent
  | WeaknessResistanceCancelledEvent
  | CoinFlipResolvedEvent
  | CoinFlipForEffectEvent
  | ForcedSwitchResolvedEvent
  | DeckSearchResolvedEvent
  | MatchFinishedEvent
  | SuddenDeathRoundStartEvent;

/** Type guard runtime — útil para descartar eventos con `type` desconocido. */
export function isMatchEventType(value: unknown): value is MatchEventType {
  return typeof value === 'string' && (MATCH_EVENT_TYPES as readonly string[]).includes(value);
}
