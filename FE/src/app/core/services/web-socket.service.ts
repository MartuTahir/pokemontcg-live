import { Injectable, inject, isDevMode, signal } from '@angular/core';
import { Client, IFrame, IMessage, IStompSocket, StompConfig, StompSubscription } from '@stomp/stompjs';
import SockJS from 'sockjs-client';
import { environment } from '../../../environments/environment';
import { ConnectionStatus } from '../../shared/models/connection-status';
import { AuthService } from './auth.service';

/** Handler for a parsed STOMP message body. */
export type WsMessageHandler = (body: unknown) => void;

interface ActiveSubscription {
  readonly destination: string;
  readonly handler: WsMessageHandler;
  stompSubscription?: StompSubscription;
}

const BACKOFF_BASE_MS = 1_000;
const BACKOFF_MAX_MS = 30_000;

/** Maximum number of automatic reconnect attempts before giving up. */
export const MAX_RECONNECT_ATTEMPTS = 5;

/**
 * Singleton STOMP-over-SockJS transport (#220). Low-level only: connection,
 * exponential-backoff reconnect, subscribe/send. Domain logic lives in
 * `MatchStateService` (#217), which consumes this.
 *
 * <p>The JWT from {@link AuthService} is sent in the CONNECT frame's
 * `Authorization` header (read lazily at connect time, so a rotated token is
 * picked up on the next (re)connection). Reconnection is driven here — the
 * STOMP client's own `reconnectDelay` is disabled — to get an exponential
 * backoff (1s → 2s → 4s → 8s → 16s, capped at 30s, reset on a clean connect).
 * Active subscriptions are re-applied on every (re)connect.</p>
 */
@Injectable({ providedIn: 'root' })
export class WebSocketService {
  private readonly auth = inject(AuthService);
  private readonly endpoint = `${environment.apiBaseUrl}/ws`;

  private readonly _status = signal<ConnectionStatus>('DISCONNECTED');
  /** Connection lifecycle, for the reconnection UI (MB-12). */
  readonly status = this._status.asReadonly();

  private readonly _attempt = signal(0);
  /** Current reconnect attempt count (increments on each failed attempt, resets on connect/disconnect). */
  readonly attempt = this._attempt.asReadonly();
  /** Maximum automatic reconnect attempts before transitioning to terminal DISCONNECTED. */
  readonly maxAttempts = MAX_RECONNECT_ATTEMPTS;

  private client: Client | null = null;
  private readonly subscriptions: ActiveSubscription[] = [];
  private reconnectTimer: ReturnType<typeof setTimeout> | null = null;
  private reconnectAttempt = 0;
  private intentionalClose = false;

  /** Opens the connection if not already connecting/connected. Idempotent. */
  connect(): void {
    if (this.client?.active) {
      return;
    }
    this.intentionalClose = false;
    this._status.set('CONNECTING');
    this.activateNewClient();
  }

  /** Closes the connection and cancels any pending reconnect. */
  disconnect(): void {
    this.intentionalClose = true;
    this.clearReconnectTimer();
    this.reconnectAttempt = 0;
    this._attempt.set(0);
    this.subscriptions.length = 0;
    void this.client?.deactivate();
    this.client = null;
    this._status.set('DISCONNECTED');
  }

  /**
   * Subscribes a handler to a broadcast destination (e.g.
   * {@code /topic/match/1/events}). Re-applied automatically across reconnects.
   */
  subscribe(destination: string, handler: WsMessageHandler): void {
    const subscription: ActiveSubscription = { destination, handler };
    this.subscriptions.push(subscription);
    if (this.client?.connected) {
      this.openSubscription(subscription);
    }
  }

  /**
   * Subscribes to a per-user queue (e.g. {@code /queue/match/1/state}). The
   * {@code /user} prefix is added so Spring routes it to this session.
   */
  subscribeToUserQueue(destination: string, handler: WsMessageHandler): void {
    this.subscribe(`/user${destination}`, handler);
  }

