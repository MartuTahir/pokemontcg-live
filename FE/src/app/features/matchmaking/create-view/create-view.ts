import {
  ChangeDetectionStrategy,
  Component,
  DestroyRef,
  computed,
  inject,
  input,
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
 * Sub-vista CREATE/JOIN del overlay de matchmaking (FD-21, #229).
 *
 * Lista los mazos del jugador (`GET /decks`), marca los legales (60 cartas)
 * como seleccionables y los incompletos como bloqueados. Cuando ninguno
 * llega a 60, ofrece una salida narrativa al Centro Pokémon (deck builder).
 *
 * Reusa el mismo picker para los dos flujos: crear mesa nueva (sin
 * `joinMatchId`) o unirse a una existente (`joinMatchId` con el id de
 * la mesa). El título y el label del botón principal cambian según el
 * modo, y el output al confirmar es distinto: `requestCreate(deckId)`
 * para crear, `requestJoin({matchId, deckId})` para unirse.
 *
 * TODO(FD-20): cuando el deck builder consuma este mismo picker, extraer
 * un componente DeckPicker compartido y dejar a CreateView solo el wrapper
 * de modo crear.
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

  /** Id de la mesa a la que el jugador quiere unirse; null = modo crear mesa nueva. */
  readonly joinMatchId = input<number | null>(null);

  protected readonly isJoinMode = computed(() => this.joinMatchId() !== null);
  protected readonly title = computed(() =>
    this.isJoinMode() ? 'Elegí con qué mazo te sumás' : 'Elegí tu mazo',
  );
  protected readonly primaryLabel = computed(() =>
    this.isJoinMode() ? 'UNIRME' : 'CREAR MESA',
  );

  protected readonly legalDecks = computed(() =>
    this.allDecks().filter((deck) => deck.cardCount === LEGAL_DECK_SIZE),
  );
  protected readonly hasAnyLegal = computed(() => this.legalDecks().length > 0);

  readonly requestCreate = output<number>();
  readonly requestJoin = output<{ matchId: number; deckId: number }>();
  readonly requestDeckBuilder = output<number | null>();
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
    if (id === null || this.creating()) return;
    this.creating.set(true);
    const matchId = this.joinMatchId();
    if (matchId !== null) {
      this.requestJoin.emit({ matchId, deckId: id });
    } else {
      this.requestCreate.emit(id);
    }
  }

  protected onDeckBuilder(deckId: number | null = null): void {
    this.requestDeckBuilder.emit(deckId);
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
