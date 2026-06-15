import { ChangeDetectionStrategy, Component, computed, signal } from '@angular/core';

import { GbaAvatar } from '../../../shared/ui-gba/gba-avatar/gba-avatar';
import { GbaBox } from '../../../shared/ui-gba/gba-box/gba-box';
import { GbaButton } from '../../../shared/ui-gba/gba-button/gba-button';
import { GbaChip } from '../../../shared/ui-gba/gba-chip/gba-chip';
import { GbaDpad, GbaDpadDirection } from '../../../shared/ui-gba/gba-dpad/gba-dpad';
import { GbaModal } from '../../../shared/ui-gba/gba-modal/gba-modal';
import { GbaTabs, type GbaTabItem } from '../../../shared/ui-gba/gba-tabs/gba-tabs';

/**
 * Living documentation for the GBA design system (issue #235, FD-02).
 * Dev-only route /dev/ds (see devOnlyGuard) — replaces Storybook (DoD).
 */
@Component({
  selector: 'app-design-system-playground',
  imports: [GbaAvatar, GbaBox, GbaButton, GbaChip, GbaDpad, GbaModal, GbaTabs],
  templateUrl: './design-system-playground.html',
  styleUrl: './design-system-playground.scss',
  changeDetection: ChangeDetectionStrategy.OnPush,
})
export class DesignSystemPlayground {
  readonly modalOpen = signal(false);
  readonly chromelessOpen = signal(false);
  readonly chipSelected = signal(false);
  readonly loading = signal(false);
  readonly demoUsernames = ['juan', 'Ana', 'Leo', 'Sol', 'Martín', 'juanetecosmic'];
  readonly dpadActive = signal<ReadonlySet<GbaDpadDirection>>(new Set());
  readonly dpadActiveLabel = computed(() => {
    const set = this.dpadActive();
    return set.size === 0 ? '(ninguna)' : Array.from(set).join(', ');
  });

  readonly tabsItems: readonly GbaTabItem[] = [
    { id: 'browse', label: 'Mesas abiertas' },
    { id: 'create', label: 'Crear mesa' },
  ];
  readonly activeTab = signal<string>('browse');

  selectTab(id: string): void {
    this.activeTab.set(id);
  }

  onDpadPress(dir: GbaDpadDirection): void {
    this.dpadActive.update((set) => new Set(set).add(dir));
  }

  onDpadRelease(dir: GbaDpadDirection): void {
    this.dpadActive.update((set) => {
      const next = new Set(set);
      next.delete(dir);
      return next;
    });
  }

  openModal(): void {
    this.modalOpen.set(true);
  }

  closeModal(): void {
    this.modalOpen.set(false);
  }

  openChromeless(): void {
    this.chromelessOpen.set(true);
  }

  closeChromeless(): void {
    this.chromelessOpen.set(false);
  }

  setChip(value: boolean): void {
    this.chipSelected.set(value);
  }

  toggleLoading(): void {
    this.loading.update((value) => !value);
  }
}
