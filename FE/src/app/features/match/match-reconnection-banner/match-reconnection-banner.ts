import { ChangeDetectionStrategy, Component, computed, inject } from '@angular/core';
import { Router } from '@angular/router';

import { WebSocketService } from '../../../core/services/web-socket.service';
import { GbaBox } from '../../../shared/ui-gba/gba-box/gba-box';
import { GbaButton } from '../../../shared/ui-gba/gba-button/gba-button';
import { GbaModal } from '../../../shared/ui-gba/gba-modal/gba-modal';

interface BannerCopy {
  /** Short header line, null for CONNECTING state (no header shown). */
  header: string | null;
  /** Main body text. */
  body: string;
}

/**
 * MB-12 — Reconnection banner (#317).
 *
 * Standalone overlay that appears whenever the WebSocket is not CONNECTED.
 * Derives all display state from `WebSocketService` signals via `computed()` —
 * no RxJS, no @Input, no business logic. The only write path is `goToOverworld()`
 * which calls `ws.disconnect()` then navigates away (mirrors `match-end-overlay.ts`).
 *
 * Uses `gba-modal [chromeless]=true` + `gba-box` — same pattern as MB-11.
 */
@Component({
  selector: 'app-match-reconnection-banner',
  standalone: true,
  imports: [GbaModal, GbaBox, GbaButton],
  templateUrl: './match-reconnection-banner.html',
  styleUrl: './match-reconnection-banner.scss',
  changeDetection: ChangeDetectionStrategy.OnPush,
})
export class MatchReconnectionBanner {
  private readonly ws = inject(WebSocketService);
  private readonly router = inject(Router);

  /** Banner is visible when connection is not fully established. */
  protected readonly visible = computed(() => this.ws.status() !== 'CONNECTED');

  /** Terminal state: max attempts exhausted, no further reconnect will occur. */
  protected readonly isTerminal = computed(
    () => this.ws.status() === 'DISCONNECTED' && this.ws.attempt() >= this.ws.maxAttempts,
  );

  /** Approved copy per spec REQ-2. Exact strings, no deviation. */
  protected readonly copy = computed((): BannerCopy => {
    switch (this.ws.status()) {
      case 'CONNECTING':
        return {
          header: null,
          body: 'Conectando al combate...',
        };
      case 'RECONNECTING':
        return {
          header: 'La señal se cortó por un momento.',
          body: 'Reconectando...',
        };
      case 'DISCONNECTED':
        return {
          header: 'No pudimos recuperar la conexión.',
          body: 'El combate quedó en pausa. Podés volver al mapa y continuar la aventura.',
        };
      default:
        return { header: null, body: '' };
    }
  });

  /**
   * Attempt counter label — shown only in RECONNECTING state.
   * Displays 1-based attempt count matching spec REQ-2: "(intento N de M)".
   */
  protected readonly attemptLabel = computed(() =>
    this.ws.status() === 'RECONNECTING'
      ? `(intento ${this.ws.attempt()} de ${this.ws.maxAttempts})`
      : '',
  );

  /**
   * Navigates to the overworld after closing the WebSocket.
   * Disconnect MUST precede navigate — matches spec REQ-5.
   * Replaces URL to prevent the player from going back to a dead match.
   */
  goToOverworld(): void {
    this.ws.disconnect();
    void this.router.navigate(['/overworld'], { replaceUrl: true });
  }
}
