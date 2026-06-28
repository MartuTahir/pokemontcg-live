/**
 * Mirror plano (1:1) del `MatchStateDto` que el BE empuja por STOMP a
 * `/user/queue/match/{id}/state` — ya filtrado por perspectiva del jugador
 * (#219): `you` lleva la mano completa, `opponent` solo `handCount` (RF-05).
 *
 * Replicado a mano porque el contrato del WebSocket no se autogenera vía
 * OpenAPI. Si el BE cambia el shape, los specs de `match-state.spec.ts`
 * deberían romper en compilación.
 */

/** Slot del jugador en el wire (engine `Player` enum). */
export type PlayerSlot = 'ONE' | 'TWO';

/** Ganador al cerrar la partida (RF-01f). */
export type MatchWinner = 1 | 2 | 'TIE' | null;

/**
 * Por qué terminó la partida (RF-01f) — espejo del enum `MatchEndReason` del BE,
 * serializado por nombre. `null` mientras la partida sigue en juego.
 */
export type MatchEndReason = 'PRIZES' | 'KNOCKOUT' | 'DECK_OUT' | 'SURRENDER' | 'SUDDEN_DEATH' | null;

/** Estado de alto nivel del match (engine `MatchStatus` enum). */
export type MatchStatusName = 'WAITING' | 'SETUP' | 'ACTIVE' | 'FINISHED';

/** Fase del flujo interactivo de setup (RF-01a, #349). `null` fuera del setup. */
export type SetupPhase =
  | 'COIN_FLIP_PENDING'
  | 'CHOOSE_STARTER_PENDING'
  | 'MULLIGAN_BONUS_PENDING'
  | 'PLACEMENT_PENDING';

/** Fase del turno (engine `TurnPhase` enum). */
export type TurnPhaseName =
  | 'DRAW'
  | 'MAIN'
  | 'ATTACK'
  | 'BETWEEN_TURNS'
  | 'AWAIT_REPLACEMENT'
  | 'AWAIT_PRIZE_SELECTION'
  | 'AWAIT_FORCED_SWITCH'
  | 'AWAIT_DECK_SEARCH';

/** Definición pública de una carta — espejo del `CardDto`. */
export interface MatchAttack {
  readonly name: string;
  readonly nameEs?: string | null;
  readonly baseDamage: number | null;
  readonly energyCost: string[];
  readonly effectText: string | null;
}

export interface MatchCard {
  readonly id: string;
  readonly name: string;
  readonly type: string;
  readonly elementType: string;
  readonly hp: number | null;
  readonly weaknessType: string | null;
  readonly resistanceType: string | null;
  readonly retreatCost: number | null;
  readonly evolvesFrom: string | null;
  /** URL del arte de la carta en inglés (xy1, pokemontcg.io). El BE garantiza non-null. */
  readonly imageUrl: string;
  /** URL del arte en español (TCGDex); absent si la carta no tiene cardNumber. */
  readonly imageUrlEs?: string | null;
  readonly attacks: MatchAttack[];
}

/**
 * Tipos de modifier turn-spanning que emite el engine (#470). Viajan en el
 * wire como SCREAMING_SNAKE — ver `MatchStateDtoMapper#toActiveModifierDto`
 * en el BE; la tabla PascalCase de la issue #500 es ilustrativa, no el
 * contrato real. `string` deja pasar tipos futuros sin romper compilación;
 * `MatchActiveModifier` resuelve el fallback en runtime.
 */
export type ActiveModifierType =
  | 'PREVENT_DAMAGE'
  | 'DAMAGE_REDUCTION'
  | 'DISABLE_ATTACK'
  | 'DISABLE_RETREAT'
  | 'DISABLE_ABILITY'
  | 'REUSE_LOCK'
  | 'PARRY_ON_ATTACK';

/**
 * Modifier turn-spanning activo sobre un Pokémon — espejo del
 * `ActiveModifierDto` (#470). NO es una condición especial: es la secuela de
 * un ataque/habilidad que sobrevive turnos (`turnsRemaining` = TTL). `owner`
 * indica de qué lado del board nació; el badge se monta sobre el Pokémon
 * cuyo `activeModifiers` no está vacío. `amount` solo aplica a
 * `DAMAGE_REDUCTION`; `attackName` solo a `REUSE_LOCK`.
 */
export interface MatchActiveModifier {
  readonly type: ActiveModifierType | string;
  readonly owner: PlayerSlot;
  readonly turnsRemaining: number;
  readonly amount?: number | null;
  readonly attackName?: string | null;
}

/** Pokémon en juego con su estado mutable — espejo del `CardInPlayDto`. */
export interface MatchCardInPlay {
  readonly card: MatchCard;
  readonly damageCounters: number;
  readonly attachedEnergies: MatchCard[];
  readonly attachedTool: MatchCard | null;
  readonly conditions: string[];
  readonly enteredPlayThisTurn: boolean;
  /** Modifiers turn-spanning activos (#470). Vacío cuando no hay ninguno. */
  readonly activeModifiers: readonly MatchActiveModifier[];
}

/** Progreso de premios — espejo del `PrizesDto`. */
export interface MatchPrizes {
  readonly taken: number;
  readonly remaining: number;
}

