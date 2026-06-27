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
  'ENERGY_ATTACHED',
  'EFFECT_DAMAGE',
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
  | EnergyAttachedEvent
  | EffectDamageEvent
  | MatchFinishedEvent
  | SuddenDeathRoundStartEvent;

/** Type guard runtime — útil para descartar eventos con `type` desconocido. */
export function isMatchEventType(value: unknown): value is MatchEventType {
  return typeof value === 'string' && (MATCH_EVENT_TYPES as readonly string[]).includes(value);
}
