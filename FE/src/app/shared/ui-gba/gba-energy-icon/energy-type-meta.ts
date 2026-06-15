import { ElementType } from '../../models/card.model';

/** Display metadata for an energy/element type icon. */
export interface EnergyTypeMeta {
  /** Accessible name (Spanish), used as the icon's aria-label. */
  readonly label: string;
  /** Short white glyph rendered inside the disc (1-2 unique chars). */
  readonly code: string;
}

/**
 * Single source of truth mapping each {@link ElementType} to its icon metadata
 * (FD-22). The disc color is NOT here — it comes from the `--type-<name>` token
 * in `styles/_tokens.scss`, so colors stay in the design-system token layer.
 */
export const ENERGY_TYPE_META: Record<ElementType, EnergyTypeMeta> = {
  FIRE: { label: 'Fuego', code: 'F' },
  WATER: { label: 'Agua', code: 'A' },
  GRASS: { label: 'Planta', code: 'P' },
  LIGHTNING: { label: 'Rayo', code: 'E' },
  PSYCHIC: { label: 'Psíquico', code: 'Ps' },
  FIGHTING: { label: 'Lucha', code: 'L' },
  DARKNESS: { label: 'Oscuro', code: 'O' },
  METAL: { label: 'Metal', code: 'M' },
  FAIRY: { label: 'Hada', code: 'H' },
  DRAGON: { label: 'Dragón', code: 'D' },
  COLORLESS: { label: 'Incoloro', code: 'I' },
};
