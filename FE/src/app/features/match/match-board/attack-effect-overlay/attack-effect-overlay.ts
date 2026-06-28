import { ChangeDetectionStrategy, Component, computed, input } from '@angular/core';

import type { ElementType } from '../../../../shared/models/card.model';

/**
 * #435 — Duración (ms) de cada animación de impacto por tipo de elemento. El
 * `match-board` la usa para limpiar el overlay (con margen) tras reproducirla.
 * Mismo orden de magnitud que las condiciones (#437): un golpe corto y legible.
 */
export const ATTACK_EFFECT_DURATION_MS: Record<ElementType, number> = {
  FIRE: 760,
  WATER: 720,
  GRASS: 700,
  LIGHTNING: 600,
  PSYCHIC: 780,
  FIGHTING: 640,
  DARKNESS: 740,
  METAL: 680,
  FAIRY: 760,
  DRAGON: 800,
  COLORLESS: 700,
};

/**
 * #435 — Overlay de impacto que se reproduce sobre el Pokémon **defensor**
 * cuando llega un `ATTACK_RESOLVED`. La animación se colorea según el tipo de
 * elemento del atacante vía los tokens `--type-*` del design system (igual que
 * `gba-energy-icon`), sin spritesheet — mismo enfoque CSS que el overlay de
 * condiciones (#437, `StatusEffectOverlay`).
 */
@Component({
  selector: 'app-attack-effect-overlay',
  imports: [],
  templateUrl: './attack-effect-overlay.html',
  styleUrl: './attack-effect-overlay.scss',
  changeDetection: ChangeDetectionStrategy.OnPush,
})
export class AttackEffectOverlay {
  readonly elementType = input<ElementType | null>(null);
  readonly playing = input(false);

  protected readonly effectClass = computed(() => {
    const type = this.elementType();
    return type === null
      ? 'attack-effect-overlay'
      : `attack-effect-overlay attack-effect-overlay--${type.toLowerCase()}`;
  });
}
