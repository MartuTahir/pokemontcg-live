import { Provider } from '@angular/core';

import { InputStrategy } from './input-strategy';
import { INPUT_STRATEGY, IS_TOUCH_PLATFORM } from './input-strategy.token';
import { KeyboardInputStrategy } from './keyboard-input.strategy';
import { TouchInputStrategy } from './touch-input.strategy';

/** Llave de localStorage para forzar el modo de input (futuro: settings UI). */
const OVERRIDE_KEY = 'pkm_input_mode';

/**
 * Detecta si la plataforma activa es primariamente táctil.
 *
 * Usamos media queries del Pointer Events spec (no `'ontouchstart'` ni
 * `navigator.maxTouchPoints`) para distinguir *modo de interacción primario*
 * — los laptops touch usados con mouse caen en `(hover: hover)` y por lo tanto
 * en teclado, que es lo que queremos.
 */
export function detectTouchPlatform(): boolean {
  // Window puede no existir en SSR — devolvemos false como fallback seguro.
  if (typeof window === 'undefined' || typeof window.matchMedia !== 'function') {
    return false;
  }
  return window.matchMedia('(hover: none) and (pointer: coarse)').matches;
}

/**
 * Lee el override manual del usuario (futuro: panel de settings).
 * Devuelve `null` si no hay override seteado o si localStorage falla.
 */
function readOverride(): 'keyboard' | 'touch' | null {
  try {
    const value = localStorage.getItem(OVERRIDE_KEY);
    if (value === 'keyboard' || value === 'touch') return value;
  } catch {
    // localStorage puede tirar en modo privado de algunos browsers.
  }
  return null;
}

/**
 * Providers de la abstracción de input (FD-04, #228).
 *
 * Se registran en `app.config.ts` (scope global). Una sola instancia del
 * strategy durante toda la vida de la app — el `Player`, el shell y el tablero
 * (Ventana B) la comparten.
 */
export function provideInputStrategy(): Provider[] {
  return [
    {
      provide: IS_TOUCH_PLATFORM,
      useFactory: (): boolean => {
        const override = readOverride();
        if (override) return override === 'touch';
        return detectTouchPlatform();
      },
    },
    {
      provide: INPUT_STRATEGY,
      useFactory: (isTouch: boolean): InputStrategy =>
        isTouch ? new TouchInputStrategy() : new KeyboardInputStrategy(),
      deps: [IS_TOUCH_PLATFORM],
    },
  ];
}
