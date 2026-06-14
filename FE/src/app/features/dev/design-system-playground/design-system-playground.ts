import { ChangeDetectionStrategy, Component, signal } from '@angular/core';

import { GbaBox } from '../../../shared/ui-gba/gba-box/gba-box';
import { GbaButton } from '../../../shared/ui-gba/gba-button/gba-button';
import { GbaChip } from '../../../shared/ui-gba/gba-chip/gba-chip';
import { GbaModal } from '../../../shared/ui-gba/gba-modal/gba-modal';

/**
 * Living documentation for the GBA design system (issue #235, FD-02).
 * Dev-only route /dev/ds (see devOnlyGuard) — replaces Storybook (DoD).
 */
@Component({
  selector: 'app-design-system-playground',
  imports: [GbaBox, GbaButton, GbaChip, GbaModal],
  templateUrl: './design-system-playground.html',
  styleUrl: './design-system-playground.scss',
  changeDetection: ChangeDetectionStrategy.OnPush,
})
export class DesignSystemPlayground {
  readonly modalOpen = signal(false);
  readonly chipSelected = signal(false);
  readonly loading = signal(false);

  openModal(): void {
    this.modalOpen.set(true);
  }

  closeModal(): void {
    this.modalOpen.set(false);
  }

  setChip(value: boolean): void {
    this.chipSelected.set(value);
  }

  toggleLoading(): void {
    this.loading.update((value) => !value);
  }
}
