import { ChangeDetectionStrategy, Component, OnDestroy, OnInit, inject } from '@angular/core';
import { ActivatedRoute } from '@angular/router';

import { MatchStateService } from '../../../core/services/match-state.service';
import { MatchBoard } from '../match-board/match-board';
import { MatchReconnectionBanner } from '../match-reconnection-banner/match-reconnection-banner';

/**
 * MB-12 — MatchPage shell (#317).
 *
 * Composition shell que lee el `matchId` de la ruta, conecta el WebSocket via
 * `MatchStateService` y desmonta la conexión al salir. El banner y el tablero
 * son hijos presentacionales sin lógica de transporte.
 */
@Component({
  selector: 'app-match-page',
  standalone: true,
  imports: [MatchReconnectionBanner, MatchBoard],
  templateUrl: './match-page.html',
  styleUrl: './match-page.scss',
  changeDetection: ChangeDetectionStrategy.OnPush,
})
export class MatchPage implements OnInit, OnDestroy {
  private readonly route = inject(ActivatedRoute);
  private readonly matchState = inject(MatchStateService);

  ngOnInit(): void {
    const id = Number(this.route.snapshot.paramMap.get('id'));
    if (id) {
      this.matchState.connect(id);
    }
  }

  ngOnDestroy(): void {
    this.matchState.disconnect();
  }
}
