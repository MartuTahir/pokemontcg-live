import { ScrollingModule } from '@angular/cdk/scrolling';
import {
  ChangeDetectionStrategy,
  Component,
  DestroyRef,
  ElementRef,
  HostListener,
  computed,
  effect,
  inject,
  signal,
  viewChild,
} from '@angular/core';
import { takeUntilDestroyed } from '@angular/core/rxjs-interop';
import { EMPTY, expand, reduce } from 'rxjs';

import { CardService } from '../../../core/services/card.service';
import { DeckService } from '../../../core/services/deck.service';
import { GameBridge } from '../../../core/services/game-bridge';
import { CardCell } from '../../../shared/components/card-cell/card-cell';
import type { Card } from '../../../shared/models/card.model';
import { DeckInvalidError, type DeckViolation } from '../../../shared/models/deck.model';
import { GbaBox } from '../../../shared/ui-gba/gba-box/gba-box';
import { GbaButton } from '../../../shared/ui-gba/gba-button/gba-button';
import { GbaModal } from '../../../shared/ui-gba/gba-modal/gba-modal';
import { GbaTabs } from '../../../shared/ui-gba/gba-tabs/gba-tabs';
import { AddCardCommand, RemoveCardCommand, UndoRedoStack } from '../domain/deck-commands';
import {
  DECK_SIZE,
  overLimitNames,
  toDeckLines,
  totalCards,
  validateDraft,
  type DraftLine,
} from '../domain/deck-draft';

const SET = 'xy1';
const PAGE_SIZE = 100;
// Catálogo en grilla de 3 columnas. El alto de cada fila se calcula según el
// ancho real del viewport (updateRowHeight) para que la carta entre completa
// (proporción 5:7, sin recorte) y no sobre espacio entre la última fila y la
// barra de scroll, en cualquier tamaño de ventana.
const COLS = 3;
const CARD_GAP_PX = 12; // gap entre celdas (var(--space-3))
const ROW_PAD_X_PX = 4; // padding horizontal de la fila (var(--space-1))
const CARD_PAD_PX = 8; // padding interno del card-cell (var(--space-2))
const NAME_BLOCK_PX = 28; // alto del nombre (2 líneas) + gap arte-nombre
const MIN_ROW_PX = 160;

@Component({
  selector: 'app-deck-builder-overlay',
  imports: [ScrollingModule, CardCell, GbaBox, GbaButton, GbaModal, GbaTabs],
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

  // Alto de fila dinámico (recalculado según el ancho real del viewport).
  protected readonly rowHeight = signal(MIN_ROW_PX);
  private readonly viewportEl = viewChild<ElementRef<HTMLElement>>('viewportEl');
  private resizeObserver?: ResizeObserver;

  // catálogo
  protected readonly loading = signal(true);
  protected readonly error = signal(false);
  private readonly allCards = signal<readonly Card[]>([]);

  // filtro de búsqueda
  protected readonly query = signal('');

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

  // pestañas (mismo patrón que pokedex-overlay)
  protected readonly activeTab = signal<'catalog' | 'deck'>('catalog');

  protected readonly tabs = computed(() => [
    { id: 'catalog', label: 'Catálogo' },
    { id: 'deck', label: `Mi mazo · ${this.total()}/${this.deckSize}` },
  ]);

  protected selectTab(id: string): void {
    if (id === 'catalog' || id === 'deck') {
      this.activeTab.set(id);
    }
  }

  // virtual scroll — misma técnica que Pokédex storage tab (FD-19)
  protected readonly filtered = computed(() => {
    const q = this.query().trim().toLowerCase();
    return this.allCards().filter(
      (card) => q === '' || card.name.toLowerCase().includes(q),
    );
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

    // Mide el ancho real del viewport y recalcula el alto de fila (se re-ejecuta
    // cuando el viewport aparece/desaparece al cambiar de pestaña o filtrar).
    effect(() => {
      const el = this.viewportEl()?.nativeElement;
      this.resizeObserver?.disconnect();
      if (!el) return;
      this.updateRowHeight(el);
      this.resizeObserver = new ResizeObserver(() => this.updateRowHeight(el));
      this.resizeObserver.observe(el);
    });

    this.destroyRef.onDestroy(() => this.resizeObserver?.disconnect());
  }

  private updateRowHeight(viewport: HTMLElement): void {
    const width = viewport.clientWidth;
    if (width <= 0) return;
    const inner = width - 2 * ROW_PAD_X_PX;
    const cellWidth = (inner - (COLS - 1) * CARD_GAP_PX) / COLS;
    const artWidth = cellWidth - 2 * CARD_PAD_PX;
    const artHeight = (artWidth * 7) / 5; // proporción de carta 5:7
    this.rowHeight.set(
      Math.max(MIN_ROW_PX, Math.round(artHeight + NAME_BLOCK_PX + 2 * CARD_PAD_PX)),
    );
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
    this.stack.execute(new AddCardCommand(this._draft, card));
    this.syncUndoRedo();
    this.serverViolations.set([]);
    this.saved.set(false);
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
