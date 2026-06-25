import { Observable, Subject } from 'rxjs';

import { InputAction } from './input-action';
import { InputStrategy } from './input-strategy';

/**
 * Mapeo Tecla → Acción del overworld (FD-04, #228).
 *
 * WASD + E + P + ESC. Razón ergonómica: la mano izquierda queda en WASD/E
 * mientras la derecha sostiene el mouse para el tablero TCG de Ventana B.
 * Las teclas no listadas se ignoran (no rompen, no emiten).
 */
const KEY_MAP: Readonly<Record<string, InputAction>> = Object.freeze({
  KeyW: 'up',
  KeyS: 'down',
  KeyA: 'left',
  KeyD: 'right',
  KeyE: 'interact',
  KeyP: 'pokedex',
  Escape: 'esc',
});

/** Códigos para los que llamamos preventDefault (suprimen bindings nativos del browser). */
const PREVENT_DEFAULT_ON: ReadonlySet<string> = new Set(['KeyP', 'Escape']);

/**
 * Strategy de input para teclado (FD-04, #228).
 *
 * Escucha `keydown` / `keyup` en `window` con un filtro que ignora eventos
 * cuyo target sea editable (`<input>`, `<textarea>`, `contenteditable`), para
 * que el jugador pueda escribir en overlays sin disparar acciones del juego.
 *
 * Mantiene tres vistas del mismo input:
 *  - `pressed` (set) → polling sostenido (`isDown`).
 *  - `pressedThisFrame` (set) → polling edge (`justPressed`), reseteado por `update()`.
 *  - `presses$` (subject) → push event-driven para consumers DOM (shell).
 */
export class KeyboardInputStrategy implements InputStrategy {
  private readonly pressed = new Set<InputAction>();
  private readonly pressedThisFrame = new Set<InputAction>();
  private readonly pressesSubject = new Subject<InputAction>();

  readonly presses$: Observable<InputAction> = this.pressesSubject.asObservable();

  constructor() {
    window.addEventListener('keydown', this.onKeyDown);
    window.addEventListener('keyup', this.onKeyUp);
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
    window.removeEventListener('keydown', this.onKeyDown);
    window.removeEventListener('keyup', this.onKeyUp);
    this.pressed.clear();
    this.pressedThisFrame.clear();
    this.pressesSubject.complete();
  }

  // Arrow properties para que add/removeEventListener compartan la misma
  // referencia — mismo patrón que GameHost.onResize (FD-01).

  private readonly onKeyDown = (e: KeyboardEvent): void => {
    if (this.isEditableTarget(e.target)) return;

    const action = KEY_MAP[e.code];
    if (!action) return;

    if (PREVENT_DEFAULT_ON.has(e.code)) e.preventDefault();

    if (!this.pressed.has(action)) {
      // Flanco no-presionado → presionado: alimenta justPressed y presses$.
      this.pressedThisFrame.add(action);
      this.pressesSubject.next(action);
    }
    this.pressed.add(action);
  };

  private readonly onKeyUp = (e: KeyboardEvent): void => {
    // Nota: keyup NO filtra target editable — si el jugador apretó la tecla
    // con foco en el canvas y la suelta sobre un <input>, igual limpiamos.
    // Sin esto, la tecla queda "pegada" y el player camina solo.
    const action = KEY_MAP[e.code];
    if (action) this.pressed.delete(action);
  };

  private isEditableTarget(target: EventTarget | null): boolean {
    if (!(target instanceof HTMLElement)) return false;
    const tag = target.tagName;
    return tag === 'INPUT' || tag === 'TEXTAREA' || target.isContentEditable;
  }
}
