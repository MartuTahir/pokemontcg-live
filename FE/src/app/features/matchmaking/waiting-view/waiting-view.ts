import {
  ChangeDetectionStrategy,
  Component,
  DestroyRef,
  effect,
  inject,
  input,
  output,
  signal,
} from '@angular/core';
import { takeUntilDestroyed } from '@angular/core/rxjs-interop';
import { switchMap, takeWhile, timer } from 'rxjs';

import { MatchService } from '../../../core/services/match.service';
import {
  MatchNotFoundError,
  type OpenMatch,
} from '../../../shared/models/match.model';
import { GbaAvatar } from '../../../shared/ui-gba/gba-avatar/gba-avatar';
import { GbaButton } from '../../../shared/ui-gba/gba-button/gba-button';

/** Cada cuánto chequeamos si el rival se sumó (en ms). */
const POLL_INTERVAL_MS = 2000;

/**
 * Sala de espera del overlay de matchmaking (FD-21, #229).
 *
 * Aparece cuando el jugador acaba de crear una mesa. Pollea
 * `GET /matches/{id}` hasta que el state deje de ser WAITING y, en cuanto eso
 * pasa, emite `setupReady(matchId)` para que el padre encadene la navegación
 * al tablero. El setup de #319 se auto-ejecuta en el join, así que el match
 * puede saltar de WAITING directo a ACTIVE sin un SETUP observable. El botón
 * CANCELAR llama `surrender(id)` y emite `cancelled()` para volver al BROWSE.
 *
 * Lee creator+deck desde `listOpen()` al montar — mientras estemos en
 * WAITING nuestra mesa todavía aparece en el listado, así no necesitamos
 * un endpoint nuevo solo para el avatar.
 */
@Component({
  selector: 'app-matchmaking-waiting-view',
  imports: [GbaAvatar, GbaButton],
  templateUrl: './waiting-view.html',
  styleUrl: './waiting-view.scss',
  changeDetection: ChangeDetectionStrategy.OnPush,
})
export class WaitingView {
  private readonly matches = inject(MatchService);
  private readonly destroyRef = inject(DestroyRef);

  readonly matchId = input.required<number>();
  readonly setupReady = output<number>();
  readonly cancelled = output<void>();

  protected readonly myUsername = signal<string>('Vos');
  protected readonly deckName = signal<string>('');
  protected readonly cancelling = signal(false);
  protected readonly notFound = signal(false);

  /** Flag para evitar disparar las subscripciones más de una vez. */
  private bootstrapped = false;

  constructor() {
    // El effect espera a que el input matchId esté disponible (los
    // required inputs no son leíbles desde el constructor).
    effect(() => {
      const id = this.matchId();
      if (this.bootstrapped) return;
      this.bootstrapped = true;
      this.loadOwnMatchInfo(id);
      this.startPolling(id);
    });
  }

  /**
   * Carga creator+mazo desde la lista de mesas abiertas. Mientras estemos
   * en WAITING nuestra propia mesa todavía aparece ahí.
   */
  private loadOwnMatchInfo(matchId: number): void {
    this.matches
      .listOpen()
      .pipe(takeUntilDestroyed(this.destroyRef))
      .subscribe((opens: OpenMatch[]) => {
        const mine = opens.find((m) => m.id === matchId);
        if (mine) {
          this.myUsername.set(mine.creatorUsername);
          this.deckName.set(mine.deckName);
        }
      });
  }

  private startPolling(matchId: number): void {
    timer(0, POLL_INTERVAL_MS)
      .pipe(
        switchMap(() => this.matches.getState(matchId)),
        takeWhile((state) => state.status === 'WAITING', true),
        takeUntilDestroyed(this.destroyRef),
      )
      .subscribe({
        next: (state) => {
          // #319: el setup se auto-ejecuta en el join, así que el match puede
          // saltar de WAITING directo a ACTIVE sin un SETUP observable.
          // Navegamos en cuanto deja de estar WAITING (SETUP o ACTIVE).
          if (state.status !== 'WAITING') {
            this.setupReady.emit(matchId);
          }
        },
        error: (err: unknown) => {
          if (err instanceof MatchNotFoundError) {
            this.notFound.set(true);
            this.cancelled.emit();
          }
        },
      });
  }

  protected onCancel(): void {
    if (this.cancelling()) return;
    this.cancelling.set(true);
    this.matches
      .surrender(this.matchId())
      .pipe(takeUntilDestroyed(this.destroyRef))
      .subscribe({
        next: () => this.cancelled.emit(),
        error: () => this.cancelled.emit(),
      });
  }
}
