import { ScrollingModule } from '@angular/cdk/scrolling';
import {
  ChangeDetectionStrategy,
  Component,
  DestroyRef,
  computed,
  inject,
  signal,
} from '@angular/core';
import { takeUntilDestroyed } from '@angular/core/rxjs-interop';
import { EMPTY, expand, reduce } from 'rxjs';

import { CardService } from '../../../../core/services/card.service';
import { CardCell } from '../../../../shared/components/card-cell/card-cell';
import { CardDetail } from '../../../../shared/components/card-detail/card-detail';
import {
  Card,
  ELEMENT_TYPES,
  ElementType,
} from '../../../../shared/models/card.model';
import { GbaButton } from '../../../../shared/ui-gba/gba-button/gba-button';
import { GbaChip } from '../../../../shared/ui-gba/gba-chip/gba-chip';
import { GbaEnergyIcon } from '../../../../shared/ui-gba/gba-energy-icon/gba-energy-icon';

const SET = 'xy1';
const PAGE_SIZE = 100;
/** Cards per virtual-scroll row; fixed so the viewport itemSize is constant. */
const COLS = 4;
// Fixed row height; cells stretch to fill it so every card is identical
// regardless of name length (modal box capped at 560px → cells fit ~204px).
const ROW_HEIGHT_PX = 204;

/** Macro card categories (replaces the BE-absent "rarity" filter). */
type Category = 'POKEMON' | 'ENTRENADOR' | 'ENERGIA';

/**
 * Pokédex · Card Storage tab (FD-19). Loads the full xy1 catalog and lists it
 * with CDK virtual scroll (never 146 DOM nodes — §2.4). Client-side filters by
 * name, energy type (chips) and macro category. Click a card → read-only detail.
 */
@Component({
  selector: 'app-pokedex-storage-tab',
  imports: [ScrollingModule, CardCell, CardDetail, GbaButton, GbaChip, GbaEnergyIcon],
  templateUrl: './storage-tab.html',
  styleUrl: './storage-tab.scss',
  changeDetection: ChangeDetectionStrategy.OnPush,
})
export class PokedexStorageTab {
  private readonly cards = inject(CardService);
  private readonly destroyRef = inject(DestroyRef);

  protected readonly elementTypes = ELEMENT_TYPES;
  protected readonly rowHeight = ROW_HEIGHT_PX;
  protected readonly categories: readonly { id: Category; label: string }[] = [
    { id: 'POKEMON', label: 'Pokémon' },
    { id: 'ENTRENADOR', label: 'Entrenador' },
    { id: 'ENERGIA', label: 'Energía' },
  ];

  protected readonly loading = signal(true);
  protected readonly error = signal(false);
  private readonly allCards = signal<readonly Card[]>([]);

  protected readonly query = signal('');
  protected readonly selectedTypes = signal<ReadonlySet<ElementType>>(new Set());
  protected readonly selectedCategory = signal<Category | null>(null);
  protected readonly focused = signal<Card | null>(null);
  /** `num` keeps the printed card-number order; `asc`/`desc` sort by name (A-Z/Z-A). */
  protected readonly sortMode = signal<'num' | 'asc' | 'desc'>('num');

  protected readonly filtered = computed(() => {
    const q = this.query().trim().toLowerCase();
    const types = this.selectedTypes();
    const cat = this.selectedCategory();
    const list = this.allCards().filter((card) => {
      if (q && !card.name.toLowerCase().includes(q)) return false;
      if (types.size > 0 && (!card.elementType || !types.has(card.elementType))) {
        return false;
      }
      if (cat && !card.type.startsWith(cat)) return false;
      return true;
    });

    const mode = this.sortMode();
    if (mode === 'num') return list;
    const byName = [...list].sort((a, b) => a.name.localeCompare(b.name, 'es'));
    return mode === 'asc' ? byName : byName.reverse();
  });

  /** Filtered cards chunked into fixed-size rows for the virtual viewport. */
  protected readonly rows = computed(() => {
    const list = this.filtered();
    const out: Card[][] = [];
    for (let i = 0; i < list.length; i += COLS) {
      out.push(list.slice(i, i + COLS));
    }
    return out;
  });

  protected readonly trackRow = (index: number): number => index;

  constructor() {
    this.cards
      .searchCards({ set: SET, page: 1, size: PAGE_SIZE })
      .pipe(
        expand((res) =>
          res.size > 0 && res.page * res.size < res.total
            ? this.cards.searchCards({ set: SET, page: res.page + 1, size: PAGE_SIZE })
            : EMPTY,
        ),
        reduce((acc, res) => acc.concat(res.content), [] as Card[]),
        takeUntilDestroyed(this.destroyRef),
      )
      .subscribe({
        next: (all) => {
          this.allCards.set([...all].sort((a, b) => cardNumber(a) - cardNumber(b)));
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
      if (selected) {
        next.add(type);
      } else {
        next.delete(type);
      }
      return next;
    });
  }

  protected toggleCategory(cat: Category): void {
    this.selectedCategory.update((curr) => (curr === cat ? null : cat));
  }

  protected toggleSort(): void {
    this.sortMode.update((mode) =>
      mode === 'asc' ? 'desc' : 'asc',
    );
  }

  protected readonly hasActiveFilters = computed(
    () =>
      this.query().trim().length > 0 ||
      this.selectedTypes().size > 0 ||
      this.selectedCategory() !== null,
  );

  protected clearFilters(): void {
    this.query.set('');
    this.selectedTypes.set(new Set());
    this.selectedCategory.set(null);
  }

  protected focus(card: Card): void {
    this.focused.set(card);
  }

  protected clearFocus(): void {
    this.focused.set(null);
  }
}

/** Numeric card number for ordering (falls back to the id suffix, e.g. xy1-12). */
function cardNumber(card: Card): number {
  return Number(card.cardNumber ?? card.id.split('-').pop()) || 0;
}
