import { ChangeDetectionStrategy, Component, computed, inject, signal } from '@angular/core';

import { GbaAvatar } from '../../../../shared/ui-gba/gba-avatar/gba-avatar';
import { GbaButton } from '../../../../shared/ui-gba/gba-button/gba-button';
import { MatchChatService } from '../match-chat.service';

@Component({
  selector: 'app-match-chat-panel',
  imports: [GbaAvatar, GbaButton],
  templateUrl: './match-chat-panel.html',
  styleUrl: './match-chat-panel.scss',
  changeDetection: ChangeDetectionStrategy.OnPush,
})
export class MatchChatPanel {
  private readonly chat = inject(MatchChatService);

  protected readonly chatMessages = this.chat.messages;
  protected readonly chatLoading = this.chat.loading;
  protected readonly chatError = this.chat.error;
  protected readonly chatDraft = signal('');
  protected readonly chatCanSend = computed(
    () => this.chatDraft().trim().length > 0 && !this.chatLoading(),
  );

  protected readonly myUsername = this.chat.myUsername;

  protected onChatDraftInput(event: Event): void {
    const target = event.target as HTMLTextAreaElement | null;
    this.chatDraft.set(target?.value ?? '');
    this.chat.clearError();
  }

  protected onChatKeydown(event: KeyboardEvent): void {
    if (event.key !== 'Enter' || event.shiftKey) {
      return;
    }
    event.preventDefault();
    this.sendChat();
  }

  protected sendChat(): void {
    if (this.chat.send(this.chatDraft())) {
      this.chatDraft.set('');
    }
  }

  protected isOwnChatMessage(senderUsername: string): boolean {
    return senderUsername === this.myUsername();
  }

  protected trackChatMessage(_index: number, message: { seq: number; clientKey?: string }): string | number {
    return message.clientKey ?? message.seq;
  }

  protected formatChatTime(value: string): string {
    return new Intl.DateTimeFormat('es-AR', {
      hour: '2-digit',
      minute: '2-digit',
    }).format(new Date(value));
  }
}
