import { AsyncPipe } from '@angular/common';
import { ChangeDetectionStrategy, Component, inject } from '@angular/core';
import { toSignal } from '@angular/core/rxjs-interop';
import { Router } from '@angular/router';

import { GbaBox } from '../../../../shared/ui-gba/gba-box/gba-box';
import { GbaButton } from '../../../../shared/ui-gba/gba-button/gba-button';
import { GbaModal } from '../../../../shared/ui-gba/gba-modal/gba-modal';
import type { MatchEndReason } from '../../domain/match-state';
import type { MatchOutcome } from '../board.models';
import { MatchBoardFacadeService } from '../match-board.facade';

/**
 * Copy de la razón de fin, redactado desde la perspectiva del jugador
 * (ganó / perdió / empató). Sigue docs/design-system.md §Tono de voz: frases
 * naturales, sin emojis y sin mayúsculas sostenidas.
 */
const REASON_COPY: Record<Exclude<MatchEndReason, null>, Record<MatchOutcome, string>> = {
  PRIZES: {
    WIN: 'Tomaste tu último premio.',
    LOSE: 'Tu rival tomó su último premio.',
    TIE: 'Ambos agotaron sus premios a la vez.',
  },
  KNOCKOUT: {
    WIN: 'Tu rival se quedó sin Pokémon en juego.',
    LOSE: 'Te quedaste sin Pokémon en juego.',
    TIE: 'Ninguno tenía Pokémon para continuar.',
  },
  DECK_OUT: {
    WIN: 'Tu rival no pudo robar: se quedó sin mazo.',
    LOSE: 'No pudiste robar: te quedaste sin mazo.',
    TIE: 'Ambos se quedaron sin cartas para robar.',
  },
  SURRENDER: {
    WIN: 'Tu rival se rindió.',
    LOSE: 'Te rendiste.',
    TIE: 'La partida se cerró por abandono.',
  },
  SUDDEN_DEATH: {
    WIN: 'Ganaste la ronda de muerte súbita.',
    LOSE: 'Perdiste la ronda de muerte súbita.',
    TIE: 'La muerte súbita terminó en empate.',
  },
};

const TITLE: Record<MatchOutcome, string> = {
  WIN: '¡Ganaste!',
  LOSE: 'Perdiste',
  TIE: 'Empate',
};

/**
 * MB-11 — Pantalla de fin de partida (#308).
 *
 * Overlay que se auto-activa cuando el facade reporta `FINISHED` y narra el
 * resultado desde la perspectiva del jugador autenticado: ganó / perdió /
 * empató + la razón (premios, KO, deck-out, rendición). El único camino de
 * salida es "Volver al overworld", que corta el WebSocket (vía el facade) y
 * navega reemplazando el historial para no volver a una partida muerta.
 *
 * Presentacional respecto del estado: todo viene del `MatchBoardFacadeService`,
 * no toca `MatchState` ni el WebSocket directamente. Reusa `gba-modal`,
 * `gba-box` y `gba-button` del design system; cero color literal (FD-02).
 */
@Component({
  selector: 'app-match-end-overlay',
  imports: [AsyncPipe, GbaModal, GbaBox, GbaButton],
  templateUrl: './match-end-overlay.html',
  styleUrl: './match-end-overlay.scss',
  changeDetection: ChangeDetectionStrategy.OnPush,
})
export class MatchEndOverlay {
  private readonly facade = inject(MatchBoardFacadeService);
  private readonly router = inject(Router);

  /** Gatea la visibilidad: el overlay se abre al detectar `FINISHED`. */
  protected readonly finished$ = this.facade.isMatchFinished$;
  /** Resultado desde la perspectiva del jugador (`WIN` / `LOSE` / `TIE`). */
  protected readonly outcome$ = this.facade.matchOutcome$;
  /** Razón de cierre, para narrar cómo terminó. */
  protected readonly reason$ = this.facade.matchEndReason$;
  // Username real del jugador, resuelto por el BE desde el roster (#328/#364).
  // Antes leíamos `auth.username()`, pero el JWT firma `sub` con el user ID, no
  // con el username — así que el subtítulo mostraba el ID en vez del nombre.
  private readonly username = toSignal(this.facade.myUsername$, { initialValue: '' });

  /** Título corto del resultado. */
  protected title(outcome: MatchOutcome): string {
    return TITLE[outcome];
  }

  /** Subtítulo con el nombre del jugador cuando ya llegó el primer frame WS. */
  protected subtitle(outcome: MatchOutcome): string {
    const name = this.username();
    const subtitles: Record<MatchOutcome, string> = {
      WIN: name ? `¡Buen combate, ${name}!` : '¡Buen combate!',
      LOSE: name ? `La próxima es tuya, ${name}.` : 'La próxima es tuya.',
      TIE: 'Un empate peleado. Buen combate.',
    };
    return subtitles[outcome];
  }

  /** Frase de la razón de fin desde la perspectiva del jugador, o `null`. */
  protected reasonText(reason: MatchEndReason, outcome: MatchOutcome | null): string | null {
    if (reason === null || outcome === null) {
      return null;
    }
    return REASON_COPY[reason][outcome];
  }

  /** Corta el match (WS + estado) y vuelve al overworld sin dejarlo en el historial. */
  protected leaveToOverworld(): void {
    this.facade.leaveMatch();
    void this.router.navigate(['/overworld'], { replaceUrl: true });
  }
}
