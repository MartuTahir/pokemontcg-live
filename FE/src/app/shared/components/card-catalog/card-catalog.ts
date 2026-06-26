import { CdkVirtualScrollViewport, ScrollingModule } from '@angular/cdk/scrolling';
import {
  ChangeDetectionStrategy,
  Component,
  DestroyRef,
  ViewChild,
  computed,
  inject,
  input,
  output,
  signal,
} from '@angular/core';
import { takeUntilDestroyed } from '@angular/core/rxjs-interop';
import { EMPTY, expand, reduce } from 'rxjs';

import { CardService } from '../../../core/services/card.service';
import { CardCell } from '../card-cell/card-cell';
import { CardDetail } from '../card-detail/card-detail';
import { Card, ELEMENT_TYPES, ElementType } from '../../models/card.model';
import { GbaButton } from '../../ui-gba/gba-button/gba-button';
import { GbaChip } from '../../ui-gba/gba-chip/gba-chip';
import { GbaEnergyIcon } from '../../ui-gba/gba-energy-icon/gba-energy-icon';

const SET = 'xy1';
const PAGE_SIZE = 100;
const ROW_HEIGHT_PX = 204;

type Category = 'POKEMON' | 'ENTRENADOR' | 'ENERGIA';

/**
 * Shared card catalog (FD-19/#281). Loads the full xy1 set with CDK virtual
 * scroll and exposes optional deck-builder controls (qty overlay, add/remove
 * outputs) via `showDeckControls`.
 */
@Component({
  selector: 'app-card-catalog',
  imports: [ScrollingModule, CardCell, CardDetail, GbaButton, GbaChip, GbaEnergyIcon],
  templateUrl: './card-catalog.html',
  styleUrl: './card-catalog.scss',
  changeDetection: ChangeDetectionStrategy.OnPush,
})
export class CardCatalog {
  private readonly cardService = inject(CardService);
  private readonly destroyRef = inject(DestroyRef);

  @ViewChild(CdkVirtualScrollViewport)
  private viewport?: CdkVirtualScrollViewport;

  // --- Inputs ---
  readonly cols = input<number>(4);
  readonly quantities = input<ReadonlyMap<string, number>>(new Map());
  readonly showDeckControls = input<boolean>(false);
  readonly canAddCard = input<(card: Card) => boolean>(() => true);
  readonly deckFull = input<boolean>(false);

  // --- Outputs ---
  readonly add = output<Card>();
  readonly remove = output<Card>();

  // --- Catalog state ---
  protected readonly loading = signal(true);
  protected readonly error = signal(false);
  private readonly allCards = signal<readonly Card[]>([]);

  // --- Filter state ---
  protected readonly elementTypes = ELEMENT_TYPES;
  protected readonly categories: readonly { id: Category; label: string }[] = [
    { id: 'POKEMON', label: 'Pokémon' },
    { id: 'ENTRENADOR', label: 'Entrenador' },
    { id: 'ENERGIA', label: 'Energía' },
  ];
  protected readonly rowHeight = ROW_HEIGHT_PX;
  protected readonly query = signal('');
  protected readonly selectedTypes = signal<ReadonlySet<ElementType>>(new Set());
  protected readonly selectedCategory = signal<Category | null>(null);
  protected readonly sortMode = signal<'num' | 'asc' | 'desc'>('num');
  protected readonly focusedCard = signal<Card | null>(null);

  protected readonly hasActiveFilters = computed(
    () =>
      this.query().trim().length > 0 ||
      this.selectedTypes().size > 0 ||
      this.selectedCategory() !== null,
  );

  protected readonly filtered = computed(() => {
    const q = this.query().trim().toLowerCase();
    const types = this.selectedTypes();
    const cat = this.selectedCategory();
    const list = this.allCards().filter((card) => {
      if (q && !card.name.toLowerCase().includes(q)) return false;
      if (types.size > 0 && (!card.elementType || !types.has(card.elementType))) return false;
      if (cat && !card.type.startsWith(cat)) return false;
      return true;
    });
    const mode = this.sortMode();
    if (mode === 'num') return list;
    const sorted = [...list].sort((a, b) => a.name.localeCompare(b.name, 'es'));
    return mode === 'asc' ? sorted : sorted.reverse();
  });

  protected readonly rows = computed(() => {
    const list = this.filtered();
    const cols = this.cols();
    const out: Card[][] = [];
    for (let i = 0; i < list.length; i += cols) {
      out.push(list.slice(i, i + cols));
    }
    return out;
  });

  protected readonly trackRow = (index: number): number => index;

  constructor() {
    this.cardService
      .searchCards({ set: SET, page: 1, size: PAGE_SIZE })
      .pipe(
        expand((res) =>
          res.size > 0 && res.page * res.size < res.total
            ? this.cardService.searchCards({ set: SET, page: res.page + 1, size: PAGE_SIZE })
            : EMPTY,
        ),
        reduce((acc, res) => acc.concat(res.content), [] as Card[]),
        takeUntilDestroyed(this.destroyRef),
      )
      .subscribe({
        next: (cards) => {
          this.allCards.set([...cards].sort((a, b) => cardNumber(a) - cardNumber(b)));
          this.loading.set(false);
        },
        error: () => {
          this.error.set(true);
          this.loading.set(false);
        },
      });
  }

  protected toggleType(type: ElementType, selected: boolean): void {
    this.selectedTypes.update((set) => {
      const next = new Set(set);
      if (selected) next.add(type);
      else next.delete(type);
      return next;
    });
    this.scrollToTop();
  }

  protected toggleCategory(cat: Category): void {
    this.selectedCategory.update((curr) => (curr === cat ? null : cat));
    this.scrollToTop();
  }

  protected toggleSort(): void {
    this.sortMode.update((mode) => {
      if (mode === 'num') return 'asc';
      if (mode === 'asc') return 'desc';
      return 'num';
    });
  }

  protected clearFilters(): void {
    this.query.set('');
    this.selectedTypes.set(new Set());
    this.selectedCategory.set(null);
    this.scrollToTop();
  }

  protected onQueryInput(value: string): void {
    this.query.set(value);
    this.scrollToTop();
  }

  private scrollToTop(): void {
    this.viewport?.scrollToIndex(0);
  }

  protected focusCard(card: Card): void {
    this.focusedCard.set(card);
  }

  protected clearFocus(): void {
    this.focusedCard.set(null);
  }
}

function cardNumber(card: Card): number {
  return Number(card.cardNumber ?? card.id.split('-').pop()) || 0;
}
