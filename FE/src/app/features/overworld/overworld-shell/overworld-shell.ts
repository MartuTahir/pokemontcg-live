import { Location } from '@angular/common';
import {
  ChangeDetectionStrategy,
  Component,
  DestroyRef,
  inject,
} from '@angular/core';
import { takeUntilDestroyed } from '@angular/core/rxjs-interop';
import { Router } from '@angular/router';
import { filter } from 'rxjs/operators';

import {
  INPUT_STRATEGY,
  IS_TOUCH_PLATFORM,
} from '../../../core/input/input-strategy.token';
import { GameBridge } from '../../../core/services/game-bridge';
import { DeckBuilderStub } from '../overlay-stubs/deck-builder-stub';
import { MatchmakingStub } from '../overlay-stubs/matchmaking-stub';
import { PokedexStub } from '../overlay-stubs/pokedex-stub';
import { GameHost } from '../game-host/game-host';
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
    TouchControls,
    PokedexStub,
    DeckBuilderStub,
    MatchmakingStub,
  ],
  templateUrl: './overworld-shell.html',
  styleUrl: './overworld-shell.scss',
  changeDetection: ChangeDetectionStrategy.OnPush,
})
export class OverworldShell {
  protected readonly bridge = inject(GameBridge);
  private readonly strategy = inject(INPUT_STRATEGY);
  private readonly router = inject(Router);
  private readonly location = inject(Location);

  /** Lectura del provider — el shell solo decide si renderiza TouchControls. */
  readonly showTouchControls = inject(IS_TOUCH_PLATFORM);

  constructor() {
    this.strategy.presses$
      .pipe(
        filter((action) => action === 'esc'),
        takeUntilDestroyed(inject(DestroyRef)),
      )
      .subscribe(() => this.handleEsc());
  }

  private handleEsc(): void {
    const closed = this.bridge.requestClose();
    // Si veníamos por deep-link (URL distinta a /overworld) y ya no hay overlays
    // abiertos, limpiamos la URL sin pushear historial.
    if (!closed && this.location.path() !== '/overworld') {
      void this.router.navigate(['/overworld'], { replaceUrl: true });
    }
    // (Futuro: cuando no haya nada que cerrar, abrir panel de settings.)
  }
}
