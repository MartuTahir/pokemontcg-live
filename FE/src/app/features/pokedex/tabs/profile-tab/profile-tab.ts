import {
  ChangeDetectionStrategy,
  Component,
  DestroyRef,
  inject,
  signal,
} from '@angular/core';
import { takeUntilDestroyed } from '@angular/core/rxjs-interop';

import { AuthService } from '../../../../core/services/auth.service';
import { DeckService } from '../../../../core/services/deck.service';
import { GbaAvatar } from '../../../../shared/ui-gba/gba-avatar/gba-avatar';
import { GbaBox } from '../../../../shared/ui-gba/gba-box/gba-box';

/**
 * Pokédex · Perfil tab (FD-19). Trainer card with the player's avatar, username
 * (from the JWT via {@link AuthService.username}) and deck count
 * ({@link DeckService.list}). Read-only.
 */
@Component({
  selector: 'app-pokedex-profile-tab',
  imports: [GbaAvatar, GbaBox],
  templateUrl: './profile-tab.html',
  styleUrl: './profile-tab.scss',
  changeDetection: ChangeDetectionStrategy.OnPush,
})
export class PokedexProfileTab {
  private readonly auth = inject(AuthService);
  private readonly decks = inject(DeckService);
  private readonly destroyRef = inject(DestroyRef);

  protected readonly username = this.auth.username;
  protected readonly deckCount = signal<number | null>(null);

  constructor() {
    this.decks
      .list()
      .pipe(takeUntilDestroyed(this.destroyRef))
      .subscribe({
        next: (decks) => this.deckCount.set(decks.length),
        error: () => this.deckCount.set(0),
      });
  }
}
