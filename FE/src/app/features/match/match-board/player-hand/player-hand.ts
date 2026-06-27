import {
  CdkDrag,
  CdkDragDrop,
  CdkDragPlaceholder,
  CdkDragPreview,
  CdkDropList,
} from '@angular/cdk/drag-drop';
import {
  ChangeDetectionStrategy,
  Component,
  computed,
  inject,
  input,
  output,
  signal,
} from '@angular/core';

import type { CardView } from '../board.models';
import { isSlotId, type SlotId } from '../target-slot';
import { HandCard } from './hand-card/hand-card';
import { PointerCoarseDetector } from './pointer-coarse-detector';

/**
 * MB-03 — Mano del jugador.
 *
 * Render de las cartas reales (consumiendo el `myHand$` del facade desde el
 * `MatchBoard`) + dos modos de interacción:
 *
 * - **Desktop**: cada `<app-hand-card>` es un `cdkDrag`; la fila es un
 *   `cdkDropList` que comparte un `cdkDropListGroup` con cada slot del
 *   tablero (declarado en el host `<app-match-board>`). El drop sobre un
 *   slot emite `cardDroppedOnSlot` con la carta + el `SlotId`.
 * - **Mobile / puntero coarse**: 1er tap selecciona (emite `cardSelected`
 *   para que el tablero abra el preview); 2do tap fuera de la mano sobre un
 *   target la consume — esa parte la dispara el `MatchBoard` mediante
 *   `slotTapped()`. Tap fuera deselecciona desde el host.
 *
 * Nota de seguridad: la mano es solo la del jugador (`myHand$`). La mano
 * del rival no se renderiza nunca — el wire solo expone su conteo (#307).
 */
@Component({
  selector: 'app-player-hand',
  imports: [CdkDropList, CdkDrag, CdkDragPreview, CdkDragPlaceholder, HandCard],
  templateUrl: './player-hand.html',
  styleUrl: './player-hand.scss',
  changeDetection: ChangeDetectionStrategy.OnPush,
  host: {
    class: 'player-hand',
    'data-testid': 'player-hand',
    '[attr.data-pointer-mode]': 'pointerMode()',
  },
})
export class PlayerHand {
  /** Cartas de la mano. El parent las pasa ya como `CardView[]` (facade). */
  readonly hand = input<readonly CardView[]>([]);

  /**
   * Inhibe drag y tap-to-select. Lo set el parent cuando no es mi turno o
   * cuando ya hay una acción en vuelo (`PlayerActionService.pending`).
   */
  readonly disabled = input(false);

  /** Emite la carta tocada en modo tap (1er tap) o clickeada en desktop. */
  readonly cardSelected = output<CardView>();

  /**
   * Drop desktop: una carta cayó sobre un slot válido del tablero. El parent
   * resuelve el comando (PLACE_BASIC / ATTACH_ENERGY / PLAY_TRAINER) según
   * `card.kind` y `slot`.
   */
  readonly cardDroppedOnSlot = output<HandDropEvent>();

  /** Emite cuando el usuario empieza a arrastrar una carta (para highlight de slots). */
  readonly cardDragStarted = output<CardView>();

  /** Emite cuando el drag termina (drop o cancelación) para apagar los highlights. */
  readonly cardDragEnded = output<void>();

  /** Emite cuando el cursor entra sobre una carta (desktop). Activa highlights de targets. */
  readonly cardHovered = output<CardView>();

  /** Emite cuando el cursor sale de la carta o la mano pierde foco. Apaga los highlights. */
  readonly cardHoverEnded = output<void>();

  /**
   * Tap móvil: 2do tap sobre un slot válido. El parent resuelve el comando.
   * NO lo emite `PlayerHand` por sí mismo — el host (`MatchBoard`) llama a
   * `slotTapped()` con el slot tocado.
   */
  readonly cardTappedOnSlot = output<HandDropEvent>();

  private readonly _selectedCardId = signal<string | null>(null);
  /** Id de la carta seleccionada en modo tap, o `null` si nada está seleccionado. */
  readonly selectedCardId = this._selectedCardId.asReadonly();

  private readonly coarse = inject(PointerCoarseDetector);
  protected readonly pointerMode = computed<'coarse' | 'fine'>(() =>
    this.coarse.isCoarse() ? 'coarse' : 'fine',
  );

  protected isSelected(card: CardView): boolean {
    return this._selectedCardId() === card.id;
  }

  /**
   * Click/tap sobre una carta. En desktop simplemente emite `cardSelected`
   * para que el host abra el preview. En modo coarse, además marca esa
   * carta como seleccionada para el siguiente tap sobre un slot.
   */
  protected onCardTapped(card: CardView): void {
    if (this.disabled()) return;
    if (this.pointerMode() === 'coarse') {
      this._selectedCardId.set(card.id);
    }
    this.cardSelected.emit(card);
  }

  /**
   * Drop del CDK. Toma el `data-slot` del elemento contenedor del drop para
   * derivar el `SlotId` (los slots viven en el `<app-match-board>` y exponen
   * el id en `data-slot`).
   */
  protected onDrop(event: CdkDragDrop<unknown>): void {
    if (this.disabled()) return;
    if (event.previousContainer === event.container) return;

    const card = event.item.data as CardView | undefined;
    if (!card) return;

    const slot = resolveSlotIdFromDrop(event);
    if (slot === null) return;

    this.cardDroppedOnSlot.emit({ card, slot });
  }

  /**
   * Lo llama el host cuando el usuario tappea un slot del tablero con una
   * carta ya seleccionada. Si no hay nada seleccionado, no-op.
   */
  slotTapped(slot: SlotId): void {
    if (this.disabled()) return;
    const selectedId = this._selectedCardId();
    if (selectedId === null) return;
    const card = this.hand().find((c) => c.id === selectedId);
    if (!card) return;
    this._selectedCardId.set(null);
    this.cardTappedOnSlot.emit({ card, slot });
  }

  protected onDragStarted(card: CardView): void {
    this.cardDragStarted.emit(card);
  }

  protected onDragEnded(): void {
    this.cardDragEnded.emit();
  }

  protected onCardHovered(card: CardView): void {
    if (this.disabled() || this.pointerMode() === 'coarse') return;
    this.cardHovered.emit(card);
  }

  protected onCardHoverEnded(): void {
    this.cardHoverEnded.emit();
  }

  /** Lo llama el host cuando el tap se da fuera de cualquier slot/carta. */
  clearSelection(): void {
    this._selectedCardId.set(null);
  }
}

export interface HandDropEvent {
  readonly card: CardView;
  readonly slot: SlotId;
}

/**
 * Lee el `data-slot` del elemento DOM del `cdkDropList` destino (los slots
 * del tablero lo declaran). Devuelve `null` si no hay un slot válido.
 */
function resolveSlotIdFromDrop(event: CdkDragDrop<unknown>): SlotId | null {
  const containerEl = event.container.element.nativeElement;
  const slot = containerEl.dataset['slot'];
  return slot && isSlotId(slot) ? slot : null;
}

