import { Injectable, signal } from '@angular/core';

/** Severidad de la notificación (define color + ícono + politeness ARIA). */
export type GbaToastType = 'info' | 'warning' | 'error';

/** Toast encolado y visible en el stack. */
export interface GbaToastItem {
  readonly id: number;
  readonly message: string;
  readonly type: GbaToastType;
}

/**
 * Cola de notificaciones in-game del Design System (MB-07, Entregable 2).
 * Estado expuesto como signal de solo lectura para que `<gba-toast>` lo
 * renderice con `OnPush`. Mantiene a lo sumo {@link MAX_VISIBLE} toasts
 * (descarta el más viejo) y auto-descarta cada uno tras `durationMs`.
 */
@Injectable({ providedIn: 'root' })
export class GbaToastService {
  /** Stack máximo simultáneo (Entregable 2: hasta 3 toasts). */
  static readonly MAX_VISIBLE = 3;
  /** Auto-dismiss por defecto (ms). `0` o negativo ⇒ no se auto-descarta. */
  static readonly DEFAULT_DURATION_MS = 3000;

  private readonly _toasts = signal<readonly GbaToastItem[]>([]);
  /** Toasts visibles, del más viejo al más nuevo. */
  readonly toasts = this._toasts.asReadonly();

  private nextId = 0;
  private readonly timers = new Map<number, ReturnType<typeof setTimeout>>();

  /**
   * Encola un toast y devuelve su id. Si el stack supera {@link MAX_VISIBLE},
   * descarta el más viejo (y limpia su timer).
   */
  show(
    message: string,
    type: GbaToastType = 'info',
    durationMs: number = GbaToastService.DEFAULT_DURATION_MS,
  ): number {
    const id = this.nextId++;
    this._toasts.update((list) => {
      const next = [...list, { id, message, type }];
      const overflow = next.length - GbaToastService.MAX_VISIBLE;
      if (overflow > 0) {
        next.splice(0, overflow).forEach((dropped) => this.clearTimer(dropped.id));
      }
      return next;
    });

    if (durationMs > 0) {
      this.timers.set(
        id,
        setTimeout(() => this.dismiss(id), durationMs),
      );
    }
    return id;
  }

  /** Descarta un toast por id (no-op si ya no está). */
  dismiss(id: number): void {
    this.clearTimer(id);
    this._toasts.update((list) => list.filter((toast) => toast.id !== id));
  }

  /** Limpia todos los toasts y sus timers (p. ej. al salir de la partida). */
  clear(): void {
    this.timers.forEach((timer) => clearTimeout(timer));
    this.timers.clear();
    this._toasts.set([]);
  }

  private clearTimer(id: number): void {
    const timer = this.timers.get(id);
    if (timer !== undefined) {
      clearTimeout(timer);
      this.timers.delete(id);
    }
  }
}
