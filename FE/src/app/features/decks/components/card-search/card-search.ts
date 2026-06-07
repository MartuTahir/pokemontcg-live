import {
  ChangeDetectionStrategy,
  Component,
  computed,
  input,
  output,
  signal,
} from '@angular/core';

import { PokemonCard } from '../../../../shared/components/pokemon-card/pokemon-card';
import { CARD_TYPES, type Card, type CardType } from '../../../../shared/models/card.model';

type TypeFilter = CardType | 'ALL';

/**
 * Searchable catalog of the xy1 set for the deck builder (#72): client-side
 * filter by name and card type over the catalog the page already loaded, with
 * an "add" action per card and a badge showing how many copies the draft holds.
 * Pure presentation — the page owns the catalog and the draft.
 */
@Component({
  selector: 'app-card-search',
  imports: [PokemonCard],
  templateUrl: './card-search.html',
  styleUrl: './card-search.scss',
  changeDetection: ChangeDetectionStrategy.OnPush,
})
export class CardSearch {
  readonly cards = input.required<readonly Card[]>();
  /** Copies of each card currently in the draft, keyed by card id. */
  readonly quantities = input.required<ReadonlyMap<string, number>>();

  readonly add = output<Card>();

  protected readonly cardTypes = CARD_TYPES;
  protected readonly nameQuery = signal('');
  protected readonly typeFilter = signal<TypeFilter>('ALL');

  protected readonly filtered = computed(() => {
    const query = this.nameQuery().trim().toLowerCase();
    const type = this.typeFilter();
    return this.cards().filter(
      (card) =>
        (query === '' || card.name.toLowerCase().includes(query)) &&
        (type === 'ALL' || card.type === type),
    );
  });

  protected onNameInput(event: Event): void {
    this.nameQuery.set((event.target as HTMLInputElement).value);
  }

  protected onTypeChange(event: Event): void {
    this.typeFilter.set((event.target as HTMLSelectElement).value as TypeFilter);
  }

  protected typeLabel(type: CardType): string {
    return type.replaceAll('_', ' ');
  }

  protected quantityOf(card: Card): number {
    return this.quantities().get(card.id) ?? 0;
  }
}
