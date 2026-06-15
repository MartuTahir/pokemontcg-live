import { inject } from '@angular/core';
import { CanActivateFn } from '@angular/router';

import { GameBridge } from '../../../core/services/game-bridge';

export type OverlayName = 'pokedex' | 'deck-builder' | 'matchmaking';

/**
 * `CanActivateFn` que sincroniza el `GameBridge` al entrar por deep-link
 * (FD-04, #228).
 *
 * Las rutas hijas del overworld existen para deep-link entrante. En uso normal
 * (apertura desde la escena o teclas) el bridge es la fuente de verdad y la URL
 * NO cambia. Cuando un usuario llega directo a `/overworld/pokedex` (refresh,
 * share, bookmark), este resolver dispara la apertura del overlay y devuelve
 * `true` para que la navegación continúe.
 *
 * One-shot: no observa cambios posteriores del bridge ni cierra al salir.
 */
export function overlayResolver(name: OverlayName): CanActivateFn {
  return () => {
    const bridge = inject(GameBridge);
    switch (name) {
      case 'pokedex':
        bridge.openPokedex();
        break;
      case 'deck-builder':
        bridge.openDeckBuilder();
        break;
      case 'matchmaking':
        bridge.openMatchmaking('browse');
        break;
    }
    return true;
  };
}
