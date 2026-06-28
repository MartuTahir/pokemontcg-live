import { Location } from '@angular/common';
import {
  ChangeDetectionStrategy,
  Component,
  DestroyRef,
  effect,
  inject,
} from '@angular/core';
import { takeUntilDestroyed } from '@angular/core/rxjs-interop';
import { Router } from '@angular/router';

import {
  INPUT_STRATEGY,
  IS_TOUCH_PLATFORM,
} from '../../../core/input/input-strategy.token';
import { GameBridge } from '../../../core/services/game-bridge';
import { SoundService } from '../../../core/services/sound.service';
import { GbaDialog } from '../../../shared/ui-gba/gba-dialog/gba-dialog';
import { MatchmakingOverlay } from '../../matchmaking/matchmaking-overlay/matchmaking-overlay';
import { PokedexOverlay } from '../../pokedex/pokedex-overlay/pokedex-overlay';
import { DeckBuilderOverlay } from '../../decks/deck-builder-overlay/deck-builder-overlay';
import { GameHost } from '../game-host/game-host';
import { OnboardingBanner } from '../onboarding-banner/onboarding-banner';
import { SettingsOverlay } from '../settings-overlay/settings-overlay';
import { TouchControls } from '../touch-controls/touch-controls';

/**
 * Shell del overworld (FD-04, #228).
 *
 * Envuelve al `GameHost` (canvas Phaser) y agrega:
 *  - Render condicional de `<app-touch-controls>` según plataforma.
 *  - Render condicional de overlays via `@if (bridge.X())` — el `GameBridge`
 *    es la fuente de verdad en runtime; la URL solo cambia en deep-link.
 *  - Handler de `esc` que llama `bridge.requestClose()` y limpia la URL si
 *    venimos de un deep-link.
 *
 * Las rutas hijas (`/overworld/pokedex`, `/deck-builder`, `/matchmaking`) viven
 * en `app.routes.ts` con `overlayResolver` que sincroniza el bridge al entrar.
 */
@Component({
  selector: 'app-overworld-shell',
  imports: [
    GameHost,
    OnboardingBanner,
    TouchControls,
    PokedexOverlay,
    DeckBuilderOverlay,
    MatchmakingOverlay,
    SettingsOverlay,
    GbaDialog,
  ],
  templateUrl: './overworld-shell.html',
  styleUrl: './overworld-shell.scss',
  changeDetection: ChangeDetectionStrategy.OnPush,
})
export class OverworldShell {
  protected readonly bridge = inject(GameBridge);
  private readonly strategy = inject(INPUT_STRATEGY);
  // Injected here to force instantiation at overworld load so the audio
  // gesture listeners are registered before the user's first interaction.
  private readonly sound = inject(SoundService);
  private readonly router = inject(Router);
  private readonly location = inject(Location);

  /** Lectura del provider — el shell solo decide si renderiza TouchControls. */
  readonly showTouchControls = inject(IS_TOUCH_PLATFORM);

  /**
   * Tracker del último valor de `inputEnabled` para detectar la transición
   * "alguna overlay abierta → ninguna" desde el effect, sin caer en bucle.
   */
  private wasInputEnabled = this.bridge.inputEnabled();

  constructor() {
    const destroyRef = inject(DestroyRef);
    this.strategy.presses$
      .pipe(takeUntilDestroyed(destroyRef))
      .subscribe((action) => this.handleAction(action));

    // Cuando el último overlay se cierra (por ×, ATRÁS, click en backdrop,
    // o cualquier otro flujo distinto de ESC), si veníamos por deep-link
    // volvemos a /overworld para no dejar la URL desincronizada del bridge.
    //
    // Importante: solo limpiamos paths que cuelgan de /overworld/X. Si el
    // handoff de FD-21 nos llevó a /match/{id}, no debemos competir con
    // esa navegación (la URL ya no es deep-link de overlay).
    effect(() => {
      const enabled = this.bridge.inputEnabled();
      if (
        enabled
        && !this.wasInputEnabled
        && this.location.path().startsWith('/overworld/')
      ) {
        void this.router.navigate(['/overworld'], { replaceUrl: true });
      }
      this.wasInputEnabled = enabled;
    });
  }

  private handleAction(action: string): void {
    switch (action) {
      case 'esc':
        this.handleEsc();
        return;
      case 'pokedex':
        this.handlePokedex();
        return;
      default:
        // Movimiento (WASD) e interact los consume el Player (FD-12).
        return;
    }
  }

  private handleEsc(): void {
    // 1) Si hay un overlay abierto, ESC lo cierra (prioridad en requestClose).
    if (this.bridge.requestClose()) {
      return;
    }
    // 2) Sin overlays pero veníamos por deep-link: limpiamos la URL y listo.
    if (this.location.path() !== '/overworld') {
      void this.router.navigate(['/overworld'], { replaceUrl: true });
      return;
    }
    // 3) Pantalla limpia: ESC abre el menú de ajustes (la ruedita).
    this.bridge.openSettings();
  }

  private handlePokedex(): void {
    // Toggle: si ya está abierta, otra pulsación de P la cierra.
    if (this.bridge.pokedexOpen()) {
      this.bridge.closePokedex();
    } else {
      this.bridge.openPokedex();
    }
  }
}
