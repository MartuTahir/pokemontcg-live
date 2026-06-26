import { Injectable, computed, inject, isDevMode, signal } from '@angular/core';
import { Observable, Subject } from 'rxjs';

import { ActionRejected, isErrorCode } from '../../features/match/domain/action-rejected';
import { MatchEvent, isMatchEventType } from '../../features/match/domain/match-event';
import { MatchState } from '../../features/match/domain/match-state';
import { WebSocketService } from './web-socket.service';

/**
 * Feature service que actúa de Adapter entre el `WebSocketService` (transport
 * STOMP genérico, payloads `unknown`) y el dominio FE del tablero del match
 * (#217).
 *
 * <p>Suscribe tres destinos para una partida:</p>
 * <ul>
 *   <li>{@code /user/queue/match/{id}/state} — `MatchState` filtrado por
 *       perspectiva (#219), el último snapshot queda expuesto en el signal
 *       {@link state}.</li>
 *   <li>{@code /topic/match/{id}/events} — broadcast público del Observer del
 *       engine (#218), acumulado en {@link events}.</li>
 *   <li>{@code /user/queue/errors} — `ActionRejected` del controller (#216),
 *       reemitido por {@link errors$} solo si el `matchId` coincide con el
 *       activo (la queue es por-usuario, no por-partida).</li>
 * </ul>
 *
 * <p>Patrón GoF: Adapter (transport → dominio + DTO → modelo) + Facade
 * (un único {@link connect} oculta los tres destinos) + Observer participation
 * (los signals son Subject del lado del tablero).</p>
 */
@Injectable({ providedIn: 'root' })
export class MatchStateService {
  private readonly ws = inject(WebSocketService);

  private readonly _state = signal<MatchState | null>(null);
  /** Último `MatchState` recibido para la partida activa, o `null` antes del primer mensaje. */
  readonly state = this._state.asReadonly();

  private readonly _events = signal<MatchEvent[]>([]);
  /** Log acumulado de eventos públicos del Observer (en orden de llegada). */
  readonly events = this._events.asReadonly();

  /** {@code true} cuando hay una partida activa (entre {@link connect} y {@link disconnect}). */
  readonly isConnected = computed(() => this.activeMatchId() !== null);

  private readonly _activeMatchId = signal<number | null>(null);
  /** Match al que está conectado este service, o `null` si no hay sesión activa (#315). */
  readonly activeMatchId = this._activeMatchId.asReadonly();

  private readonly _errors = new Subject<ActionRejected>();
  /** Stream de rechazos del backend (`ACTION_REJECTED`) ya filtrado por `matchId`. */
  readonly errors$: Observable<ActionRejected> = this._errors.asObservable();

  /**
   * Abre el transport (idempotente — el WS ignora reconexiones) y se suscribe
   * a los tres destinos de la partida {@code matchId}.
   *
   * <p>Si ya había una partida activa, se desconecta primero — el service
   * sirve a una sola partida a la vez (el tablero solo renderiza una).</p>
   */
  connect(matchId: number): void {
    if (this._activeMatchId() === matchId) {
      return;
    }
    if (this._activeMatchId() !== null) {
      this.disconnect();
    }

    this._activeMatchId.set(matchId);
    this.ws.connect();
    this.ws.subscribeToUserQueue(stateDestination(matchId), (body) => this.handleState(body));
    this.ws.subscribe(eventsDestination(matchId), (body) => this.handleEvent(body));
    this.ws.subscribeToUserQueue(ERRORS_DESTINATION, (body) => this.handleError(body));
  }

  /**
   * Cierra las suscripciones de la partida activa y resetea los signals. Es
   * no-op si nunca se llamó a {@link connect}. La conexión STOMP queda abierta
   * — otros features pueden seguir usándola.
   */
  disconnect(): void {
    const matchId = this._activeMatchId();
    if (matchId === null) {
      return;
    }
    this.ws.unsubscribeFromUserQueue(stateDestination(matchId));
    this.ws.unsubscribe(eventsDestination(matchId));
    this.ws.unsubscribeFromUserQueue(ERRORS_DESTINATION);

    this._activeMatchId.set(null);
    this._state.set(null);
    this._events.set([]);
  }

  // ---- handlers ---------------------------------------------------------

  private handleState(body: unknown): void {
    if (!isObject(body) || typeof body['matchId'] !== 'number') {
      this.log('state payload descartado por shape inválido');
      return;
    }
    if (body['matchId'] !== this._activeMatchId()) {
      // Defensa: una queue zombie de una partida anterior. Spring no debería
      // entregarlo, pero si pasa no contaminamos el signal.
      return;
    }
    const incoming = body as unknown as MatchState;
    // Defensa contra payloads con `log: null` (un BE viejo dejaba el log fuera
    // del resend de reconexión). Conservamos el log previo en lugar de
    // pisarlo con vacío — así el panel del registro #387 no se queda en blanco.
    const previous = this._state();
    const log = incoming.log ?? previous?.log ?? [];
    this._state.set({ ...incoming, log });
  }

  private handleEvent(body: unknown): void {
    if (!isObject(body) || !isMatchEventType(body['type'])) {
      this.log('event payload descartado por type inválido');
      return;
    }
    const event = body as unknown as MatchEvent;
    this._events.update((log) => [...log, event]);
  }

  private handleError(body: unknown): void {
    if (
      !isObject(body) ||
      typeof body['matchId'] !== 'number' ||
      !isErrorCode(body['errorCode']) ||
      typeof body['reason'] !== 'string'
    ) {
      this.log('error payload descartado por shape inválido');
      return;
    }
    if (body['matchId'] !== this._activeMatchId()) {
      // ACTION_REJECTED puede llegar de otra partida (la queue /user/queue/errors
      // es por-usuario): solo emitimos los del match activo.
      return;
    }
    this._errors.next(body as unknown as ActionRejected);
  }

  private log(message: string): void {
    if (isDevMode()) {
      console.log(`[match-state] ${message}`);
    }
  }
}

function stateDestination(matchId: number): string {
  return `/queue/match/${matchId}/state`;
}

function eventsDestination(matchId: number): string {
  return `/topic/match/${matchId}/events`;
}

const ERRORS_DESTINATION = '/queue/errors';

function isObject(value: unknown): value is Record<string, unknown> {
  return typeof value === 'object' && value !== null;
}
