import {
  ChangeDetectionStrategy,
  Component,
  computed,
  effect,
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

  protected readonly selectedIds = signal<string[]>([]);

  constructor() {
    // Bug 4: limpiar selección cuando el modal se cierra desde afuera (p.ej. Escape en MatchBoard).
    effect(() => {
      if (!this.open()) this.selectedIds.set([]);
    });
  }

  protected readonly title = computed(() => {
    const id = this.trainerCardId();
    if (id === 'xy1-118') return '¡Great Ball! Elegí un Pokémon';
    if (id === 'xy1-123') return '¡Professor\'s Letter! Elegí hasta 2 Energías Básicas';
    return 'Elegí una carta del mazo';
  });

  protected readonly showConfirmButton = computed(() => this.maxSelect() > 1);

  // Bug 1: permitir confirmar aunque el pool tenga menos cartas que maxSelect.
  protected readonly confirmEnabled = computed(
    () => this.selectedIds().length >= Math.min(this.maxSelect(), this.cards().length),
  );

  protected isSelected(id: string): boolean {
    return this.selectedIds().includes(id);
  }

  protected isDisabled(id: string): boolean {
    return this.selectedIds().length >= this.maxSelect() && !this.isSelected(id);
  }

  protected onCardClick(card: CardView): void {
    const ids = this.selectedIds();
    if (ids.includes(card.id)) {
      this.selectedIds.set(ids.filter((i) => i !== card.id));
      return;
    }
    if (ids.length >= this.maxSelect()) return;
    const next = [...ids, card.id];
    this.selectedIds.set(next);
    if (this.maxSelect() === 1) {
      this.emitIds(next);
    }
  }

  protected onConfirm(): void {
    const ids = this.selectedIds();
    if (ids.length < Math.min(this.maxSelect(), this.cards().length)) return;
    this.emitIds(ids);
  }

  protected onClose(): void {
    this.selectedIds.set([]);
    this.closed.emit();
  }

  private emitIds(ids: string[]): void {
    this.selectedIds.set([]);
    this.confirmed.emit(ids);
  }
}
