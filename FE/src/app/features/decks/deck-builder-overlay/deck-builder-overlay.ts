import { ScrollingModule } from '@angular/cdk/scrolling';
import {
  ChangeDetectionStrategy,
  Component,
  DestroyRef,
  effect,
  HostListener,
  computed,
  inject,
  signal,
  untracked,
} from '@angular/core';
import { takeUntilDestroyed } from '@angular/core/rxjs-interop';
import { EMPTY, expand, reduce } from 'rxjs';

import { CardService } from '../../../core/services/card.service';
import { DeckService } from '../../../core/services/deck.service';
import { GameBridge } from '../../../core/services/game-bridge';
import { CardCell } from '../../../shared/components/card-cell/card-cell';
import { CardDetail } from '../../../shared/components/card-detail/card-detail';
import { type Card, ELEMENT_TYPES, type ElementType } from '../../../shared/models/card.model';
import { DeckInvalidError, type DeckViolation } from '../../../shared/models/deck.model';
import { GbaBox } from '../../../shared/ui-gba/gba-box/gba-box';
import { GbaButton } from '../../../shared/ui-gba/gba-button/gba-button';
import { GbaChip } from '../../../shared/ui-gba/gba-chip/gba-chip';
import { GbaEnergyIcon } from '../../../shared/ui-gba/gba-energy-icon/gba-energy-icon';
import { GbaModal } from '../../../shared/ui-gba/gba-modal/gba-modal';
import { AddCardCommand, RemoveCardCommand, UndoRedoStack } from '../domain/deck-commands';
import {
  canAddCopy,
  DECK_SIZE,
  overLimitNames,
  toDeckLines,
  totalCards,
  validateDraft,
  type DraftLine,
} from '../domain/deck-draft';

const SET = 'xy1';
const PAGE_SIZE = 100;

function cardNumber(card: { cardNumber?: string; id: string }): number {
  const raw = card.cardNumber ?? card.id.split('-').pop();
  return Number(raw) || 0;
}
// Catálogo en grilla de 2 columnas dentro del panel izquierdo (~67% del modal).
// Con 2 cols en ~344px (pre-scale), cada carta tiene ~148px de ancho → arte 207px →
// ROW_HEIGHT_PX 255 es el mismo orden que el builder original a ancho completo.
const COLS = 2;
const ROW_HEIGHT_PX = 255;

type Category = 'POKEMON' | 'ENTRENADOR' | 'ENERGIA';

@Component({
  selector: 'app-deck-builder-overlay',
  imports: [ScrollingModule, CardCell, CardDetail, GbaBox, GbaButton, GbaChip, GbaEnergyIcon, GbaModal],
  templateUrl: './deck-builder-overlay.html',
  styleUrl: './deck-builder-overlay.scss',
  changeDetection: ChangeDetectionStrategy.OnPush,
})
export class DeckBuilderOverlay {
  private readonly bridge = inject(GameBridge);
  private readonly cardService = inject(CardService);
  private readonly deckService = inject(DeckService);
  private readonly destroyRef = inject(DestroyRef);

  private readonly stack = new UndoRedoStack();

  protected readonly _draft = signal<ReadonlyMap<string, DraftLine>>(new Map());
  protected readonly deckSize = DECK_SIZE;
  protected readonly rowHeight = ROW_HEIGHT_PX;

  // catálogo
  protected readonly loading = signal(true);
  protected readonly error = signal(false);
  private readonly allCards = signal<readonly Card[]>([]);

  // filtros (misma lógica que PokedexStorageTab)
  protected readonly elementTypes = ELEMENT_TYPES;
  protected readonly categories: readonly { id: Category; label: string }[] = [
    { id: 'POKEMON', label: 'Pokémon' },
    { id: 'ENTRENADOR', label: 'Entrenador' },
    { id: 'ENERGIA', label: 'Energía' },
  ];
  protected readonly query = signal('');
  protected readonly selectedTypes = signal<ReadonlySet<ElementType>>(new Set());
  protected readonly selectedCategory = signal<Category | null>(null);
  protected readonly sortMode = signal<'num' | 'asc' | 'desc'>('num');

  // draft
  protected readonly deckId = signal<number | null>(null);
  protected readonly name = signal('');

  protected readonly lines = computed(() => [...this._draft().values()]);
  protected readonly quantities = computed(() => {
    const map = new Map<string, number>();
    for (const line of this.lines()) map.set(line.card.id, line.quantity);
    return map as ReadonlyMap<string, number>;
  });
  protected readonly total = computed(() => totalCards(this.lines()));
  protected readonly overLimit = computed(() => overLimitNames(this.lines()));

  // validación (RF-04)
  private readonly localViolations = computed(() => validateDraft(this.lines()));
  private readonly serverViolations = signal<DeckViolation[]>([]);
  protected readonly violations = computed(() => {
    const local = this.localViolations();
    const localRules = new Set(local.map((v) => v.rule));
    return [
      ...local,
      ...this.serverViolations().filter((v) => !localRules.has(v.rule)),
    ];
  });

  protected readonly nameMissing = computed(() => this.name().trim() === '');

  // guardar
  protected readonly saving = signal(false);
  protected readonly saved = signal(false);
  protected readonly saveError = signal(false);
  protected readonly canSave = computed(
    () =>
      this.localViolations().length === 0 &&
      this.name().trim() !== '' &&
      !this.saving(),
  );

