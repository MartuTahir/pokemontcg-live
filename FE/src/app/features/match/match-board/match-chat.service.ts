import { HttpClient } from '@angular/common/http';
import { Injectable, computed, effect, inject, signal } from '@angular/core';
import { takeUntilDestroyed } from '@angular/core/rxjs-interop';

import { environment } from '../../../../environments/environment';
import { isChatErrorCode } from '../domain/action-rejected';
import { MatchChatMessage } from '../domain/chat-message';
import { MatchStateService } from '../../../core/services/match-state.service';
import { WebSocketService } from '../../../core/services/web-socket.service';

const MAX_CHAT_HISTORY = 50;

@Injectable({ providedIn: 'root' })
export class MatchChatService {
  private readonly http = inject(HttpClient);
  private readonly matchState = inject(MatchStateService);
  private readonly ws = inject(WebSocketService);

  private readonly _messages = signal<readonly MatchChatMessage[]>([]);
  readonly messages = this._messages.asReadonly();

  private readonly _loading = signal(false);
  readonly loading = this._loading.asReadonly();

  private readonly _error = signal<string | null>(null);
  readonly error = this._error.asReadonly();

  readonly activeMatchId = computed(() => this.matchState.activeMatchId());
  readonly myUsername = computed(() => this.matchState.state()?.yourUsername ?? 'Tú');

  constructor() {
    effect((onCleanup) => {
      const matchId = this.activeMatchId();
      this._messages.set([]);
      this._error.set(null);

      if (matchId === null) {
        this._loading.set(false);
        return;
      }

      const topic = chatTopic(matchId);
      this._loading.set(true);

      const historySub = this.http
        .get<MatchChatMessage[]>(chatHistoryUrl(matchId))
        .subscribe({
          next: (messages) => {
            this.mergeMessages(messages);
            this._loading.set(false);
          },
          error: () => {
            this._loading.set(false);
            this._error.set('No se pudo cargar el chat de la partida.');
          },
        });

      this.ws.subscribe(topic, (body) => this.handleIncoming(matchId, body));

      onCleanup(() => {
        historySub.unsubscribe();
        this.ws.unsubscribe(topic);
      });
    });

    this.matchState.errors$
      .pipe(takeUntilDestroyed())
      .subscribe((rejection) => {
        const matchId = this.activeMatchId();
        if (matchId === null) {
          return;
        }
        if (rejection.matchId !== matchId || !isChatErrorCode(rejection.errorCode)) {
          return;
        }
        this._error.set(rejection.reason);
      });
  }

  clearError(): void {
    this._error.set(null);
  }

  send(text: string): boolean {
    const matchId = this.activeMatchId();
    const trimmed = text.trim();
    if (matchId === null) {
      this._error.set('Todavía no hay una partida activa.');
      return false;
    }
    if (!trimmed) {
      this._error.set('Escribí un mensaje antes de enviarlo.');
      return false;
    }

    this._error.set(null);
    this.ws.send(`/app/match/${matchId}/chat`, { text: trimmed });
    return true;
  }

  private handleIncoming(matchId: number, body: unknown): void {
    if (!isChatMessage(body) || body.matchId !== matchId) {
      return;
    }
    this.mergeMessages([body]);
  }

  private mergeMessages(messages: readonly MatchChatMessage[]): void {
    const merged = new Map<number, MatchChatMessage>();
    for (const message of this._messages()) {
      merged.set(message.seq, message);
    }
    for (const message of messages) {
      merged.set(message.seq, message);
    }
    this._messages.set(
      [...merged.values()].sort((a, b) => a.seq - b.seq).slice(-MAX_CHAT_HISTORY),
    );
  }
}

function chatTopic(matchId: number): string {
  return `/topic/match/${matchId}/chat`;
}

function chatHistoryUrl(matchId: number): string {
  return `${environment.apiBaseUrl}/api/v1/matches/${matchId}/chat`;
}

function isChatMessage(value: unknown): value is MatchChatMessage {
  return (
    typeof value === 'object' &&
    value !== null &&
    typeof (value as MatchChatMessage).seq === 'number' &&
    typeof (value as MatchChatMessage).matchId === 'number' &&
    typeof (value as MatchChatMessage).senderId === 'number' &&
    typeof (value as MatchChatMessage).senderUsername === 'string' &&
    typeof (value as MatchChatMessage).text === 'string' &&
    typeof (value as MatchChatMessage).sentAt === 'string'
  );
}
