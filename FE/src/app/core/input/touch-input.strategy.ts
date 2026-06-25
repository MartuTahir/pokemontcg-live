import { Observable, Subject } from 'rxjs';

import { InputAction } from './input-action';
import { InputStrategy } from './input-strategy';

/**
 * Strategy de input táctil (FD-04, #228).
 *
 * No escucha DOM directamente: el `TouchControlsComponent` (D-pad + botones A/P/ESC)
 * lo alimenta llamando `press(action)` en `pointerdown` y `release(action)` en
 * `pointerup`/`pointercancel`/`pointerleave`. Esa separación deja a este Strategy
 * como pura máquina de estado, testeable sin DOM.
 *
 * Mismo contrato `InputStrategy` que el teclado → los consumers (player, shell)
 * no distinguen plataforma.
 */
export class TouchInputStrategy implements InputStrategy {
  private readonly pressed = new Set<InputAction>();
  private readonly pressedThisFrame = new Set<InputAction>();
  private readonly pressesSubject = new Subject<InputAction>();

  readonly presses$: Observable<InputAction> = this.pressesSubject.asObservable();

  /** Llamado por el componente táctil en `pointerdown`. */
  press(action: InputAction): void {
    if (!this.pressed.has(action)) {
      // Flanco no-presionado → presionado: alimenta justPressed y presses$.
      this.pressedThisFrame.add(action);
      this.pressesSubject.next(action);
    }
    this.pressed.add(action);
  }

  /** Llamado por el componente táctil en `pointerup`/`pointercancel`/`pointerleave`. */
  release(action: InputAction): void {
    this.pressed.delete(action);
  }

  isDown(action: InputAction): boolean {
    return this.pressed.has(action);
  }

  justPressed(action: InputAction): boolean {
    return this.pressedThisFrame.has(action);
  }

  update(): void {
    this.pressedThisFrame.clear();
  }

  destroy(): void {
    this.pressed.clear();
    this.pressedThisFrame.clear();
    this.pressesSubject.complete();
  }
}
