import { ElementType } from '../../models/card.model';

/**
 * Single source of truth for each {@link ElementType}'s accessible name (Spanish),
 * used as the icon's aria-label (FD-22). The visual glyph is an inline SVG inside
 * the component template; the disc color comes from the `--type-<name>` token in
 * `styles/_tokens.scss`, so colors stay in the design-system token layer.
 */
export const ENERGY_TYPE_LABELS: Record<ElementType, string> = {
  FIRE: 'Fuego',
  WATER: 'Agua',
  GRASS: 'Planta',
  LIGHTNING: 'Rayo',
  PSYCHIC: 'Psíquico',
  FIGHTING: 'Lucha',
  DARKNESS: 'Oscuro',
  METAL: 'Metal',
  FAIRY: 'Hada',
  DRAGON: 'Dragón',
  COLORLESS: 'Incoloro',
};
