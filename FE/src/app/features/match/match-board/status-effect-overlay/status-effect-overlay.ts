import { ChangeDetectionStrategy, Component, computed, input } from '@angular/core';

import type { StatusConditionName } from '../../domain/match-event';

const CONDITION_CLASS: Record<StatusConditionName, string> = {
  DORMIDO: 'dormido',
  QUEMADO: 'quemado',
  CONFUNDIDO: 'confundido',
  PARALIZADO: 'paralizado',
  ENVENENADO: 'envenenado',
};

export const STATUS_EFFECT_DURATION_MS: Record<StatusConditionName, number> = {
  DORMIDO: 900,
  QUEMADO: 760,
  CONFUNDIDO: 920,
  PARALIZADO: 680,
  ENVENENADO: 820,
};

@Component({
  selector: 'app-status-effect-overlay',
  imports: [],
  templateUrl: './status-effect-overlay.html',
  styleUrl: './status-effect-overlay.scss',
  changeDetection: ChangeDetectionStrategy.OnPush,
})
export class StatusEffectOverlay {
  readonly condition = input<StatusConditionName | null>(null);
  readonly playing = input(false);

  protected readonly effectClass = computed(() => {
    const condition = this.condition();
    return condition === null
      ? 'status-effect-overlay'
      : `status-effect-overlay status-effect-overlay--${CONDITION_CLASS[condition]}`;
  });
}
