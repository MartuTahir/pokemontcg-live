import {
  ChangeDetectionStrategy,
  Component,
  computed,
  inject,
  signal,
} from '@angular/core';
import { takeUntilDestroyed } from '@angular/core/rxjs-interop';
import { EMPTY, expand, reduce } from 'rxjs';

import { CardService } from '../../../../core/services/card.service';
import { PokemonCard } from '../../../../shared/components/pokemon-card/pokemon-card';
import { CARD_TYPES, Card, CardType } from '../../../../shared/models/card.model';

/** Catalog set rendered by this validation page. */
const SET = 'xy1';
/** BE clamps `size` to 1..100, so the full set is fetched page by page. */
const PAGE_SIZE = 100;

type TypeFilter = CardType | 'ALL';

/**
 * Dummy validation page (issue #20): renders the full xy1 catalog as a grid of
 * `<app-pokemon-card>` with client-side search by name and filter by type.
 * Not part of the game flow — its only job is to prove the catalog renders.
 */
@Component({
  selector: 'app-cards-page',
  imports: [PokemonCard],
  templateUrl: './cards-page.html',
  styleUrl: './cards-page.scss',
  changeDetection: ChangeDetectionStrategy.OnPush,
})
export class CardsPage {
  private readonly cardService = inject(CardService);

  protected readonly cardTypes = CARD_TYPES;
  protected readonly nameQuery = signal('');
  protected readonly typeFilter = signal<TypeFilter>('ALL');
  protected readonly loading = signal(true);
  protected readonly error = signal(false);

  private readonly allCards = signal<Card[]>([]);

  protected readonly total = computed(() => this.allCards().length);

  protected readonly filtered = computed(() => {
    const query = this.nameQuery().trim().toLowerCase();
    const type = this.typeFilter();
    return this.allCards().filter(
      (card) =>
        (query === '' || card.name.toLowerCase().includes(query)) &&
        (type === 'ALL' || card.type === type),
    );
  });

  constructor() {
    this.loadAll();
  }

  protected onNameInput(event: Event): void {
    this.nameQuery.set((event.target as HTMLInputElement).value);
  }

  protected onTypeChange(event: Event): void {
    this.typeFilter.set((event.target as HTMLSelectElement).value as TypeFilter);
  }

  protected typeLabel(type: CardType): string {
    return type.replaceAll('_', ' ');
  }

  private loadAll(): void {
    this.loading.set(true);
    this.error.set(false);

    this.cardService
      .searchCards({ set: SET, page: 1, size: PAGE_SIZE })
      .pipe(
        expand((response) =>
          // Guard `size > 0`: a malformed envelope with size 0 would otherwise
          // make `page * size < total` always true and loop forever.
          response.size > 0 && response.page * response.size < response.total
            ? this.cardService.searchCards({
                set: SET,
                page: response.page + 1,
                size: PAGE_SIZE,
              })
            : EMPTY,
        ),
        reduce((acc, response) => acc.concat(response.content), [] as Card[]),
        takeUntilDestroyed(),
      )
      .subscribe({
        next: (cards) => {
          this.allCards.set(cards);
          this.loading.set(false);
        },
        error: () => {
          this.error.set(true);
          this.loading.set(false);
        },
      });
  }
}