  // undo/redo (signals para que el template los detecte)
  protected readonly canUndo = signal(false);
  protected readonly canRedo = signal(false);

  // confirmación al cerrar con cambios sin guardar
  protected readonly confirmingClose = signal(false);

  // carta enfocada para previsualización (click → detalle, no agrega directo)
  protected readonly focusedCard = signal<Card | null>(null);

  protected readonly hasActiveFilters = computed(
    () =>
      this.query().trim().length > 0 ||
      this.selectedTypes().size > 0 ||
      this.selectedCategory() !== null,
  );

  // virtual scroll — misma lógica de filtrado que PokedexStorageTab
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
    const out: Card[][] = [];
    for (let i = 0; i < list.length; i += COLS) {
      out.push(list.slice(i, i + COLS));
    }
    return out;
  });

  protected readonly trackRow = (index: number): number => index;

  constructor() {
    this.loadCatalog();

    effect(() => {
      const id = this.bridge.deckBuilderId();
      if (id !== null && id !== untracked(this.deckId)) {
        this.loadDeck(id);
      }
    });
  }

  protected focusCard(card: Card): void {
    this.focusedCard.set(card);
  }

  protected clearFocus(): void {
    this.focusedCard.set(null);
  }

  protected toggleType(type: ElementType, selected: boolean): void {
    this.selectedTypes.update((set) => {
      const next = new Set(set);
      if (selected) next.add(type);
      else next.delete(type);
      return next;
    });
  }

  protected toggleCategory(cat: Category): void {
    this.selectedCategory.update((curr) => (curr === cat ? null : cat));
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
  }

  @HostListener('document:keydown.control.z', ['$event'])
  onUndoKey(event: Event): void {
    event.preventDefault();
    this.undo();
  }

  @HostListener('document:keydown.control.y', ['$event'])
  onRedoKey(event: Event): void {
    event.preventDefault();
    this.redo();
  }

  protected addCard(card: Card): void {
    if (this.total() >= this.deckSize) {
      return;
    }
    if (!canAddCopy(this.lines(), card)) {
      return;
    }
    this.stack.execute(new AddCardCommand(this._draft, card));
    this.syncUndoRedo();
    this.serverViolations.set([]);
    this.saved.set(false);
  }

  protected atCopyLimit(card: Card): boolean {
    return !canAddCopy(this.lines(), card);
  }

  protected atDeckLimit(): boolean {
    return this.total() >= this.deckSize;
  }

  protected removeCard(card: Card): void {
    this.stack.execute(new RemoveCardCommand(this._draft, card));
    this.syncUndoRedo();
    this.serverViolations.set([]);
    this.saved.set(false);
  }

  protected undo(): void {
    this.stack.undo();
    this.syncUndoRedo();
  }

  protected redo(): void {
    this.stack.redo();
    this.syncUndoRedo();
  }

  protected onNameInput(event: Event): void {
    this.name.set((event.target as HTMLInputElement).value);
    this.saved.set(false);
  }

  protected onCloseRequest(): void {
    const hasPendingChanges =
      !this.saved() && (this.lines().length > 0 || this.name().trim() !== '');
    if (hasPendingChanges) {
      this.confirmingClose.set(true);
    } else {
      this.bridge.closeDeckBuilder();
    }
  }

  protected forceClose(): void {
    this.bridge.closeDeckBuilder();
  }

  protected save(): void {
    if (!this.canSave()) return;
    this.saving.set(true);
    this.saved.set(false);
    this.saveError.set(false);
    this.serverViolations.set([]);

    const payload = { name: this.name().trim(), lines: toDeckLines(this.lines()) };
    const id = this.deckId();
    const request$ =
      id === null
        ? this.deckService.create(payload)
        : this.deckService.update(id, payload);

    request$.pipe(takeUntilDestroyed(this.destroyRef)).subscribe({
      next: (detail) => {
        this.deckId.set(detail.id);
        this.saving.set(false);
        this.saved.set(true);
        this.stack.reset();
        this.syncUndoRedo();
        if (id !== null) {
          this.bridge.closeDeckBuilder();
          this.bridge.openPokedex('decks');
          return;
        }
        this.confirmWithServer(detail.id);
      },
      error: (err: unknown) => {
        this.saving.set(false);
        if (err instanceof DeckInvalidError) {
          this.serverViolations.set(err.violations);
        } else {
          this.saveError.set(true);
        }
      },
    });
  }

  private confirmWithServer(id: number): void {
    this.deckService
      .validate(id)
      .pipe(takeUntilDestroyed(this.destroyRef))
      .subscribe({
        next: (result) => this.serverViolations.set(result.violations),
        error: () => undefined,
      });
  }

  private loadDeck(id: number): void {
    this.deckService
      .get(id)
      .pipe(takeUntilDestroyed(this.destroyRef))
      .subscribe({
        next: (detail) => {
          const draft = new Map<string, DraftLine>();
          for (const line of detail.lines) {
            draft.set(line.card.id, { card: line.card, quantity: line.quantity });
          }
          this.deckId.set(detail.id);
          this.name.set(detail.name);
          this._draft.set(draft);
          this.stack.reset();
          this.syncUndoRedo();
          this.serverViolations.set([]);
        },
        error: () => this.error.set(true),
      });
  }

  private syncUndoRedo(): void {
    this.canUndo.set(this.stack.canUndo);
    this.canRedo.set(this.stack.canRedo);
  }

  private loadCatalog(): void {
    this.loading.set(true);
    this.error.set(false);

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
}
