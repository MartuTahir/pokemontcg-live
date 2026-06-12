import {
  ChangeDetectionStrategy,
  Component,
  DestroyRef,
  computed,
  inject,
  signal,
} from '@angular/core';
import { takeUntilDestroyed } from '@angular/core/rxjs-interop';
import { ActivatedRoute } from '@angular/router';
import { EMPTY, expand, reduce } from 'rxjs';

import { CardService } from '../../../../core/services/card.service';
import { DeckService } from '../../../../core/services/deck.service';
import type { Card } from '../../../../shared/models/card.model';
import {
  DeckInvalidError,
  type DeckViolation,
} from '../../../../shared/models/deck.model';
import { CardSearch } from '../../components/card-search/card-search';
import { DeckCounter } from '../../components/deck-counter/deck-counter';
import { DeckPanel } from '../../components/deck-panel/deck-panel';
import { ValidationPanel } from '../../components/validation-panel/validation-panel';
import {
  basicPokemonCount,
  overLimitNames,
  toDeckLines,
  totalCards,
  validateDraft,
  type DraftLine,
} from '../../domain/deck-draft';

/** Catalog set the builder works with. */
const SET = 'xy1';
/** BE clamps `size` to 1..100, so the full set is fetched page by page. */
const PAGE_SIZE = 100;

/**
 * Deck builder (#72): search the xy1 catalog, add/remove cards with live
 * counters and live RF-04 validation, and save only when the deck is legal.
 *
 * Validation runs in two layers: a local mirror of RF-04 (instant feedback on
 * every click — see `domain/deck-draft`) plus the backend as the single source
 * of truth (save returns 422 with violations; `/decks/{id}/validate` confirms
 * persisted decks). Server-reported rules the local mirror does not know are
 * merged into the panel.
 */
@Component({
  selector: 'app-deck-builder-page',
  imports: [CardSearch, DeckCounter, DeckPanel, ValidationPanel],
  templateUrl: './deck-builder-page.html',
  styleUrl: './deck-builder-page.scss',
  changeDetection: ChangeDetectionStrategy.OnPush,
})
export class DeckBuilderPage {
  private readonly cardService = inject(CardService);
  private readonly deckService = inject(DeckService);
  private readonly route = inject(ActivatedRoute);
  private readonly destroyRef = inject(DestroyRef);

  // --- catalog ------------------------------------------------------------
  protected readonly allCards = signal<Card[]>([]);
  protected readonly loading = signal(true);
  protected readonly error = signal(false);

  // --- draft ---------------------------------------------------------------
  protected readonly deckId = signal<number | null>(null);
  protected readonly name = signal('');
  private readonly draft = signal<ReadonlyMap<string, DraftLine>>(new Map());

  protected readonly lines = computed(() => [...this.draft().values()]);
  protected readonly quantities = computed(() => {
    const map = new Map<string, number>();
    for (const line of this.lines()) map.set(line.card.id, line.quantity);
    return map as ReadonlyMap<string, number>;
  });
  protected readonly total = computed(() => totalCards(this.lines()));
  protected readonly basics = computed(() => basicPokemonCount(this.lines()));
  protected readonly overLimit = computed(() => overLimitNames(this.lines()));

  // --- validation (RF-04, two layers) ---------------------------------------
  private readonly localViolations = computed(() => validateDraft(this.lines()));
  private readonly serverViolations = signal<DeckViolation[]>([]);

  /** Local violations first; server-only rules the mirror missed are appended. */
  protected readonly violations = computed(() => {
    const local = this.localViolations();
    const localRules = new Set(local.map((violation) => violation.rule));
    return [
      ...local,
      ...this.serverViolations().filter((violation) => !localRules.has(violation.rule)),
    ];
  });

  // --- save ------------------------------------------------------------------
  protected readonly saving = signal(false);
  protected readonly saved = signal(false);
  protected readonly saveError = signal(false);

  /** RF-04: saving is only possible on a legal draft with a name. */
  protected readonly canSave = computed(
    () =>
      this.localViolations().length === 0 &&
      this.name().trim() !== '' &&
      !this.saving(),
  );

  constructor() {
    this.loadCatalog();

    const id = Number(this.route.snapshot.paramMap.get('id'));
    if (Number.isInteger(id) && id > 0) {
      this.loadDeck(id);
    }
  }

  protected addCard(card: Card): void {
    this.mutateLine(card, +1);
  }

  protected removeCard(card: Card): void {
    this.mutateLine(card, -1);
  }

  protected onNameInput(event: Event): void {
    this.name.set((event.target as HTMLInputElement).value);
    this.saved.set(false);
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
      id === null ? this.deckService.create(payload) : this.deckService.update(id, payload);

    request$.pipe(takeUntilDestroyed(this.destroyRef)).subscribe({
      next: (detail) => {
        this.deckId.set(detail.id);
        this.saving.set(false);
        this.saved.set(true);
        this.confirmWithServer(detail.id);
      },
      error: (err: unknown) => {
        this.saving.set(false);
        if (err instanceof DeckInvalidError) {
          // Authoritative RF-04 verdict: surface the backend's violations.
          this.serverViolations.set(err.violations);
        } else {
          this.saveError.set(true);
        }
      },
    });
  }

  /** Dry-run confirmation against the persisted deck (#69 endpoint). */
  private confirmWithServer(id: number): void {
    this.deckService
      .validate(id)
      .pipe(takeUntilDestroyed(this.destroyRef))
      .subscribe({
        next: (result) => this.serverViolations.set(result.violations),
        // Confirmation is best-effort: a failed dry-run never blocks the UX.
        error: () => undefined,
      });
  }

  private mutateLine(card: Card, delta: number): void {
    const next = new Map(this.draft());
    const current = next.get(card.id)?.quantity ?? 0;
    const quantity = current + delta;
    if (quantity <= 0) {
      next.delete(card.id);
    } else {
      next.set(card.id, { card, quantity });
    }
    this.draft.set(next);
    // The draft changed: previous server verdict and saved flag no longer apply.
    this.serverViolations.set([]);
    this.saved.set(false);
  }

  private loadDeck(id: number): void {
    this.deckService
      .get(id)
      .pipe(takeUntilDestroyed(this.destroyRef))
      .subscribe({
        next: (detail) => {
          this.deckId.set(detail.id);
          this.name.set(detail.name);
          const map = new Map<string, DraftLine>();
          for (const line of detail.lines) {
            map.set(line.card.id, { card: line.card, quantity: line.quantity });
          }
          this.draft.set(map);
        },
        error: () => this.error.set(true),
      });
  }

  private loadCatalog(): void {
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
