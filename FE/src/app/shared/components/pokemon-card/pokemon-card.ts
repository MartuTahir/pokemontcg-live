import { ChangeDetectionStrategy, Component, computed, input } from '@angular/core';
import { AttachedCards, Card } from '../../models/card.model';

/**
 * Static presentation of a Pokémon TCG card: name, type, image, HP and attacks.
 *
 * Pure presentation — no interactions (drag & drop arrives in F6, issue scope).
 * `hp`/`damageCounters`/`attached` are optional runtime overrides used once a card
 * is in play; without them the card renders its printed (catalog) values.
 */
@Component({
  selector: 'app-pokemon-card',
  imports: [],
  templateUrl: './pokemon-card.html',
  styleUrl: './pokemon-card.scss',
  changeDetection: ChangeDetectionStrategy.OnPush,
})
export class PokemonCard {
  readonly card = input.required<Card>();
  readonly hp = input<number>();
  readonly damageCounters = input<number>();
  readonly attached = input<AttachedCards>();

  /** Runtime HP wins over the printed value once the card is in play. */
  readonly displayedHp = computed(() => this.hp() ?? this.card().hp);

  /** Human-readable label for the type chip. */
  readonly typeLabel = computed(() => this.card().type.replaceAll('_', ' '));
}
