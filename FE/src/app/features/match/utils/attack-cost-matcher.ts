import {
  type ElementType,
  normalizeElementType,
} from '../../../shared/models/card.model';

/** Resultado de evaluar el costo de un ataque contra las energías unidas. */
export interface AttackCostMatchResult {
  /** `true` si las energías unidas cubren todo el costo del ataque. */
  readonly canPay: boolean;
  /**
   * Símbolos del costo que quedaron sin cubrir (multiset, no ordenado respecto
   * al costo original). Sirve para pintar en rojo las energías faltantes.
   */
  readonly missing: readonly ElementType[];
}

/**
 * Decide si las energías unidas a un Pokémon alcanzan para pagar el costo de un
 * ataque y enumera lo que falta. Es la fuente de verdad del FE para habilitar o
 * deshabilitar los botones de ataque y para el feedback visual de costo.
 *
 * El backend valida de nuevo (nunca confiamos en el cliente para reglas); esta
 * util solo controla el feedback inmediato de la UI.
 *
 * Normaliza ambos inputs vía `normalizeElementType` porque llegan en formatos
 * distintos: las energías unidas vienen del wire en minúsculas (`'fire'`) y los
 * costos impresos del set en Title-Case (`'Fire'`, `'Colorless'`).
 *
 * Algoritmo greedy en dos pasadas:
 *   1. Costos de color específico: deben pagarse con su color exacto.
 *   2. Costos incoloros (`COLORLESS`): los paga cualquier energía sobrante.
 * El orden importa: resolver los específicos PRIMERO evita malgastar una energía
 * de color que un símbolo específico todavía necesita.
 */
export function matchAttackCost(
  attachedEnergies: readonly string[],
  attackCost: readonly string[],
): AttackCostMatchResult {
  const cost = attackCost.map(normalizeElementType);
  // Pool mutable de energías disponibles: cada una se consume una sola vez.
  const available: (ElementType | null)[] = attachedEnergies.map(normalizeElementType);
  const missing: ElementType[] = [];

  const consume = (predicate: (energy: ElementType) => boolean): boolean => {
    const idx = available.findIndex((energy) => energy !== null && predicate(energy));
    if (idx === -1) return false;
    available[idx] = null;
    return true;
  };

  // Pasada 1 — color específico contra su color exacto.
  for (const symbol of cost) {
    if (symbol === 'COLORLESS') continue;
    if (!consume((energy) => energy === symbol)) missing.push(symbol);
  }

  // Pasada 2 — incoloros contra cualquier energía restante.
  for (const symbol of cost) {
    if (symbol !== 'COLORLESS') continue;
    if (!consume(() => true)) missing.push('COLORLESS');
  }

  return { canPay: missing.length === 0, missing };
}
