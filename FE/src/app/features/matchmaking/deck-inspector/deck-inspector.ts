import {
  ChangeDetectionStrategy,
  Component,
  DestroyRef,
  computed,
  effect,
  inject,
  input,
  output,
  signal,
} from '@angular/core';
import { takeUntilDestroyed } from '@angular/core/rxjs-interop';

import { DeckService } from '../../../core/services/deck.service';
import type { Card } from '../../../shared/models/card.model';
import type { DeckDetail } from '../../../shared/models/deck.model';
import { CardCell } from '../../../shared/components/card-cell/card-cell';
import { CardDetail } from '../../../shared/components/card-detail/card-detail';
import { GbaButton } from '../../../shared/ui-gba/gba-button/gba-button';

/**
 * Inspector de mazo (FD-21).
 *
 * Carga el detalle completo del mazo (`GET /decks/{id}`) y muestra las
 * cartas en una grilla tipo inventario (`<app-card-cell>` en 4 columnas).
 * Click en una carta entra al detalle (`<app-card-detail>`) en una sub-vista
 * del mismo inspector, con un REGRESAR que vuelve a la grilla.
 *
 * Tres acciones en la grilla:
 *  - REGRESAR — vuelve a la lista de mazos sin cambios.
 *  - EDITAR   — el padre cierra matchmaking y abre el deck builder (FD-20).
 *  - SELECCIONAR — marca este mazo como elegido y vuelve a la lista.
 */
@Component({
  selector: 'app-deck-inspector',
  imports: [CardCell, CardDetail, GbaButton],
  templateUrl: './deck-inspector.html',
  styleUrl: './deck-inspector.scss',
  changeDetection: ChangeDetectionStrategy.OnPush,
})
export class DeckInspector {
  private readonly decks = inject(DeckService);
  private readonly destroyRef = inject(DestroyRef);

  readonly deckId = input.required<number>();
  readonly selectDeck = output<number>();
  readonly editDeck = output<number>();
  readonly back = output<void>();

  protected readonly detail = signal<DeckDetail | null>(null);
  protected readonly loading = signal(true);
  protected readonly error = signal(false);
  /** Carta en foco dentro del inspector (sub-vista detalle), o null en la grilla. */
  protected readonly focusedCard = signal<Card | null>(null);

  protected readonly totalCards = computed(() => {
    const lines = this.detail()?.lines ?? [];
    return lines.reduce((sum, line) => sum + line.quantity, 0);
  });

  constructor() {
    effect(() => {
      const id = this.deckId();
      this.loading.set(true);
      this.error.set(false);
      this.focusedCard.set(null);
      this.decks
        .get(id)
        .pipe(takeUntilDestroyed(this.destroyRef))
        .subscribe({
          next: (deck) => {
            this.detail.set(deck);
            this.loading.set(false);
          },
          error: () => {
            this.error.set(true);
            this.loading.set(false);
          },
        });
    });
  }

  protected onCellPressed(card: Card): void {
    this.focusedCard.set(card);
  }

  protected onCloseDetail(): void {
    this.focusedCard.set(null);
  }

  protected onSelect(): void {
    this.selectDeck.emit(this.deckId());
  }

  protected onEdit(): void {
    this.editDeck.emit(this.deckId());
  }

  protected onBack(): void {
    this.back.emit();
  }
}
