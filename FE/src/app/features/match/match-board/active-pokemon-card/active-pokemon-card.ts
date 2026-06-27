import {
  ChangeDetectionStrategy,
  Component,
  input,
  output,
} from '@angular/core';

import type { PokemonSlotView } from '../board.models';
import { PokemonSlot } from '../pokemon-slot/pokemon-slot';

/**
 * Envuelve `<app-pokemon-slot>` para la carta activa y emite `slotClicked`
 * cuando el jugador toca la carta. El modal de ataques lo abre el MatchBoard
 * al nivel raíz (fuera del `overflow:hidden` del board) para evitar que el
 * overlay de `gba-modal` quede recortado por el contexto de apilamiento.
 */
@Component({
  selector: 'app-active-pokemon-card',
  imports: [PokemonSlot],
  templateUrl: './active-pokemon-card.html',
  styleUrl: './active-pokemon-card.scss',
  changeDetection: ChangeDetectionStrategy.OnPush,
})
export class ActivePokemonCard {
  readonly slot = input<PokemonSlotView | null>(null);
  readonly ariaLabel = input.required<string>();

  readonly slotClicked = output<void>();

  protected openModal(): void {
    if (!this.slot()) return;
    this.slotClicked.emit();
  }

  protected onSlotClick(event: Event): void {
    event.stopPropagation();
    this.openModal();
  }
}
