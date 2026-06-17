import { ChangeDetectionStrategy, Component, Input } from '@angular/core';

import type { MatchState } from '../domain/match-state';

/**
 * MB-01 — Layout estático del tablero (adelanto Ventana A, mocks).
 *
 * Render visual de un `MatchState` ya filtrado por perspectiva por el
 * `MatchStateService` (#217). Esta pieza no toca WebSocket ni acciones:
 * solo consume el shape y dibuja las zonas de RF-01.
 *
 * Cuando MB-02 enchufe el stream real, el único cambio es el origen del
 * `state` (mock → adapter); el contrato no se mueve.
 */
@Component({
  selector: 'app-match-board',
  imports: [],
  templateUrl: './match-board.html',
  styleUrl: './match-board.scss',
  changeDetection: ChangeDetectionStrategy.OnPush,
})
export class MatchBoard {
  // TODO(MB-02): revisar si `MatchState | null` sigue siendo el contrato
  // correcto al enchufar el stream real, o si conviene un discriminated
  // union ({ status: 'loading' | 'ready', state?: MatchState }) para
  // distinguir "esperando primer frame" de "match terminado".
  @Input() state: MatchState | null = null;
}
