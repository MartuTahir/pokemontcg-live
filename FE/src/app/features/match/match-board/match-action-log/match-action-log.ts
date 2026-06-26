import { AsyncPipe } from '@angular/common';
import {
  ChangeDetectionStrategy,
  Component,
  ElementRef,
  computed,
  effect,
  inject,
  viewChild,
} from '@angular/core';
import { toSignal } from '@angular/core/rxjs-interop';
import { combineLatest, map } from 'rxjs';

import { MatchBoardFacadeService } from '../match-board.facade';
import {
  narrate,
  type NarratedLogEntry,
  type NarratorContext,
} from './log-entry-narrator';

const AUTOSCROLL_THRESHOLD_PX = 32;

/**
 * MB-07, Entregable 3 — Registro de eventos en vivo. Combina `actionLog$` con
 * los usernames y `youSlot` del facade, narra cada evento con
 * {@link LogEntryNarrator} (parsea el `payload` JSON) y muestra la lista
 * scrolleable. Auto-scrollea al último item cuando llega un evento nuevo,
 * salvo que el usuario esté leyendo arriba.
 */
@Component({
  selector: 'app-match-action-log',
  imports: [AsyncPipe],
  templateUrl: './match-action-log.html',
  styleUrl: './match-action-log.scss',
  changeDetection: ChangeDetectionStrategy.OnPush,
})
export class MatchActionLog {
  private readonly facade = inject(MatchBoardFacadeService);
  private readonly container = viewChild<ElementRef<HTMLElement>>('container');
  private readonly listEnd = viewChild<ElementRef<HTMLElement>>('listEnd');

  protected readonly entries$ = combineLatest([
    this.facade.actionLog$,
    this.facade.myUsername$,
    this.facade.opponentUsername$,
    this.facade.youSlot$,
  ]).pipe(
    map(([entries, myUsername, opponentUsername, youSlot]) => {
      const ctx: NarratorContext = { myUsername, opponentUsername, youSlot };
      return entries.map((entry) => narrate(entry, ctx));
    }),
  );

  private readonly entriesSignal = toSignal(this.entries$, {
    initialValue: [] as NarratedLogEntry[],
  });

  private readonly entriesLength = computed(() => this.entriesSignal().length);

  constructor() {
    effect(() => {
      // Se re-ejecuta cuando llega un entry nuevo.
      this.entriesLength();
      queueMicrotask(() => this.maybeScrollToEnd());
    });
  }

  private maybeScrollToEnd(): void {
    const containerEl = this.container()?.nativeElement;
    const endEl = this.listEnd()?.nativeElement;
    if (!containerEl || !endEl) return;

    const distanceFromBottom =
      containerEl.scrollHeight - containerEl.scrollTop - containerEl.clientHeight;
    if (distanceFromBottom > AUTOSCROLL_THRESHOLD_PX) {
      // Usuario está leyendo arriba: no forzamos scroll.
      return;
    }
    endEl.scrollIntoView({ block: 'end', behavior: 'smooth' });
  }
}
