import { AsyncPipe } from '@angular/common';
import { ChangeDetectionStrategy, Component, inject } from '@angular/core';

import { MatchBoardFacadeService } from '../match-board.facade';

/** Glifo por tipo de evento (pixel-font). Fallback `•` para tipos nuevos. */
const EVENT_ICONS: Record<string, string> = {
  TURN_STARTED: '▸',
  ATTACK_RESOLVED: '⚔',
  CONDITION_APPLIED: '☣',
  KNOCKOUT: '✖',
  PRIZE_TAKEN: '★',
  MATCH_FINISHED: '🏁',
  COIN_FLIP_RESOLVED: '◉',
  MATCH_SETUP_COMPLETED: '✓',
  MULLIGAN_DECLARED: '↺',
  ATTACH_ENERGY: '⚡',
  RETREAT: '↩',
  PLAY_CARD: '＋',
};

/** Etiqueta legible por tipo de evento. Fallback al `eventType` crudo. */
const EVENT_LABELS: Record<string, string> = {
  TURN_STARTED: 'Empieza el turno',
  ATTACK_RESOLVED: 'Ataque',
  CONDITION_APPLIED: 'Condición especial',
  KNOCKOUT: 'Pokémon debilitado',
  PRIZE_TAKEN: 'Premio tomado',
  MATCH_FINISHED: 'Fin de la partida',
  COIN_FLIP_RESOLVED: 'Sorteo de inicio',
  MATCH_SETUP_COMPLETED: 'Preparación lista',
  MULLIGAN_DECLARED: 'Mulligan',
  ATTACH_ENERGY: 'Energía adherida',
  RETREAT: 'Retirada',
  PLAY_CARD: 'Carta jugada',
};

const DEFAULT_ICON = '•';

/**
 * MB-07, Entregable 3 — Registro de eventos en vivo. Lista scrolleable que
 * consume `actionLog$` del {@link MatchBoardFacadeService}; cada fila lleva un
 * ícono según el tipo de evento. Presentacional: el origen del log es el
 * facade, esta pieza no toca el WebSocket ni `MatchState`.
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

  /** Registro de la partida, ya mapeado a `ActionLogEntry`. */
  readonly entries$ = this.facade.actionLog$;

  protected icon(eventType: string): string {
    return EVENT_ICONS[eventType] ?? DEFAULT_ICON;
  }

  protected label(eventType: string): string {
    return EVENT_LABELS[eventType] ?? eventType;
  }
}
