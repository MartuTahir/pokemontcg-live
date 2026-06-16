import { ChangeDetectionStrategy, Component, computed, input } from '@angular/core';

/** Tokens del DS que el avatar usa como paleta de fallback (sin imagen). */
const PLACEHOLDER_PALETTE = [
  'var(--accent-red)',
  'var(--accent-blue)',
  'var(--status-quemado)',
  'var(--status-confundido)',
  'var(--status-paralizado)',
  'var(--color-success)',
] as const;

/**
 * Avatar del jugador — círculo con la cara del personaje en `src` cuando
 * está disponible, o un placeholder GBA con la inicial del username sobre
 * un color determinístico del DS cuando no.
 *
 * Diseñado para reusarse en cualquier lista/header que muestre jugadores
 * (FD-21 matchmaking, futuros chats, leaderboards, sala del tablero).
 * Ver docs/design-system.md.
 */
@Component({
  selector: 'gba-avatar',
  imports: [],
  templateUrl: './gba-avatar.html',
  styleUrl: './gba-avatar.scss',
  changeDetection: ChangeDetectionStrategy.OnPush,
})
export class GbaAvatar {
  readonly username = input.required<string>();
  /** URL del sprite real cuando esté disponible; null mientras tanto. */
  readonly src = input<string | null>(null);

  protected readonly initial = computed(
    () => this.username().charAt(0).toUpperCase() || '?',
  );

  protected readonly bgColor = computed(() => {
    const name = this.username();
    if (!name) return PLACEHOLDER_PALETTE[0];
    const hash = Array.from(name).reduce(
      (acc, ch) => acc + ch.charCodeAt(0),
      0,
    );
    return PLACEHOLDER_PALETTE[hash % PLACEHOLDER_PALETTE.length];
  });
}
