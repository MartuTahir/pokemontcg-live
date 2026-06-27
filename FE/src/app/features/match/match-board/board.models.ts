/**
 * View-models del tablero (MB-07). El `MatchBoardFacadeService` mapea el
 * `MatchState` crudo del WebSocket a estas formas listas para render, de modo
 * que MB-02..MB-12 dibujen el tablero SIN tocar `MatchState`/`MatchCard`
 * directamente (criterio de aceptación de #307).
 */

import type { MatchStatusName } from '../domain/match-state';
import type { TargetRef } from '../domain/player-action';

/**
 * Estado de alto nivel de la partida que el tablero consume. Alias del
 * `MatchStatusName` del dominio (`WAITING | SETUP | ACTIVE | FINISHED`). El
 * `MatchStatus` de `shared/models/match.model.ts` es el contrato del lobby:
 * mismo set de estados, pero solo `id` + `status` (sin tablero).
 */
export type MatchStatus = MatchStatusName;

/**
 * Resultado de la partida desde la perspectiva del jugador autenticado (MB-11):
 * el facade resuelve `winner` contra `youSlot` para que la pantalla de fin no
 * tenga que recordar el slot propio ni tocar `MatchState` crudo.
 */
export type MatchOutcome = 'WIN' | 'LOSE' | 'TIE';

/** Ataque listo para render: copia estable del wire de match. */
export interface AttackView {
  readonly name: string;
  readonly baseDamage: number | null;
  readonly energyCost: string[];
  readonly effectText: string | null;
}

/** Carta lista para render: todo lo que la UI necesita, sin acceder al wire. */
export interface CardView {
  readonly id: string;
  readonly name: string;
  /** Tipo de carta del engine (`POKEMON_BASICO`, `ENTRENADOR`, `ENERGIA_*`, …). */
  readonly kind: string;
  readonly elementType: string;
  readonly hp: number | null;
  readonly weaknessType: string | null;
  readonly resistanceType: string | null;
  readonly retreatCost: number | null;
  readonly evolvesFrom: string | null;
  /** Arte XY1 de la carta en inglés. El componente cae al placeholder si falla la carga. */
  readonly imageUrl: string;
  /** Arte en español (TCGDex); absent si no disponible. */
  readonly imageUrlEs?: string | null;
  readonly attacks: AttackView[];
}

/**
 * Pokémon en un slot (activo o banca) con su estado de combate ya derivado:
 * `currentHp`/`maxHp` evitan que cada consumidor recalcule daño contra PS.
 */
export interface PokemonSlotView {
  readonly card: CardView;
  /** PS máximos de la carta (`null` si la carta no declara PS). */
  readonly maxHp: number | null;
  /** PS actuales = `maxHp - damage`, nunca negativo (`null` si no hay PS). */
  readonly currentHp: number | null;
  /** Daño acumulado (en PS, tal como lo reporta el engine). */
  readonly damage: number;
  readonly attachedEnergies: CardView[];
  readonly energyCount: number;
  readonly attachedTool: CardView | null;
  /** Condiciones especiales activas (`ENVENENADO`, `DORMIDO`, …). */
  readonly conditions: string[];
  readonly enteredPlayThisTurn: boolean;
}

/**
 * Opción de target para el modal de selección (MB-10). El padre arma esta
 * lista y la pasa al componente; este no conoce las reglas de validez.
 */
export interface TargetOption {
  readonly ref: TargetRef;
  readonly label: string;
  readonly valid: boolean;
  readonly invalidReason?: string;
}

/** Entrada del registro lista para el panel `<match-action-log>` (Entregable 3). */
export interface ActionLogEntry {
  readonly seq: number;
  readonly turnNumber: number;
  readonly eventType: string;
  /** Detalle del evento como JSON serializado (el panel aún no lo parsea). */
  readonly payload: string;
  readonly createdAt: string;
}