  /**
   * Closes a single subscription by destination without tearing down the STOMP
   * connection. Lets feature services (e.g. {@code MatchStateService}) leave a
   * match without affecting other consumers that share this transport. No-op
   * if the destination was never subscribed.
   */
  unsubscribe(destination: string): void {
    const index = this.subscriptions.findIndex((s) => s.destination === destination);
    if (index === -1) {
      return;
    }
    const [removed] = this.subscriptions.splice(index, 1);
    removed.stompSubscription?.unsubscribe();
  }

  /** Same as {@link unsubscribe} but prepends {@code /user} for per-user queues. */
  unsubscribeFromUserQueue(destination: string): void {
    this.unsubscribe(`/user${destination}`);
  }

  /** Sends a JSON message to an application destination (e.g. {@code /app/...}). */
  send(destination: string, body: unknown): void {
    this.client?.publish({ destination, body: JSON.stringify(body) });
  }

  // ---- internals ---------------------------------------------------------

  /** Seam so tests can substitute a mock STOMP client. */
  protected createClient(config: StompConfig): Client {
    return new Client(config);
  }

  private activateNewClient(): void {
    this.client = this.createClient(this.stompConfig());
    this.client.activate();
  }

  private stompConfig(): StompConfig {
    return {
      webSocketFactory: () => new SockJS(this.endpoint) as unknown as IStompSocket,
      connectHeaders: this.authHeaders(),
      reconnectDelay: 0, // reconnection is driven here, with exponential backoff
      onConnect: () => this.handleConnect(),
      onWebSocketClose: () => this.handleClose(),
      onStompError: (frame: IFrame) => this.log(`stomp error: ${frame.headers['message'] ?? ''}`),
    };
  }

  private handleConnect(): void {
    this.reconnectAttempt = 0;
    this._attempt.set(0);
    this._status.set('CONNECTED');
    this.log('connected');
    this.subscriptions.forEach((subscription) => this.openSubscription(subscription));
  }

  private handleClose(): void {
    if (this.intentionalClose) {
      return;
    }
    this._status.set('RECONNECTING');
    this.scheduleReconnect();
  }

  private scheduleReconnect(): void {
    // Terminal guard: if the cap is reached, stop reconnecting and mark as disconnected.
    if (this.reconnectAttempt >= MAX_RECONNECT_ATTEMPTS) {
      this._status.set('DISCONNECTED');
      return;
    }

    const delay = Math.min(BACKOFF_BASE_MS * 2 ** this.reconnectAttempt, BACKOFF_MAX_MS);
    this.reconnectAttempt += 1;
    this._attempt.set(this.reconnectAttempt);
    this.log(`reconnecting in ${delay}ms (attempt ${this.reconnectAttempt}/${MAX_RECONNECT_ATTEMPTS})`);
    this.reconnectTimer = setTimeout(() => {
      if (this.intentionalClose) {
        return;
      }
      // Rebuild the client (and re-read the JWT) for a clean reconnect attempt.
      this.activateNewClient();
    }, delay);
  }

  private openSubscription(subscription: ActiveSubscription): void {
    subscription.stompSubscription = this.client?.subscribe(
      subscription.destination,
      (message: IMessage) => subscription.handler(this.parse(message.body)),
    );
  }

  private authHeaders(): Record<string, string> {
    const token = this.auth.token();
    return token ? { Authorization: `Bearer ${token}` } : {};
  }

  private parse(body: string): unknown {
    if (!body) {
      return null;
    }
    try {
      return JSON.parse(body) as unknown;
    } catch {
      return body;
    }
  }

  private clearReconnectTimer(): void {
    if (this.reconnectTimer) {
      clearTimeout(this.reconnectTimer);
      this.reconnectTimer = null;
    }
  }

  private log(message: string): void {
    if (isDevMode()) {
      console.log(`[ws] ${message}`);
    }
  }
}
