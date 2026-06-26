import {
  ChangeDetectionStrategy,
  Component,
  DestroyRef,
  inject,
} from '@angular/core';
import { takeUntilDestroyed } from '@angular/core/rxjs-interop';
import { ActivatedRoute } from '@angular/router';

import { MatchStateService } from '../../../core/services/match-state.service';
import { MatchBoard } from '../match-board/match-board';
import { MatchReconnectionBanner } from '../match-reconnection-banner/match-reconnection-banner';

/**
 * MB-12 — MatchPage shell.
 *
 * Mounts the reconnection banner and the board as siblings, and abre la
 * conexión WebSocket apenas la ruta resuelve un `:id` válido. Sin este abrir,
 * `WebSocketService.status` se queda en `DISCONNECTED` desde el arranque y el
 * banner aparece ni bien se entra a `match/:id` (root cause del bug observado
 * tras MB-12 #317 y MB-02 #329).
 *
 * La desconexión la dispara el `DestroyRef` para que abandonar la ruta
 * (volver al overworld, navegar a otra pantalla) cierre las suscripciones del
 * WS sin esperar que algún hijo lo haga. `MatchStateService.connect()` es
 * idempotente contra el mismo id, así que un refresh de paramMap con el mismo
 * número no genera reconexión innecesaria.
 */
@Component({
  selector: 'app-match-page',
  standalone: true,
  imports: [MatchReconnectionBanner, MatchBoard],
  templateUrl: './match-page.html',
  styleUrl: './match-page.scss',
  changeDetection: ChangeDetectionStrategy.OnPush,
})
export class MatchPage {
  private readonly route = inject(ActivatedRoute);
  private readonly matchState = inject(MatchStateService);

  constructor() {
    this.route.paramMap.pipe(takeUntilDestroyed()).subscribe((params) => {
      const matchId = Number(params.get('id'));
      if (Number.isFinite(matchId) && matchId > 0) {
        this.matchState.connect(matchId);
      }
    });

    inject(DestroyRef).onDestroy(() => this.matchState.disconnect());
  }
}
