import { InjectionToken } from '@angular/core';

import { InputStrategy } from './input-strategy';

/**
 * DI token de la `InputStrategy` activa (FD-04, #228).
 *
 * El provider (`input-strategy.provider.ts`) elige la implementación según
 * plataforma. Los consumers (player, shell, NPCs) inyectan este token —
 * nunca a `KeyboardInputStrategy` o `TouchInputStrategy` directos.
 */
export const INPUT_STRATEGY = new InjectionToken<InputStrategy>('InputStrategy');

/**
 * DI token booleano que indica si la plataforma activa es táctil (FD-04, #228).
 *
 * El `OverworldShell` lo lee para decidir si renderiza `<app-touch-controls>`.
 * Compartido para mantener una sola fuente de verdad de la detección.
 */
export const IS_TOUCH_PLATFORM = new InjectionToken<boolean>('IsTouchPlatform');
