import { ChangeDetectionStrategy, Component, computed, input } from '@angular/core';

/** Semántica de color del valor flotante (mapea a tokens del design system). */
export type FloatingTextTone = 'damage' | 'heal' | 'neutral';

/** Duración (ms) de la animación rise+fade. El padre limpia el cue tras esto. */
export const FLOATING_TEXT_DURATION_MS = 800;

/**
 * #502 — Primitiva reusable de feedback: un valor (`−20`, `+10`, …) que flota
 * hacia arriba y se desvanece sobre el slot al que se monta. Presentacional
 * puro; el padre controla qué/cuándo vía `value` + `playing` (mismo contrato
 * que los overlays de condiciones/ataque). Coloreado por tokens:
 * `damage → --color-danger`, `heal → --color-success`, `neutral → --ink-medium`.
 *
 * Montar dentro de un contenedor `position: relative` (el `:host` es absolute).
 */
@Component({
  selector: 'gba-floating-text',
  imports: [],
  templateUrl: './gba-floating-text.html',
  styleUrl: './gba-floating-text.scss',
  changeDetection: ChangeDetectionStrategy.OnPush,
})
export class GbaFloatingText {
  readonly value = input<string | number | null>(null);
  readonly tone = input<FloatingTextTone>('neutral');
  readonly playing = input(false);

  protected readonly className = computed(
    () => `gba-floating-text gba-floating-text--${this.tone()}`,
  );
}
