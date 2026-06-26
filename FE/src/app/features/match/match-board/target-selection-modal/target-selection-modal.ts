import {
  ChangeDetectionStrategy,
  Component,
  computed,
  input,
  output,
  signal,
} from '@angular/core';

import { GbaButton } from '../../../../shared/ui-gba/gba-button/gba-button';
import { GbaBox } from '../../../../shared/ui-gba/gba-box/gba-box';
import { GbaModal } from '../../../../shared/ui-gba/gba-modal/gba-modal';
import type { TargetRef } from '../../domain/player-action';
import type { TargetOption } from '../board.models';

@Component({
  selector: 'app-target-selection-modal',
  imports: [GbaModal, GbaBox, GbaButton],
  templateUrl: './target-selection-modal.html',
  styleUrl: './target-selection-modal.scss',
  changeDetection: ChangeDetectionStrategy.OnPush,
})
export class MatchTargetSelectionModal {
  readonly open = input(false);
  readonly cardName = input('');
  readonly targets = input<TargetOption[]>([]);

  readonly targetSelected = output<TargetRef>();
  readonly cancelled = output<void>();

  protected readonly selectedRef = signal<TargetRef | null>(null);

  protected readonly allInvalid = computed(
    () => this.targets().length > 0 && this.targets().every((t) => !t.valid),
  );

  protected isSelected(target: TargetOption): boolean {
    const sel = this.selectedRef();
    if (!sel) return false;
    return (
      sel.ownerSlot === target.ref.ownerSlot &&
      sel.position.slot === target.ref.position.slot &&
      sel.position.benchIndex === target.ref.position.benchIndex
    );
  }

  protected selectTarget(target: TargetOption): void {
    if (!target.valid) return;
    this.selectedRef.set(target.ref);
  }

  onConfirm(): void {
    const ref = this.selectedRef();
    if (!ref) return;
    this.targetSelected.emit(ref);
    this.selectedRef.set(null);
  }

  onCancel(): void {
    this.selectedRef.set(null);
    this.cancelled.emit();
  }
}
