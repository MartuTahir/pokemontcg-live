import { ChangeDetectionStrategy, Component, computed, input } from '@angular/core';

type KnownStatus =
  | 'dormido'
  | 'quemado'
  | 'confundido'
  | 'paralizado'
  | 'envenenado';

interface StatusBadgeConfig {
  readonly key: KnownStatus | 'unknown';
  readonly icon: string;
  readonly label: string;
  readonly ariaLabel: string;
}

const STATUS_CONFIGS: Record<KnownStatus, StatusBadgeConfig> = {
  dormido: {
    key: 'dormido',
    icon: 'Z',
    label: 'Sueño',
    ariaLabel: 'Condición especial: Dormido',
  },
  quemado: {
    key: 'quemado',
    icon: 'F',
    label: 'Quemado',
    ariaLabel: 'Condición especial: Quemado',
  },
  confundido: {
    key: 'confundido',
    icon: '?',
    label: 'Confusión',
    ariaLabel: 'Condición especial: Confundido',
  },
  paralizado: {
    key: 'paralizado',
    icon: '!',
    label: 'Parálisis',
    ariaLabel: 'Condición especial: Paralizado',
  },
  envenenado: {
    key: 'envenenado',
    icon: 'V',
    label: 'Veneno',
    ariaLabel: 'Condición especial: Envenenado',
  },
};

const STATUS_ALIASES: ReadonlyMap<string, KnownStatus> = new Map([
  ['ASLEEP', 'dormido'],
  ['DORMIDO', 'dormido'],
  ['BURNED', 'quemado'],
  ['QUEMADO', 'quemado'],
  ['CONFUSED', 'confundido'],
  ['CONFUNDIDO', 'confundido'],
  ['PARALYZED', 'paralizado'],
  ['PARALIZADO', 'paralizado'],
  ['POISONED', 'envenenado'],
  ['ENVENENADO', 'envenenado'],
]);

const UNKNOWN_STATUS: StatusBadgeConfig = {
  key: 'unknown',
  icon: '*',
  label: 'Estado',
  ariaLabel: 'Condición especial activa',
};

@Component({
  selector: 'gba-status-badge',
  imports: [],
  templateUrl: './gba-status-badge.html',
  styleUrl: './gba-status-badge.scss',
  changeDetection: ChangeDetectionStrategy.OnPush,
  host: {
    class: 'gba-status-badge',
    '[class.gba-status-badge--dormido]': "config().key === 'dormido'",
    '[class.gba-status-badge--quemado]': "config().key === 'quemado'",
    '[class.gba-status-badge--confundido]': "config().key === 'confundido'",
    '[class.gba-status-badge--paralizado]': "config().key === 'paralizado'",
    '[class.gba-status-badge--envenenado]': "config().key === 'envenenado'",
    '[class.gba-status-badge--unknown]': "config().key === 'unknown'",
    '[attr.aria-label]': 'config().ariaLabel',
  },
})
export class GbaStatusBadge {
  readonly condition = input.required<string>();

  protected readonly config = computed(() => {
    const normalized = STATUS_ALIASES.get(this.condition().trim().toUpperCase());
    return normalized ? STATUS_CONFIGS[normalized] : UNKNOWN_STATUS;
  });
}
