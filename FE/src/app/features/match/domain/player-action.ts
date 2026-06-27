/**
 * Mirror del `PlayerActionMessage` que el FE manda a
 * `/app/match/{id}/action` (#216, #315). Cada variante es discriminada por
 * `type` (consistente con `@JsonTypeInfo(Id.NAME, property = "type")`).
 *
 * El campo `actor` NO va en el wire — el controller lo deriva del Principal
 * autenticado (RF-05 / #216, `MatchWebSocketController` javadoc).
 */

/**
 * Mirror del `int ownerSlot` del `TargetRefDto`: 1 para `Player.ONE`, 2 para
 * `Player.TWO`. Mismo shape numérico que `MatchState.youSlot`, deliberadamente
 * distinto del `PlayerSlot = 'ONE' | 'TWO'` que usan los eventos públicos.
 */
export type OwnerSlot = 1 | 2;

export const PLAYER_ACTION_TYPES = [
  // Setup actions (RF-01a, #349)
  'CHOOSE_SIDE',
  'CHOOSE_STARTER',
  'PLACE_ACTIVE_SETUP',
  'PLACE_BENCH_SETUP',
  'CONFIRM_PLACEMENT',
  'MULLIGAN_BONUS',
  // In-game actions
  'PLACE_BASIC',
  'EVOLVE',
  'ATTACH_ENERGY',
  'PLAY_TRAINER',
  'USE_ABILITY',
  'RETREAT',
  'ATTACK',
  'END_TURN',
  'PROMOTE',
  'TAKE_PRIZE',
  'DECK_SEARCH_RESULT',
] as const;

export type PlayerActionType = (typeof PLAYER_ACTION_TYPES)[number];

/** Sub-DTO: mirror de `BoardPositionDto.SlotDto`. */
export type BoardSlot = 'ACTIVE' | 'BENCH';

/** Mirror de `BoardPositionDto`. `benchIndex` se ignora si `slot === 'ACTIVE'`. */
export interface BoardPosition {
  readonly slot: BoardSlot;
  readonly benchIndex: number;
}

/** Mirror de `TargetRefDto`. */
export interface TargetRef {
  readonly ownerSlot: OwnerSlot;
  readonly position: BoardPosition;
}

interface BasePlayerAction<T extends PlayerActionType> {
  readonly type: T;
}

// ---- Setup actions (RF-01a, #349) -------------------------------------------

export interface ChooseSideAction extends BasePlayerAction<'CHOOSE_SIDE'> {
  readonly side: 'HEADS' | 'TAILS';
}

export interface ChooseStarterAction extends BasePlayerAction<'CHOOSE_STARTER'> {
  readonly choice: 'SELF' | 'OPPONENT';
}

export interface PlaceActiveSetupAction extends BasePlayerAction<'PLACE_ACTIVE_SETUP'> {
  readonly cardId: string;
}

export interface PlaceBenchSetupAction extends BasePlayerAction<'PLACE_BENCH_SETUP'> {
  readonly cardId: string;
  readonly benchIndex: number;
}

export type ConfirmPlacementAction = BasePlayerAction<'CONFIRM_PLACEMENT'>;

export interface MulliganBonusAction extends BasePlayerAction<'MULLIGAN_BONUS'> {
  readonly cardsToDraw: number;
}

// ---- In-game actions ---------------------------------------------------------

export interface PlaceBasicAction extends BasePlayerAction<'PLACE_BASIC'> {
  readonly cardId: string;
  readonly benchIndex: number;
}

export interface EvolveAction extends BasePlayerAction<'EVOLVE'> {
  readonly evolutionCardId: string;
  readonly target: BoardPosition;
}

export interface AttachEnergyAction extends BasePlayerAction<'ATTACH_ENERGY'> {
  readonly energyCardId: string;
  readonly target: BoardPosition;
}

export interface PlayTrainerAction extends BasePlayerAction<'PLAY_TRAINER'> {
  readonly trainerCardId: string;
  readonly targets: readonly TargetRef[];
  /** Id de la carta del descarte propio elegida por el jugador (#402: Max Revive). */
  readonly discardTargetCardId?: string;
  /** Ids de las cartas del mazo elegidas por el jugador (#445: Great Ball / Professor's Letter). */
  readonly deckTargetCardIds?: readonly string[];
}

export interface UseAbilityAction extends BasePlayerAction<'USE_ABILITY'> {
  readonly source: BoardPosition;
  readonly abilityId: string;
}

export interface RetreatAction extends BasePlayerAction<'RETREAT'> {
  readonly replacement: BoardPosition;
  readonly energiesToDiscardIds: readonly string[];
}

export interface AttackAction extends BasePlayerAction<'ATTACK'> {
  readonly attackName: string;
  readonly selectedTargets: readonly TargetRef[];
}

export type EndTurnAction = BasePlayerAction<'END_TURN'>;

export interface PromoteAction extends BasePlayerAction<'PROMOTE'> {
  readonly benchIndex: number;
}

/**
 * #409 — el atacante elige cuál carta de su pila de premios reclamar después
 * de causar un KO. El índice es la posición visual que el jugador tapeó; el
 * orden físico de la pila viaja oculto desde el setup.
 */
export interface TakePrizeAction extends BasePlayerAction<'TAKE_PRIZE'> {
  readonly prizeIndex: number;
}

/**
 * #464 Cat. B — el atacante devuelve las cartas elegidas de la búsqueda de
 * mazo (fase `AWAIT_DECK_SEARCH`). `attachTargets` solo es relevante cuando
 * `destination === 'ATTACH_TO_ANY'`; puede ir vacío para HAND / BENCH.
 */
export interface DeckSearchResultAction extends BasePlayerAction<'DECK_SEARCH_RESULT'> {
  readonly selectedCardIds: readonly string[];
  readonly attachTargets: readonly TargetRef[];
}

/** Unión discriminada — type-safe contra el sealed del BE. */
export type PlayerActionMessage =
  | ChooseSideAction
  | ChooseStarterAction
  | PlaceActiveSetupAction
  | PlaceBenchSetupAction
  | ConfirmPlacementAction
  | MulliganBonusAction
  | PlaceBasicAction
  | EvolveAction
  | AttachEnergyAction
  | PlayTrainerAction
  | UseAbilityAction
  | RetreatAction
  | AttackAction
  | EndTurnAction
  | PromoteAction
  | TakePrizeAction
  | DeckSearchResultAction;

/** Type guard runtime — útil para descartar payloads con `type` desconocido. */
export function isPlayerActionType(value: unknown): value is PlayerActionType {
  return typeof value === 'string' && (PLAYER_ACTION_TYPES as readonly string[]).includes(value);
}
