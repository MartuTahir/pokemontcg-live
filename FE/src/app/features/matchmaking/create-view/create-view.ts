import {
  ChangeDetectionStrategy,
  Component,
  DestroyRef,
  computed,
  inject,
  output,
  signal,
} from '@angular/core';
import { takeUntilDestroyed } from '@angular/core/rxjs-interop';

import { DeckService } from '../../../core/services/deck.service';
import type { Deck } from '../../../shared/models/deck.model';
import { GbaButton } from '../../../shared/ui-gba/gba-button/gba-button';
import { DeckInspector } from '../deck-inspector/deck-inspector';

/** Un mazo legal según RF-04 tiene exactamente 60 cartas. */
const LEGAL_DECK_SIZE = 60;

/**
 * Sub-vista CREATE del overlay de matchmaking (FD-21, #229).
 *
 * Lista los mazos del jugador (`GET /decks`), marca los legales (60 cartas)
 * como seleccionables y los incompletos como bloqueados. Cuando ninguno
 * llega a 60, ofrece una salida narrativa al Centro Pokémon (deck builder).
 *
 * Smart container: maneja su propia carga y el estado de selección. Emite
 * `requestCreate(deckId)` cuando el jugador confirma; el padre encadena la
 * llamada al `MatchService.create()` y la transición a WAITING.
 */
@Component({
  selector: 'app-matchmaking-create-view',
  imports: [DeckInspector, GbaButton],
  templateUrl: './create-view.html',
  styleUrl: './create-view.scss',
  changeDetection: ChangeDetectionStrategy.OnPush,
})
export class CreateView {
  private readonly decks = inject(DeckService);
  private readonly destroyRef = inject(DestroyRef);

  protected readonly allDecks = signal<Deck[]>([]);
  protected readonly loading = signal(true);
  protected readonly error = signal(false);
  protected readonly selectedId = signal<number | null>(null);
  protected readonly creating = signal(false);
  /** Mazo bajo inspección o `null` cuando estamos en la lista. */
  protected readonly inspectingId = signal<number | null>(null);

  protected readonly legalDecks = computed(() =>
    this.allDecks().filter((deck) => deck.cardCount === LEGAL_DECK_SIZE),
  );
  protected readonly hasAnyLegal = computed(() => this.legalDecks().length > 0);

  readonly requestCreate = output<number>();
  readonly requestDeckBuilder = output<void>();
  readonly back = output<void>();

  constructor() {
    this.decks
      .list()
      .pipe(takeUntilDestroyed(this.destroyRef))
      .subscribe({
        next: (decks) => {
          this.allDecks.set(decks);
          this.loading.set(false);
          this.error.set(false);
        },
        error: () => {
          this.loading.set(false);
          this.error.set(true);
        },
      });
  }

  /** Marca el mazo como activo. Las filas bloqueadas no llegan acá. */
  protected onSelect(deck: Deck): void {
    if (this.isLegal(deck)) {
      this.selectedId.set(deck.id);
    }
  }

  protected isLegal(deck: Deck): boolean {
    return deck.cardCount === LEGAL_DECK_SIZE;
  }

  protected onConfirm(): void {
    const id = this.selectedId();
    if (id !== null && !this.creating()) {
      this.creating.set(true);
      this.requestCreate.emit(id);
    }
  }

  protected onDeckBuilder(): void {
    this.requestDeckBuilder.emit();
  }

  protected onBack(): void {
    this.back.emit();
  }

  /** Abre el inspector del mazo. El (click) del template frena la propagación. */
  protected onInspect(deckId: number): void {
    this.inspectingId.set(deckId);
  }

  /** REGRESAR del inspector: volvemos a la lista sin cambiar selección. */
  protected onInspectorBack(): void {
    this.inspectingId.set(null);
  }

  /**
   * SELECCIONAR del inspector: marcamos el mazo en la lista y volvemos
   * para que el jugador remate con CREAR MESA.
   */
  protected onInspectorSelect(deckId: number): void {
    this.selectedId.set(deckId);
    this.inspectingId.set(null);
  }
}
