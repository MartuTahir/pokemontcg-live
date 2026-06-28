import { CdkVirtualScrollViewport, ScrollingModule } from '@angular/cdk/scrolling';
import {
  ChangeDetectionStrategy,
  Component,
  DestroyRef,
  ElementRef,
  ViewChild,
  afterNextRender,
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
const DESKTOP_MIN_WIDTH = 1024;

// En desktop las cartas son más anchas (cols=3) y su alto natural supera los
// 204px del itemSize base, solapándose con la fila siguiente. En vez de un
// número fijo (que deja hueco o solapa según el ancho del panel), calculamos
// el itemSize desde el ancho real del catálogo. Constantes de layout (px),
// derivadas del SCSS de la fila y de card-cell:
const ROW_PAD_H_PX = 12; // .card-catalog__row padding horizontal (space-3)
const COL_GAP_PX = 12; // .card-catalog__row gap entre columnas (space-3)
const CELL_PAD_PX = 8; // .card-cell padding (space-2)
const ART_ASPECT = 7 / 5; // .card-cell__art aspect-ratio 5/7 (alto = ancho·7/5)
// Cromo vertical de la carta: padding (8+8) + gap (4) + bordes (~4) + nombre 2
// líneas (~24).
const CARD_CHROME_V_PX = 48;
const DESKTOP_ROW_GAP_PX = 10; // separación vertical deseada entre filas
const DESKTOP_ROW_FALLBACK_PX = 240; // hasta tener la medición del ancho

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
  private readonly hostEl = inject<ElementRef<HTMLElement>>(ElementRef);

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
  // 204 en tablet/mobile (sin cambios). En desktop (≥1024px) el itemSize se
  // calcula desde el ancho medido del catálogo para ajustar la fila al alto
  // real de la carta (sin hueco ni solape).
  private readonly isDesktop = signal(
    typeof window !== 'undefined' &&
      window.matchMedia(`(min-width: ${DESKTOP_MIN_WIDTH}px)`).matches,
  );
  // Ancho medido del catálogo (layout px, sin escala del modal). 0 = sin medir.
  private readonly catalogWidth = signal(0);
  protected readonly rowHeight = computed(() => {
    if (!this.isDesktop()) return ROW_HEIGHT_PX;
    const width = this.catalogWidth();
    if (width <= 0) return DESKTOP_ROW_FALLBACK_PX;
    const cols = this.cols();
    const cellWidth = (width - 2 * ROW_PAD_H_PX - (cols - 1) * COL_GAP_PX) / cols;
    const artWidth = cellWidth - 2 * CELL_PAD_PX;
    const cardHeight = artWidth * ART_ASPECT + CARD_CHROME_V_PX;
    return Math.ceil(cardHeight + DESKTOP_ROW_GAP_PX);
  });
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
    // Mantener rowHeight sincronizado al cruzar el breakpoint de desktop.
    if (typeof window !== 'undefined') {
      const mql = window.matchMedia(`(min-width: ${DESKTOP_MIN_WIDTH}px)`);
      const onChange = (e: MediaQueryListEvent) => this.isDesktop.set(e.matches);
      mql.addEventListener('change', onChange);
      this.destroyRef.onDestroy(() => mql.removeEventListener('change', onChange));
    }

    // Medir el ancho real del catálogo para calcular el itemSize de desktop.
    // clientWidth es layout px (no se ve afectado por el scale del modal).
    afterNextRender(() => {
      const el = this.hostEl.nativeElement;
      if (typeof ResizeObserver === 'undefined') {
        this.catalogWidth.set(el.clientWidth);
        return;
      }
      const ro = new ResizeObserver(() => this.catalogWidth.set(el.clientWidth));
      ro.observe(el);
      this.catalogWidth.set(el.clientWidth);
      this.destroyRef.onDestroy(() => ro.disconnect());
    });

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
