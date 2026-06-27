import { ChangeDetectionStrategy, Component, computed, input, output, signal } from '@angular/core';

import type { ElementType } from '../../../../shared/models/card.model';
import { GbaEnergyIcon } from '../../../../shared/ui-gba/gba-energy-icon/gba-energy-icon';
import { GbaSlotEmpty } from '../../../../shared/ui-gba/gba-slot-empty/gba-slot-empty';
import type { CardView, PokemonSlotView } from '../board.models';
import { normalizeElementType } from '../player-hand/hand-card/hand-card';

/**
 * MB-04b (#335) — Slot del tablero con Pokémon o placeholder.
 *
 * Envuelve el dualismo "slot vacío / slot ocupado": si `slot()` es null
 * delega al `<gba-slot-empty>` reutilizable; si tiene valor renderiza el
 * arte de la carta (con fallback al ícono de tipo + nombre si la imagen
 * falla o está vacía) y los íconos de energías adheridas.
 *
 * El componente NO gestiona HP, condiciones ni highlights de target — esos
 * los manejan la HP bar y el status stack del tablero padre.
 */
@Component({
  selector: 'app-pokemon-slot',
  imports: [GbaSlotEmpty, GbaEnergyIcon],
  templateUrl: './pokemon-slot.html',
  styleUrl: './pokemon-slot.scss',
  changeDetection: ChangeDetectionStrategy.OnPush,
})
export class PokemonSlot {
  readonly slot = input<PokemonSlotView | null>(null);
  readonly ariaLabel = input.required<string>();

  readonly previewRequested = output<CardView>();

  private readonly imageFailed = signal(false);

  protected readonly showImage = computed<boolean>(
    () => !!this.slot()?.card.imageUrl && !this.imageFailed(),
  );

  protected readonly elementType = computed<ElementType | null>(() => {
    const s = this.slot();
    return s ? normalizeElementType(s.card.elementType) : null;
  });

  protected normalizeEnergyType(raw: string): ElementType {
    return normalizeElementType(raw);
  }

  protected onImageError(): void {
    this.imageFailed.set(true);
  }

  protected onCardClick(event: Event): void {
    const s = this.slot();
    if (!s) return;
    event.stopPropagation();
    this.previewRequested.emit(s.card);
  }
}
