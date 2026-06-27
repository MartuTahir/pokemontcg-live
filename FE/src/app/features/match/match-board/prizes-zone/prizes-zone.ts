import {
  ChangeDetectionStrategy,
  Component,
  effect,
  input,
  output,
  signal,
} from '@angular/core';
import { GbaCardBack } from '../../../../shared/ui-gba/gba-card-back/gba-card-back';

const TOTAL_PRIZES = 6;
const FLIP_DURATION_MS = 480;

/**
 * MB-09 — Zona de premios face-down + reveal al ganar premio.
 *
 * Renderiza siempre `TOTAL_PRIZES` slots (6). Los primeros `remaining()` se
 * pintan boca abajo (dorso GBA), y el resto vacíos. Cuando `remaining()` baja
 * (el jugador o el rival se llevó un premio), el slot que pasó de boca-abajo
 * a vacío hace una breve animación de flip para que el cambio sea visible.
 *
 * El componente no decide ganadas/perdedoras: lee solo el contador del
 * facade (`myPrizeCount\$` / análogo del rival). El espejo 180° del tablero lo
 * resuelve la posición del slot en `match-board.html`.
 */
@Component({
  selector: 'app-prizes-zone',
  standalone: true,
  imports: [GbaCardBack],
  templateUrl: './prizes-zone.html',
  styleUrl: './prizes-zone.scss',
  changeDetection: ChangeDetectionStrategy.OnPush,
  host: {
    role: 'list',
    'data-testid': 'prizes-zone',
    '[attr.aria-label]': 'ariaLabel()',
    '[attr.data-remaining]': 'remaining()',
  },
})
export class PrizesZone {
  /** Premios todavía boca abajo, de 0 a 6. */
  readonly remaining = input<number>(TOTAL_PRIZES);

  /** Label accesible — varía por jugador/rival ("Tus premios", "Premios del rival"). */
  readonly ariaLabel = input<string>('Premios');

  /**
   * Si `true`, el orden visual de los slots queda invertido (último → primero).
   * Lo usa el lado del rival para que el reveal "avance" desde su perspectiva
   * sin tener que duplicar la lógica.
   */
  readonly mirror = input<boolean>(false);

  /**
   * #409 — cuando `true`, los slots face-down se renderizan como botones
   * clickeables. El padre (match-board) lo activa solo en la pila del jugador
   * cuando `state.you.needsPrizeSelection`. Sin esto, el slot es decorativo
   * (un `<div role="listitem">`) y los clicks se ignoran.
   */
  readonly selectable = input<boolean>(false);

  /**
   * #409 — emite el índice **lógico** (0 = primer premio en orden de toma) del
   * slot tapeado por el jugador. El padre lo traduce a un `TakePrizeCommand`.
   * Solo dispara cuando `selectable()` está activo y el slot tapeado está
   * face-down.
   */
  readonly prizeSelected = output<number>();

  /** Slots 0..5 — el template hace `@for` sobre esto. */
  protected readonly slots = Array.from({ length: TOTAL_PRIZES }, (_, i) => i);

  /** Índice del último slot que pasó de face-down a vacío (para animar). */
  private readonly _flippingIndex = signal<number | null>(null);

  protected readonly flippingIndex = this._flippingIndex.asReadonly();

  private lastRemaining: number | null = null;
  private flipTimer: ReturnType<typeof setTimeout> | null = null;

  constructor() {
    effect(() => {
      const current = this.remaining();
      const prev = this.lastRemaining;
      this.lastRemaining = current;

      if (prev === null) return;
      if (current >= prev) return;

      // Se reveló al menos un premio. Animamos el slot recién vacío
      // (índice = current = primer slot vacío después del cambio).
      this.triggerFlip(this.visualIndex(current));
    });
  }

  protected isFaceDown(index: number): boolean {
    return this.visualToLogical(index) < this.remaining();
  }

  protected isTaken(index: number): boolean {
    return this.visualToLogical(index) >= this.remaining();
  }

  protected isFlipping(index: number): boolean {
    return this._flippingIndex() === index;
  }

  /**
   * #409 — el jugador tapeó un slot face-down durante AWAIT_PRIZE_SELECTION.
   * Dispara la animación de flip (mismo `triggerFlip` que usa la baja de
   * contador) y emite el índice **lógico** al padre para el dispatch del
   * `TakePrizeCommand`. Ignora taps en slots ya tomados o cuando el modo
   * `selectable` está apagado.
   */
  protected onPrizeTap(visualIndex: number): void {
    if (!this.selectable()) return;
    if (!this.isFaceDown(visualIndex)) return;
    this.triggerFlip(visualIndex);
    this.prizeSelected.emit(this.visualToLogical(visualIndex));
  }

  /**
   * Convierte un índice "lógico" (0 = primer premio en tomarse) a uno visual
   * (orden en el grid según `mirror`). Sin mirror, lógico === visual.
   */
  private visualIndex(logical: number): number {
    return this.mirror() ? TOTAL_PRIZES - 1 - logical : logical;
  }

  private visualToLogical(visualIndex: number): number {
    return this.mirror() ? TOTAL_PRIZES - 1 - visualIndex : visualIndex;
  }

  private triggerFlip(visualIndex: number): void {
    if (this.flipTimer !== null) clearTimeout(this.flipTimer);
    this._flippingIndex.set(visualIndex);
    this.flipTimer = setTimeout(() => {
      this._flippingIndex.set(null);
      this.flipTimer = null;
    }, FLIP_DURATION_MS);
  }
}
