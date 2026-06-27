import {
  ChangeDetectionStrategy,
  Component,
  DestroyRef,
  inject,
  signal,
} from '@angular/core';

import { GbaCardBack } from '../../../../shared/ui-gba/gba-card-back/gba-card-back';
import type { DrawCue } from './draw-cue';

/**
 * #516 — Capa de animación CSS para el robo de cartas desde el mazo.
 *
 * Render decorativo: para cada cue (`{ side, count }`), genera N cartas
 * temporales con dorso que vuelan desde la zona del mazo correspondiente
 * hacia su destino (mano propia para el jugador local, perfil/contador del
 * rival para el oponente).
 *
 * No tiene estado de juego: el orquestador (MatchBoard) le pasa el cue
 * más los rects DOM ya medidos. La capa solo se ocupa de pintar y limpiar.
 */
interface Flight {
  readonly id: number;
  readonly startX: number;
  readonly startY: number;
  readonly dx: number;
  readonly dy: number;
  readonly width: number;
  readonly height: number;
  readonly delayMs: number;
  readonly durationMs: number;
}

const CARD_DURATION_MS = 320;
const CARD_DELAY_STEP_MS = 100;
const CLEANUP_GRACE_MS = 120;

function prefersReducedMotion(): boolean {
  if (typeof window === 'undefined' || !window.matchMedia) return false;
  return window.matchMedia('(prefers-reduced-motion: reduce)').matches;
}

@Component({
  selector: 'app-draw-card-animation-layer',
  imports: [GbaCardBack],
  templateUrl: './draw-card-animation-layer.html',
  styleUrl: './draw-card-animation-layer.scss',
  changeDetection: ChangeDetectionStrategy.OnPush,
  host: {
    class: 'draw-card-animation-layer',
    'aria-hidden': 'true',
  },
})
export class DrawCardAnimationLayer {
  private readonly destroyRef = inject(DestroyRef);

  protected readonly flights = signal<readonly Flight[]>([]);

  private nextFlightId = 0;
  private readonly pendingTimers = new Set<ReturnType<typeof setTimeout>>();

  constructor() {
    this.destroyRef.onDestroy(() => {
      for (const t of this.pendingTimers) clearTimeout(t);
      this.pendingTimers.clear();
    });
  }

  /**
   * Encola la animación de un cue. Si el usuario tiene
   * `prefers-reduced-motion`, no anima — descarta silenciosamente.
   *
   * `originEl` y `destEl` deben ser elementos del DOM ya montados; la capa
   * mide sus rects vía `getBoundingClientRect()` y posiciona las cartas
   * usando coordenadas viewport-fijas (position: fixed).
   */
  enqueue(cue: DrawCue, originEl: Element, destEl: Element): void {
    if (prefersReducedMotion()) return;
    if (cue.count <= 0) return;

    const origin = originEl.getBoundingClientRect();
    const dest = destEl.getBoundingClientRect();

    const originCenterX = origin.left + origin.width / 2;
    const originCenterY = origin.top + origin.height / 2;
    const destCenterX = dest.left + dest.width / 2;
    const destCenterY = dest.top + dest.height / 2;

    const width = origin.width;
    const height = origin.height;

    for (let i = 0; i < cue.count; i++) {
      const id = ++this.nextFlightId;
      const flight: Flight = {
        id,
        startX: originCenterX - width / 2,
        startY: originCenterY - height / 2,
        dx: destCenterX - originCenterX,
        dy: destCenterY - originCenterY,
        width,
        height,
        delayMs: i * CARD_DELAY_STEP_MS,
        durationMs: CARD_DURATION_MS,
      };
      this.flights.update((arr) => [...arr, flight]);

      // Red de seguridad: si `animationend` no dispara (tab oculto, etc.),
      // el nodo se limpia igual cuando vence delay + duration + gracia.
      const timer = setTimeout(() => {
        this.pendingTimers.delete(timer);
        this.removeFlight(id);
      }, flight.delayMs + flight.durationMs + CLEANUP_GRACE_MS);
      this.pendingTimers.add(timer);
    }
  }

  protected flightStyle(flight: Flight): Record<string, string> {
    return {
      left: `${flight.startX}px`,
      top: `${flight.startY}px`,
      width: `${flight.width}px`,
      height: `${flight.height}px`,
      '--draw-dx': `${flight.dx}px`,
      '--draw-dy': `${flight.dy}px`,
      '--draw-duration': `${flight.durationMs}ms`,
      '--draw-delay': `${flight.delayMs}ms`,
    };
  }

  protected onAnimationEnd(id: number): void {
    this.removeFlight(id);
  }

  protected trackFlight(_index: number, flight: Flight): number {
    return flight.id;
  }

  private removeFlight(id: number): void {
    this.flights.update((arr) => arr.filter((f) => f.id !== id));
  }
}
