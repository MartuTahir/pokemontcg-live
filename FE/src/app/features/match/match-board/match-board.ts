import { ChangeDetectionStrategy, Component, input } from '@angular/core';

import { GbaSlotEmpty } from '../../../shared/ui-gba/gba-slot-empty/gba-slot-empty';
import type { MatchState } from '../domain/match-state';
import { MatchHpBar } from './hp-bar/hp-bar';
import { MatchPlayerProfile } from './player-profile/player-profile';

/**
 * MB-01 — Layout estático del tablero (adelanto Ventana A, mocks).
 *
 * Render visual de un `MatchState` ya filtrado por perspectiva por el
 * `MatchStateService` (#217). Esta pieza no toca WebSocket ni acciones:
 * solo consume el shape y dibuja las zonas de RF-01 siguiendo el
 * north-star de `docs/design-system.md` §Pantalla de combate.
 *
 * Cuando MB-02 enchufe el stream real, el único cambio es el origen del
 * `state` (mock → adapter); el contrato no se mueve.
 */
@Component({
  selector: 'app-match-board',
  imports: [GbaSlotEmpty, MatchHpBar, MatchPlayerProfile],
  templateUrl: './match-board.html',
  styleUrl: './match-board.scss',
  changeDetection: ChangeDetectionStrategy.OnPush,
})
export class MatchBoard {
  // TODO(MB-02): revisar si `MatchState | null` sigue siendo el contrato
  // correcto al enchufar el stream real, o si conviene un discriminated
  // union ({ status: 'loading' | 'ready', state?: MatchState }) para
  // distinguir "esperando primer frame" de "match terminado".
  readonly state = input<MatchState | null>(null);

  /** Índices fijos de la Banca (RF-01: hasta 5 slots por jugador). */
  protected readonly benchSlots = [0, 1, 2, 3, 4] as const;

  // TODO(MB-02): consumir username + prizes desde `state()` cuando el
  // stream esté enchufado. Por ahora los dos perfiles muestran datos
  // demo para que MB-01 pueda validar el layout visualmente.
  protected readonly playerUsername = 'Tú';
  protected readonly opponentUsername = 'Rival';
  protected readonly playerPrizesTaken = 0;
  protected readonly opponentPrizesTaken = 0;

  // TODO(MB-02): leer current/max desde `state.you.active.card.hp` y los
  // damage counters cuando aterricen los datos reales. Por ahora valores
  // demo para validar visualmente la integración de la placa PS.
  protected readonly playerHpCurrent = 70;
  protected readonly playerHpMax = 70;
  protected readonly opponentHpCurrent = 90;
  protected readonly opponentHpMax = 90;
}
