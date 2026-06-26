import { HttpClient } from '@angular/common/http';
import { Injectable, computed, effect, inject, signal } from '@angular/core';
import { takeUntilDestroyed } from '@angular/core/rxjs-interop';

import { environment } from '../../../../environments/environment';
import { isChatErrorCode } from '../domain/action-rejected';
import { MatchChatMessage } from '../domain/chat-message';
import { MatchStateService } from '../../../core/services/match-state.service';
import { WebSocketService } from '../../../core/services/web-socket.service';

const MAX_CHAT_HISTORY = 50;
const MAX_PENDING_MATCH_WINDOW_MS = 5_000;
const CHAT_HISTORY_REFRESH_MS = 2_000;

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

  private localMessageSeq = 0;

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

      const historySub = this.refreshHistory(matchId);
      const pollTimer = setInterval(() => {
        void this.refreshHistory(matchId);
      }, CHAT_HISTORY_REFRESH_MS);

      this.ws.subscribe(topic, (body) => this.handleIncoming(matchId, body));

      onCleanup(() => {
        historySub.unsubscribe();
        clearInterval(pollTimer);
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
        this.discardPendingMessages();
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
    this.appendPendingMessage(matchId, trimmed);
    this.ws.send(`/app/match/${matchId}/chat`, { text: trimmed });
    return true;
  }

  private handleIncoming(matchId: number, body: unknown): void {
    if (!isChatMessage(body) || body.matchId !== matchId) {
      return;
    }
    this.mergeServerMessages([body]);
  }

  private appendPendingMessage(matchId: number, text: string): void {
    const pending: MatchChatMessage = {
      seq: this.nextLocalSequence(),
      matchId,
      senderId: -1,
      senderUsername: this.myUsername(),
      text,
      sentAt: new Date().toISOString(),
      clientKey: this.nextClientKey(),
      pending: true,
    };
    this._messages.update((messages) => this.limitHistory([...messages, pending]));
  }

  private refreshHistory(matchId: number) {
    return this.http.get<MatchChatMessage[]>(chatHistoryUrl(matchId)).subscribe({
      next: (messages) => {
        this.mergeServerMessages(messages);
        this._loading.set(false);
      },
      error: () => {
        this._loading.set(false);
        this._error.set('No se pudo cargar el chat de la partida.');
      },
    });
  }

  private mergeServerMessages(messages: readonly MatchChatMessage[]): void {
    const merged = [...this._messages()];

    for (const message of messages) {
      const pendingIndex = this.findPendingMessageIndex(merged, message);
      if (pendingIndex !== -1) {
        merged[pendingIndex] = message;
        continue;
      }

      const existingIndex = merged.findIndex((item) => item.seq === message.seq);
      if (existingIndex !== -1) {
        merged[existingIndex] = message;
        continue;
      }

      merged.push(message);
    }

    this._messages.set(this.limitHistory(merged));
  }

  private discardPendingMessages(): void {
    this._messages.update((messages) => messages.filter((message) => !message.pending));
  }

  private findPendingMessageIndex(
    messages: readonly MatchChatMessage[],
    incoming: MatchChatMessage,
  ): number {
    return messages.findIndex((message) =>
      message.pending === true &&
      message.matchId === incoming.matchId &&
      message.senderUsername === incoming.senderUsername &&
      message.text === incoming.text &&
      this.isRecentPendingMessage(message),
    );
  }

  private isRecentPendingMessage(message: MatchChatMessage): boolean {
    const pendingAt = new Date(message.sentAt).getTime();
    if (Number.isNaN(pendingAt)) {
      return true;
    }
    return Date.now() - pendingAt <= MAX_PENDING_MATCH_WINDOW_MS;
  }

  private limitHistory(messages: readonly MatchChatMessage[]): readonly MatchChatMessage[] {
    return [...messages]
      .sort((a, b) => this.compareMessages(a, b))
      .slice(-MAX_CHAT_HISTORY);
  }

  private compareMessages(a: MatchChatMessage, b: MatchChatMessage): number {
    const aTime = new Date(a.sentAt).getTime();
    const bTime = new Date(b.sentAt).getTime();
    if (!Number.isNaN(aTime) && !Number.isNaN(bTime) && aTime !== bTime) {
      return aTime - bTime;
    }
    if (a.seq !== b.seq) {
      return a.seq - b.seq;
    }
    const aKey = a.clientKey ?? '';
    const bKey = b.clientKey ?? '';
    return aKey.localeCompare(bKey);
  }

  private nextLocalSequence(): number {
    this.localMessageSeq += 1;
    return -this.localMessageSeq;
  }

  private nextClientKey(): string {
    return `local-${Date.now()}-${this.localMessageSeq}`;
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
