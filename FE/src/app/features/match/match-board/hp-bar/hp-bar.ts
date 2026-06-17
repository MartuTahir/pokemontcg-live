import { ChangeDetectionStrategy, Component, computed, input } from '@angular/core';

/**
 * Placa de PS estilo GBA (north-star §Carta activa). Etiqueta "PS" +
 * barra fina horizontal + números actual/max. El color de la barra
 * cambia con el porcentaje de vida (verde > 55%, amarillo > 28%, rojo).
 *
 * Diseñada para integrarse sutilmente al costado del activo, sin
 * competir con el resto de elementos: chrome mínimo, paleta del DS,
 * tamaños compactos via clamp.
 */
@Component({
  selector: 'app-hp-bar',
  imports: [],
  templateUrl: './hp-bar.html',
  styleUrl: './hp-bar.scss',
  changeDetection: ChangeDetectionStrategy.OnPush,
  host: {
    class: 'hp-bar',
    '[class.hp-bar--high]': "variant() === 'high'",
    '[class.hp-bar--mid]': "variant() === 'mid'",
    '[class.hp-bar--low]': "variant() === 'low'",
  },
})
export class MatchHpBar {
  readonly current = input.required<number>();
  readonly max = input.required<number>();

  /** Porcentaje de vida (0–100), saneado para evitar valores fuera de rango. */
  protected readonly percent = computed(() => {
    const max = Math.max(this.max(), 1); // evita división por cero
    const pct = (this.current() / max) * 100;
    return Math.max(0, Math.min(100, pct));
  });

  /** Discriminador de color de la barra (mismas reglas del north-star). */
  protected readonly variant = computed<'high' | 'mid' | 'low'>(() => {
    const pct = this.percent();
    if (pct > 55) return 'high';
    if (pct > 28) return 'mid';
    return 'low';
  });

  /** Ancho del fill como porcentaje literal para el style binding. */
  protected readonly fillWidth = computed(() => `${this.percent()}%`);
}
