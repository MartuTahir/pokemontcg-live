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

import { DeckService } from '../../../core/services/deck.service';
import { GameBridge } from '../../../core/services/game-bridge';
import { CardCatalog } from '../../../shared/components/card-catalog/card-catalog';
import { type Card } from '../../../shared/models/card.model';
import { DeckInvalidError, type DeckViolation } from '../../../shared/models/deck.model';
import { GbaBox } from '../../../shared/ui-gba/gba-box/gba-box';
import { GbaButton } from '../../../shared/ui-gba/gba-button/gba-button';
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

@Component({
  selector: 'app-deck-builder-overlay',
  imports: [CardCatalog, GbaBox, GbaButton, GbaModal],
  templateUrl: './deck-builder-overlay.html',
  styleUrl: './deck-builder-overlay.scss',
  changeDetection: ChangeDetectionStrategy.OnPush,
})
export class DeckBuilderOverlay {
  private readonly bridge = inject(GameBridge);
  private readonly deckService = inject(DeckService);
  private readonly destroyRef = inject(DestroyRef);

  private readonly stack = new UndoRedoStack();

  protected readonly _draft = signal<ReadonlyMap<string, DraftLine>>(new Map());
  protected readonly deckSize = DECK_SIZE;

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

  // Passed to CardCatalog as `canAddCard` input.
  protected readonly canAddCardFn = (card: Card): boolean => !this.atCopyLimit(card);

  constructor() {
    this.bridge.setDeckBuilderCloseOverride(() => this.onCloseRequest());
    this.destroyRef.onDestroy(() => this.bridge.setDeckBuilderCloseOverride(null));

    effect(() => {
      const id = this.bridge.deckBuilderId();
      if (id !== null && id !== untracked(this.deckId)) {
        this.loadDeck(id);
      }
    });
  }

  protected addCard(card: Card): void {
    if (this.total() >= this.deckSize) return;
    if (!canAddCopy(this.lines(), card)) return;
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
        error: () => undefined,
      });
  }

  private syncUndoRedo(): void {
    this.canUndo.set(this.stack.canUndo);
    this.canRedo.set(this.stack.canRedo);
  }
}
