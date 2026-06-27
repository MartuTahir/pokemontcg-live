import { ChangeDetectionStrategy, Component, computed, input } from '@angular/core';

/**
 * Tipos conocidos de modifier turn-spanning (SCREAMING_SNAKE del wire #470).
 * Definidos localmente para que el átomo de `shared/ui-gba` NO dependa del
 * dominio de `features/match`; `MatchActiveModifier` es estructuralmente
 * asignable a `ModifierBadgeView`.
 */
type ActiveModifierType =
  | 'PREVENT_DAMAGE'
  | 'DAMAGE_REDUCTION'
  | 'DISABLE_ATTACK'
  | 'DISABLE_RETREAT'
  | 'DISABLE_ABILITY'
  | 'REUSE_LOCK'
  | 'PARRY_ON_ATTACK';

/** Subconjunto del modifier que el badge necesita para pintarse. */
export interface ModifierBadgeView {
  readonly type: ActiveModifierType | string;
  readonly turnsRemaining: number;
  readonly amount?: number | null;
  readonly attackName?: string | null;
}

/** Categoría visual: define el color del badge (positivo vs. advertencia). */
type ModifierCategory = 'defensive' | 'block' | 'unknown';

interface ModifierBadgeConfig {
  /** Clave estable para tests/clases (`data-modifier-type`). */
  readonly key: string;
  readonly category: ModifierCategory;
  /** Glifo corto, pixel-font safe — el detalle vive en el tooltip/aria-label. */
  readonly icon: string;
}

/**
 * Configuración por tipo de modifier turn-spanning (#470/#500). Defensivos
 * (escudo, reducción, parry) van en token positivo; bloqueos (no atacar,
 * no retirarse, etc.) en token de advertencia.
 */
const MODIFIER_CONFIGS: Record<ActiveModifierType, ModifierBadgeConfig> = {
  PREVENT_DAMAGE: { key: 'prevent-damage', category: 'defensive', icon: 'I' },
  DAMAGE_REDUCTION: { key: 'damage-reduction', category: 'defensive', icon: '-' },
  PARRY_ON_ATTACK: { key: 'parry-on-attack', category: 'defensive', icon: 'P' },
  DISABLE_ATTACK: { key: 'disable-attack', category: 'block', icon: 'A' },
  DISABLE_RETREAT: { key: 'disable-retreat', category: 'block', icon: 'R' },
  DISABLE_ABILITY: { key: 'disable-ability', category: 'block', icon: 'H' },
  REUSE_LOCK: { key: 'reuse-lock', category: 'block', icon: 'L' },
};

const UNKNOWN_MODIFIER: ModifierBadgeConfig = {
  key: 'unknown',
  category: 'unknown',
  icon: '*',
};

/**
 * Badge chico que se monta sobre la carta de un Pokémon con un modifier
 * turn-spanning activo. NO es una condición especial (`gba-status-badge`):
 * es la secuela de un ataque/habilidad que sobrevive turnos, por eso usa su
 * propia paleta (defensivo/bloqueo) y muestra el TTL (`turnsRemaining`).
 * El texto humano completo va en `aria-label`/`title` (tooltip accesible).
 */
@Component({
  selector: 'gba-modifier-badge',
  imports: [],
  templateUrl: './gba-modifier-badge.html',
  styleUrl: './gba-modifier-badge.scss',
  changeDetection: ChangeDetectionStrategy.OnPush,
  host: {
    class: 'gba-modifier-badge',
    role: 'img',
    '[class.gba-modifier-badge--defensive]': "config().category === 'defensive'",
    '[class.gba-modifier-badge--block]': "config().category === 'block'",
    '[class.gba-modifier-badge--unknown]': "config().category === 'unknown'",
    '[attr.data-modifier-type]': 'config().key',
    '[attr.aria-label]': 'description()',
    '[attr.title]': 'description()',
  },
})
export class GbaModifierBadge {
  readonly modifier = input.required<ModifierBadgeView>();

  protected readonly config = computed<ModifierBadgeConfig>(() => {
    const type = this.modifier().type as ActiveModifierType;
    return MODIFIER_CONFIGS[type] ?? UNKNOWN_MODIFIER;
  });

  /** Solo mostramos el contador cuando el TTL es informativo (> 0). */
  protected readonly showTurns = computed<boolean>(
    () => this.modifier().turnsRemaining > 0,
  );

  /** Texto humano en español (tono de voz del design system). */
  protected readonly description = computed<string>(() => {
    const m = this.modifier();
    switch (m.type) {
      case 'PREVENT_DAMAGE':
        return 'Inmune al daño este turno';
      case 'DAMAGE_REDUCTION':
        return `Reduce el daño recibido en ${m.amount ?? 0}`;
      case 'DISABLE_ATTACK':
        return 'No puede atacar el próximo turno';
      case 'DISABLE_RETREAT':
        return 'No puede retirarse el próximo turno';
      case 'DISABLE_ABILITY':
        return 'Habilidad bloqueada el próximo turno';
      case 'REUSE_LOCK':
        return `No puede volver a usar ${m.attackName ?? 'ese ataque'}`;
      case 'PARRY_ON_ATTACK':
        return 'Si lo atacan, contraataca con una tirada de moneda';
      default:
        return 'Efecto activo';
    }
  });
}
