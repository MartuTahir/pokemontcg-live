import {
  ChangeDetectionStrategy,
  Component,
  DestroyRef,
  inject,
  output,
  signal,
} from '@angular/core';
import { takeUntilDestroyed } from '@angular/core/rxjs-interop';
import { switchMap, timer } from 'rxjs';

import { MatchService } from '../../../core/services/match.service';
import type { OpenMatch } from '../../../shared/models/match.model';
import { GbaAvatar } from '../../../shared/ui-gba/gba-avatar/gba-avatar';
import { GbaButton } from '../../../shared/ui-gba/gba-button/gba-button';

/** Cada cuánto re-pedimos la lista de mesas abiertas (en ms). */
const POLL_INTERVAL_MS = 3000;

/**
 * Sub-vista BROWSE del overlay de matchmaking (FD-21, #229).
 *
 * Lista compacta de mesas esperando rival (`GET /matches/open`), polleada
 * cada {@link POLL_INTERVAL_MS}. Cada fila muestra el username del creador
 * + botón UNIRSE. Estado vacío con CTA hacia CREATE.
 *
 * Smart container: maneja su propio polling y errores. El padre reacciona a
 * los outputs (`requestJoin` para abrir el picker de mazo, `requestCreate`
 * para saltar a la tab CREATE, `back` para cerrar el overlay).
 */
@Component({
  selector: 'app-matchmaking-browse-view',
  imports: [GbaAvatar, GbaButton],
  templateUrl: './browse-view.html',
  styleUrl: './browse-view.scss',
  changeDetection: ChangeDetectionStrategy.OnPush,
})
export class BrowseView {
  private readonly matches = inject(MatchService);
  private readonly destroyRef = inject(DestroyRef);

  protected readonly openMatches = signal<OpenMatch[]>([]);
  protected readonly loading = signal(true);
  protected readonly error = signal(false);

  readonly requestJoin = output<number>();
  readonly requestCreate = output<void>();
  readonly back = output<void>();

  constructor() {
    timer(0, POLL_INTERVAL_MS)
      .pipe(
        switchMap(() => this.matches.listOpen()),
        takeUntilDestroyed(this.destroyRef),
      )
      .subscribe({
        next: (matches) => {
          this.openMatches.set(matches);
          this.loading.set(false);
          this.error.set(false);
        },
        error: () => {
          this.error.set(true);
          this.loading.set(false);
        },
      });
  }

  protected onJoin(matchId: number): void {
    this.requestJoin.emit(matchId);
  }

  protected onCreate(): void {
    this.requestCreate.emit();
  }

  protected onBack(): void {
    this.back.emit();
  }
}
