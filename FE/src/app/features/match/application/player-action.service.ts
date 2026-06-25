import { DestroyRef, Injectable, effect, inject, signal } from '@angular/core';
import { takeUntilDestroyed } from '@angular/core/rxjs-interop';

import { MatchStateService } from '../../../core/services/match-state.service';
import { WebSocketService } from '../../../core/services/web-socket.service';
import type { PlayerActionCommand } from './commands/player-action-command';

/** Timeout de seguridad para apagar `pending` si el BE no responde. */
export const PLAYER_ACTION_TIMEOUT_MS = 5000;

/**
 * MB-06 (#315) — GoF Command invoker. Encapsula el envío de
 * `PlayerActionMessage` por el WebSocket y expone `pending` para que el panel
 * de acciones (MB-05, #311) deshabilite botones mientras una acción está en
 * vuelo. NO maneja UI de errores — el toast lo dispara
 * `MatchBoardFacadeService` (#307) escuchando `errors$` aparte.
 *
 * <p>`pending` se apaga con lo primero que llegue de:</p>
 * <ol>
 *   <li>nuevo frame de `MatchState` (la acción avanzó el estado),</li>
 *   <li>`ActionRejected` por `errors$` (la acción fue rechazada),</li>
 *   <li>timeout de seguridad de {@link PLAYER_ACTION_TIMEOUT_MS} ms.</li>
 * </ol>
 *
 * <p>El comando NO conoce el `matchId` — lo lee este service desde
 * `MatchStateService.activeMatchId`, así MB-05 solo construye el command
 * y dispara sin saber de transporte (decisión #5 del plan SDD del #315).</p>
 */
@Injectable({ providedIn: 'root' })
export class PlayerActionService {
  private readonly ws = inject(WebSocketService);
  private readonly matchState = inject(MatchStateService);
  private readonly destroyRef = inject(DestroyRef);

  private readonly _pending = signal(false);
  /** `true` mientras una acción está en vuelo. */
  readonly pending = this._pending.asReadonly();

  private timeoutHandle: ReturnType<typeof setTimeout> | null = null;
  /** Snapshot de `state` al momento del dispatch — para distinguir un frame nuevo del re-emit inicial. */
  private stateAtDispatch: ReturnType<MatchStateService['state']> = null;

  constructor() {
    // (1) Nuevo frame de `MatchState` → si está pendiente y el frame cambió, resolver.
    effect(() => {
      const current = this.matchState.state();
      if (!this._pending()) return;
      if (current !== this.stateAtDispatch) {
        this.resolve();
      }
    });

    // (2) `ActionRejected` → si está pendiente, resolver.
    this.matchState.errors$
      .pipe(takeUntilDestroyed(this.destroyRef))
      .subscribe(() => {
        if (this._pending()) this.resolve();
      });
  }

  /**
   * Despacha un command. No-op si ya hay una acción en vuelo (doble-click
   * guard) o si no hay match activo conectado.
   */
  dispatch(command: PlayerActionCommand): void {
    if (this._pending()) return;

    const matchId = this.matchState.activeMatchId();
    if (matchId === null) return;

    this._pending.set(true);
    this.stateAtDispatch = this.matchState.state();
    this.armTimeout();

    command.execute((action) => this.ws.send(`/app/match/${matchId}/action`, action));
  }

  private resolve(): void {
    this._pending.set(false);
    if (this.timeoutHandle !== null) {
      clearTimeout(this.timeoutHandle);
      this.timeoutHandle = null;
    }
  }

  private armTimeout(): void {
    this.timeoutHandle = setTimeout(() => this.resolve(), PLAYER_ACTION_TIMEOUT_MS);
  }
}
