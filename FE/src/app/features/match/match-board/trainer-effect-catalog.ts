/**
 * Catálogo único de comportamiento de las cartas Entrenador/Objeto/Estadio/
 * Herramienta implementadas en xy1 (#402).
 *
 * Cada entrada describe:
 *  - `mode`: cómo se elige el target ('none' = sin selección, 'board' = click
 *    en slot del tablero, 'discard' = click en carta del descarte propio,
 *    'deck' = panel filtrado del mazo — fuera de scope en esta entrega).
 *  - `toast`: narración del efecto que se muestra cuando el BE confirma el
 *    PLAY_CARD vía WS. El placeholder `{name}` se reemplaza por el nombre del
 *    Pokémon/Carta target cuando aplica.
 *  - `side` (solo `mode: 'board'`): qué lado del tablero acepta el target. La
 *    eligibilidad fina (sin doble tool, requiere energía, etc.) vive en
 *    `trainerTargetInvalidReason` de `match-board.ts`.
 *
 * Cuando se sume soporte para nuevas cartas, agregar la entrada acá y la lógica
 * de eligibilidad correspondiente.
 */

export type TargetMode = 'none' | 'board' | 'discard' | 'deck';

export interface TrainerEffectSpec {
  readonly mode: TargetMode;
  /** Toast post-PLAY_CARD. `{name}` se reemplaza con el nombre del target. */
  readonly toast: string;
  /** Lado del tablero que acepta target — solo aplica a `mode: 'board'`. */
  readonly side?: 'self' | 'opponent';
  /** Cuántas cartas puede elegir el jugador en `mode: 'deck'`. Default: 1. */
  readonly maxSelect?: number;
}

export const TRAINER_EFFECT_CATALOG: Readonly<Record<string, TrainerEffectSpec>> = {
  // ---- mode 'none' (efecto inmediato, sin elección) -------------------------
  'xy1-122': { mode: 'none', toast: '¡Profesor Sycamore! Descartaste tu mano y robaste 7.' },
  'xy1-126': { mode: 'none', toast: '¡Shauna! Descartaste tu mano y robaste 5.' },
  'xy1-125': { mode: 'none', toast: '¡Roller Skates! Tiraste una moneda.' },
  'xy1-124': { mode: 'none', toast: '¡Red Card! El rival baraja su mano y roba 4.' },
  'xy1-127': { mode: 'none', toast: '¡Shadow Circle! Resistencia oscura activada.' },
  'xy1-117': { mode: 'none', toast: '¡Fairy Garden! El Estadio entró en juego.' },

  // ---- mode 'board' (elegís un Pokémon en el tablero) -----------------------
  'xy1-128': { mode: 'board', side: 'self', toast: '¡Super Potion! Curaste a {name}.' },
  'xy1-121': { mode: 'board', side: 'self', toast: '¡Muscle Band! Equipaste a {name}.' },
  'xy1-119': { mode: 'board', side: 'self', toast: '¡Hard Charm! Equipaste a {name}.' },
  'xy1-116': { mode: 'board', side: 'self', toast: '¡Evosoda! {name} evolucionó.' },
  'xy1-115': { mode: 'board', side: 'self', toast: '¡Cassius! {name} volvió al mazo.' },
  'xy1-129': { mode: 'board', side: 'opponent', toast: '¡Team Flare Grunt! Descartaste energía de {name}.' },

  // ---- mode 'discard' (elegís una carta del descarte propio) ----------------
  'xy1-120': { mode: 'discard', toast: '¡Max Revive! {name} volvió al tope del mazo.' },

  // ---- mode 'deck' (#445 — Great Ball / Professor's Letter) -----------------
  'xy1-118': { mode: 'deck', toast: '¡Great Ball! Buscaste a {name} en el mazo.' },
  'xy1-123': { mode: 'deck', maxSelect: 2, toast: '¡Professor\'s Letter! Buscaste energías en el mazo.' },
};

/** Devuelve el toast renderizado o `null` si la carta no está en el catálogo. */
export function renderTrainerToast(
  cardId: string,
  targetName: string | null,
): string | null {
  const spec = TRAINER_EFFECT_CATALOG[cardId];
  if (!spec) return null;
  return spec.toast.replace('{name}', targetName ?? '');
}
