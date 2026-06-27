import { Injectable, signal } from '@angular/core';

/**
 * Detector reactivo del tipo de puntero del dispositivo (`coarse` para touch,
 * `fine` para mouse). Aislado en su propio service para poder reemplazarlo en
 * tests sin pisar `window.matchMedia` global. Lo consume `PlayerHand` para
 * decidir entre drag&drop (desktop) y tap-to-select (móvil).
 */
@Injectable({ providedIn: 'root' })
export class PointerCoarseDetector {
  private readonly coarse = signal<boolean>(this.detectInitial());

  readonly isCoarse = this.coarse.asReadonly();

  private detectInitial(): boolean {
    if (typeof window === 'undefined' || typeof window.matchMedia !== 'function') {
      return false;
    }
    const mql = window.matchMedia('(pointer: coarse)');
    mql.addEventListener?.('change', (ev) => this.coarse.set(ev.matches));
    return mql.matches;
  }
}
