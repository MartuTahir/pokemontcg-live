import { ChangeDetectionStrategy, Component, inject } from '@angular/core';
import { ActivatedRoute, Router } from '@angular/router';

/**
 * Stub temporal del tablero (FD-21 → MB-*).
 *
 * El handoff de FD-21 navega a `/match/{id}` cuando el rival se suma y la
 * partida pasa a SETUP. La pantalla real (MB-01 "Layout estático del
 * tablero") todavía no fue implementada — esta vista cumple solo con
 * tener una ruta válida para que el handoff no caiga en el catch-all y
 * el jugador vea un mensaje en tono de voz mientras la Ventana B llega.
 *
 * TODO(MB-01): reemplazar este stub por el tablero real cuando MB-01 entregue.
 */
@Component({
  selector: 'app-match-board-stub',
  imports: [],
  templateUrl: './match-board-stub.html',
  styleUrl: './match-board-stub.scss',
  changeDetection: ChangeDetectionStrategy.OnPush,
})
export class MatchBoardStub {
  private readonly route = inject(ActivatedRoute);
  private readonly router = inject(Router);

  protected readonly matchId = this.route.snapshot.paramMap.get('id') ?? '?';

  protected back(): void {
    void this.router.navigate(['/overworld']);
  }
}
