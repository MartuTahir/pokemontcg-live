import {
  ChangeDetectionStrategy,
  Component,
  DestroyRef,
  computed,
  effect,
  inject,
  signal,
} from '@angular/core';
import { takeUntilDestroyed } from '@angular/core/rxjs-interop';

import { DeckService } from '../../../core/services/deck.service';
import { GameBridge } from '../../../core/services/game-bridge';
import { GbaBox } from '../../../shared/ui-gba/gba-box/gba-box';

/**
 * Onboarding hint banner pinned to the top of the overworld.
 *
 * Shows the next step until the player reaches the Gym for the first time, then
 * hides for good ({@link GameBridge.gymVisited}). The step is derived from the
 * session: greet the professor → build a deck → go to the Gym. The deck check
 * re-runs whenever the deck builder closes, so building a deck advances the hint.
 */
@Component({
  selector: 'app-onboarding-banner',
  imports: [GbaBox],
  templateUrl: './onboarding-banner.html',
  styleUrl: './onboarding-banner.scss',
  changeDetection: ChangeDetectionStrategy.OnPush,
})
export class OnboardingBanner {
  private readonly bridge = inject(GameBridge);
  private readonly decks = inject(DeckService);
  private readonly destroyRef = inject(DestroyRef);

  private readonly hasDeck = signal(false);
  private deckBuilderWasOpen = false;

  /** The next step to show, or `null` once onboarding is done (Gym reached). */
  protected readonly step = computed<string | null>(() => {
    if (this.bridge.gymVisited()) {
      return null;
    }
    if (!this.bridge.pokedexUnlocked()) {
      return 'Hablá con el Profesor, frente al Centro Pokémon: él te habilita la Pokédex.';
    }
    if (!this.hasDeck()) {
      return 'Entrá al Centro Pokémon y armá tu primer mazo con la enfermera.';
    }
    return '¡Ya tenés equipo! Andá al Gym para tu primer combate.';
  });

  constructor() {
    this.refreshDecks();
    // Cerrar el deck builder puede dejar un mazo nuevo: re-chequeamos el conteo.
    effect(() => {
      const open = this.bridge.deckBuilderOpen();
      if (this.deckBuilderWasOpen && !open) {
        this.refreshDecks();
      }
      this.deckBuilderWasOpen = open;
    });
  }

  private refreshDecks(): void {
    this.decks
      .list()
      .pipe(takeUntilDestroyed(this.destroyRef))
      .subscribe({
        next: (decks) => this.hasDeck.set(decks.length > 0),
        error: () => this.hasDeck.set(false),
      });
  }
}
