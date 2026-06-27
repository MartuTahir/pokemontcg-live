import {
  ChangeDetectionStrategy,
  Component,
  DestroyRef,
  computed,
  inject,
  signal,
} from '@angular/core';
import { takeUntilDestroyed } from '@angular/core/rxjs-interop';

import type { MulliganDeclaredEvent } from '../../domain/match-event';
import { GbaBox } from '../../../../shared/ui-gba/gba-box/gba-box';
import { GbaButton } from '../../../../shared/ui-gba/gba-button/gba-button';
import { GbaModal } from '../../../../shared/ui-gba/gba-modal/gba-modal';
import { MatchBoardFacadeService, cardImageUrl } from '../match-board.facade';

/**
 * Overlay del jugador que sufrió un mulligan (RF-01a, #395).
 *
 * Consume `myMulligansDeclared$` del facade y muestra UN mulligan por vez
 * (cola): la mano revelada que volvió al mazo + el aviso de redibujo. "Aceptar"
 * descarta el actual y avanza al siguiente; no despacha nada al backend.
 *
 * <p>Para no re-encolar mulligans ya vistos cuando el stream re-emite el log
 * completo, se trackea cuántos eventos propios ya se procesaron (`seen`) y solo
 * se encolan los nuevos.</p>
 */
@Component({
  selector: 'app-mulligan-overlay',
  imports: [GbaModal, GbaBox, GbaButton],
  templateUrl: './mulligan-overlay.html',
  styleUrl: './mulligan-overlay.scss',
  changeDetection: ChangeDetectionStrategy.OnPush,
})
export class MulliganOverlay {
  private readonly facade = inject(MatchBoardFacadeService);
  private readonly destroyRef = inject(DestroyRef);

  /** Mulligans propios pendientes de mostrar (FIFO). */
  protected readonly queue = signal<MulliganDeclaredEvent[]>([]);

  /** Mulligan actualmente en pantalla, o `null` si la cola está vacía. */
  protected readonly current = computed<MulliganDeclaredEvent | null>(
    () => this.queue()[0] ?? null,
  );

  protected readonly open = computed<boolean>(() => this.current() !== null);

  /** Función pura reusada del facade: id de carta → URL del arte XY1. */
  protected readonly cardImageUrl = cardImageUrl;

  /** Cuántos eventos propios ya se incorporaron a la cola (índice del stream). */
  private seen = 0;

  constructor() {
    this.facade.myMulligansDeclared$
      .pipe(takeUntilDestroyed(this.destroyRef))
      .subscribe((events) => this.enqueueNew(events));
  }

  protected onAccept(): void {
    this.queue.update((q) => q.slice(1));
  }

  /** Encola solo los mulligans que aún no se vieron (el stream trae el log entero). */
  private enqueueNew(events: MulliganDeclaredEvent[]): void {
    if (events.length <= this.seen) {
      return;
    }
    const fresh = events.slice(this.seen);
    this.seen = events.length;
    this.queue.update((q) => [...q, ...fresh]);
  }
}