/** Vista propia (`you`): mano completa visible (RF-05). */
export interface MatchPlayerView {
  readonly active: MatchCardInPlay | null;
  /** Banca sparse: cada índice corresponde al slot físico (0–4); `null` = slot vacío. */
  readonly bench: (MatchCardInPlay | null)[];
  readonly hand: MatchCard[];
  readonly deckCount: number;
  readonly discardPile: MatchCard[];
  readonly prizes: MatchPrizes;
  readonly needsActiveReplacement: boolean;
  /**
   * #409 — `true` cuando este jugador acaba de causar un KO y debe elegir
   * cuál carta de premio reclamar. Derivado por el BE desde
   * `pendingPrizeSelections > 0 && currentPlayer === yourSlot`. La carta
   * permanece face-down hasta que el jugador la elige.
   */
  readonly needsPrizeSelection: boolean;
  /**
   * #464 — `true` cuando este jugador debe elegir un Pokémon de su banca para
   * reemplazar al activo (efecto Whirlwind / Fling Away).
   */
  readonly needsForcedSwitch: boolean;
  /** Whether the player has already retreated their Active this turn (RF-01b: 1 per turn). */
  readonly retreatedThisTurn: boolean;
}

/** Vista del oponente: mano oculta, solo `handCount` (RF-05 / RNF-05). */
export interface MatchOpponentView {
  readonly active: MatchCardInPlay | null;
  /** Banca sparse: cada índice corresponde al slot físico (0–4); `null` = slot vacío. */
  readonly bench: (MatchCardInPlay | null)[];
  readonly handCount: number;
  readonly deckCount: number;
  readonly discardPile: MatchCard[];
  readonly prizes: MatchPrizes;
  readonly needsActiveReplacement: boolean;
  /**
   * #409 — `true` cuando el rival está eligiendo su carta de premio. El FE
   * propio usa este flag para bloquear sus acciones mientras la pausa
   * resuelve. Nunca expone el contenido de la carta.
   */
  readonly needsPrizeSelection: boolean;
  /**
   * #464 — `true` cuando el rival debe elegir un Pokémon de su banca para
   * reemplazar al activo (Whirlwind / Fling Away).
   */
  readonly needsForcedSwitch: boolean;
}

/**
 * #464 Cat. B — spec de búsqueda de mazo, solo visible para el atacante.
 * El BE lo serializa como `PendingDeckSearchDto`; `null` para el oponente.
 */
export interface PendingDeckSearch {
  readonly maxCount: number;
  /** Descripción legible del filtro: "any", "byName:Frogadier", "basicEnergy:FAIRY". */
  readonly filterDescription: string;
  /** Destino de las cartas elegidas: "HAND", "BENCH", "ATTACH_TO_ANY". */
  readonly destination: string;
  /** IDs de las cartas del mazo que cumplen el filtro. */
  readonly eligibleCardIds: string[];
}

/** Quién juega y en qué fase del turno (RF-01b). */
export interface MatchCurrentTurn {
  readonly player: 1 | 2;
  readonly phase: TurnPhaseName;
  readonly turnNumber: number;
}

/**
 * Entrada del log append-only del match. `payload` viaja como JSON serializado
 * (el BE almacena el detalle del evento como string) — el FE no lo parsea
 * todavía; cuando MB-02 lo necesite, se hace en el adapter del tablero.
 */
export interface MatchLogEntry {
  readonly seq: number;
  readonly turnNumber: number;
  readonly eventType: string;
  readonly payload: string;
  readonly createdAt: string;
}

/** Tablero completo desde la perspectiva del jugador autenticado. */
export interface MatchState {
  readonly matchId: number;
  readonly state: MatchStatusName;
  /**
   * Slot propio del viewer (`1` o `2`). El backend lo deriva de la perspectiva
   * en cada frame, así el FE sabe de quién es el turno
   * (`currentTurn.player === youSlot`) sin recordar su slot entre reloads.
   */
  readonly youSlot: 1 | 2;
  /** Username del jugador autenticado, resuelto por el BE desde el roster. */
  readonly yourUsername: string;
  /** Username del oponente, resuelto por el BE desde el roster. */
  readonly opponentUsername: string;
  readonly currentTurn: MatchCurrentTurn;
  readonly you: MatchPlayerView;
  readonly opponent: MatchOpponentView;
  readonly sharedStadium: MatchCardInPlay | null;
  readonly log: MatchLogEntry[];
  readonly winner: MatchWinner;
  /** Razón de cierre (RF-01f), o `null` mientras la partida sigue en juego. */
  readonly endReason: MatchEndReason;
  /** Fase del flujo interactivo de setup (RF-01a, #349). `null` cuando no está en SETUP. */
  readonly setupPhase: SetupPhase | null;
  /** Slot (1|2) del jugador que elige la cara de la moneda. `null` fuera de COIN_FLIP_PENDING. */
  readonly coinFlipChooserSlot: 1 | 2 | null;
  /** Slot (1|2) del ganador de la moneda. `null` hasta que se resuelva el flip. */
  readonly coinFlipWinnerSlot: 1 | 2 | null;
  /** Max optional bonus cards the viewer may draw while setup waits for mulligan choice. */
  readonly mulliganBonusAvailable: number | null;
  /**
   * `true` cuando el jugador autenticado ya envió `CONFIRM_PLACEMENT` pero el
   * rival aún no confirmó. `false` en cualquier otro estado (incluido cuando la
   * partida ya activó). Espejo del `yourSetupConfirmed` del `MatchStateDto`.
   */
  readonly yourSetupConfirmed: boolean;
  /**
   * #464 Cat. B — spec de búsqueda de mazo. Solo presente cuando la fase es
   * `AWAIT_DECK_SEARCH` y este jugador es el atacante. `null` para el rival o
   * fuera de esa fase (privacidad: el atacante ve las cartas elegibles, el
   * defensor no).
   */
  readonly pendingDeckSearch: PendingDeckSearch | null;
}
