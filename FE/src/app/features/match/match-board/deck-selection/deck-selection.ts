import {
  ChangeDetectionStrategy,
  Component,
  computed,
  input,
  output,
  signal,
} from '@angular/core';

import { GbaButton } from '../../../../shared/ui-gba/gba-button/gba-button';
import { GbaModal } from '../../../../shared/ui-gba/gba-modal/gba-modal';
import type { CardView } from '../board.models';
import { HandCard } from '../player-hand/hand-card/hand-card';

@Component({
  selector: 'app-deck-selection',
  imports: [GbaModal, GbaButton, HandCard],
  templateUrl: './deck-selection.html',
  styleUrl: './deck-selection.scss',
  changeDetection: ChangeDetectionStrategy.OnPush,
})
export class DeckSelection {
  readonly open          = input<boolean>(false);
  readonly cards         = input<readonly CardView[]>([]);
  readonly trainerCardId = input<string>('');
  readonly maxSelect     = input<number>(1);

  readonly closed    = output<void>();
  readonly confirmed = output<readonly string[]>();

  protected readonly selectedIndices = signal<number[]>([]);

  protected readonly title = computed(() => {
    const id = this.trainerCardId();
    if (id === 'xy1-118') return '¡Great Ball! Elegí un Pokémon';
    if (id === 'xy1-123') return '¡Professor\'s Letter! Elegí hasta 2 Energías Básicas';
    return 'Elegí una carta del mazo';
  });

  protected readonly showConfirmButton = computed(() => this.maxSelect() > 1);

  protected readonly confirmEnabled = computed(
    () => this.selectedIndices().length >= this.maxSelect(),
  );

  protected isSelected(index: number): boolean {
    return this.selectedIndices().includes(index);
  }

  protected isDisabled(index: number): boolean {
    return this.selectedIndices().length >= this.maxSelect() && !this.isSelected(index);
  }

  protected onCardClick(card: CardView, index: number): void {
    const indices = this.selectedIndices();
    if (indices.includes(index)) {
      this.selectedIndices.set(indices.filter((i) => i !== index));
      return;
    }
    if (indices.length >= this.maxSelect()) return;
    const next = [...indices, index];
    this.selectedIndices.set(next);
    if (this.maxSelect() === 1) {
      this.emitByIndices(next);
    }
  }

  protected onConfirm(): void {
    const indices = this.selectedIndices();
    if (indices.length < this.maxSelect()) return;
    this.emitByIndices(indices);
  }

  protected onClose(): void {
    this.selectedIndices.set([]);
    this.closed.emit();
  }

  private emitByIndices(indices: number[]): void {
    const cards = this.cards();
    const ids = indices.map((i) => cards[i].id);
    this.selectedIndices.set([]);
    this.confirmed.emit(ids);
  }
}
