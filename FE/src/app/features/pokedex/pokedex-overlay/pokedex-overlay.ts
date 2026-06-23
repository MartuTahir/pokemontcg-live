import { ChangeDetectionStrategy, Component, inject } from '@angular/core';

import { GameBridge } from '../../../core/services/game-bridge';
import { GbaBox } from '../../../shared/ui-gba/gba-box/gba-box';
import { GbaButton } from '../../../shared/ui-gba/gba-button/gba-button';
import { GbaModal } from '../../../shared/ui-gba/gba-modal/gba-modal';
import { GbaTabs, type GbaTabItem } from '../../../shared/ui-gba/gba-tabs/gba-tabs';
import { PokedexDecksTab } from '../tabs/decks-tab/decks-tab';
import { PokedexProfileTab } from '../tabs/profile-tab/profile-tab';
import { PokedexStorageTab } from '../tabs/storage-tab/storage-tab';

/**
 * Pokédex overlay (issue #238, FD-19). Full-screen GBA modal opened from the
 * overworld (`P` key / touch / GameBridge). Three read-only tabs — Perfil,
 * Card Storage (xy1 catalog with virtual scroll) and Mis Mazos.
 *
 * Session gate: if the professor hasn't handed over the Pokédex yet
 * (`bridge.pokedexUnlocked` is false) the tabs are replaced by a "talk to the
 * professor first" message (H5+H10). Closing delegates to the GameBridge, which
 * also handles the shell's ESC (FD-04 `requestClose`).
 */
@Component({
  selector: 'app-pokedex-overlay',
  imports: [
    GbaBox,
    GbaButton,
    GbaModal,
    GbaTabs,
    PokedexProfileTab,
    PokedexStorageTab,
    PokedexDecksTab,
  ],
  templateUrl: './pokedex-overlay.html',
  styleUrl: './pokedex-overlay.scss',
  changeDetection: ChangeDetectionStrategy.OnPush,
})
export class PokedexOverlay {
  protected readonly bridge = inject(GameBridge);

  protected readonly tabs: readonly GbaTabItem[] = [
    { id: 'storage', label: 'Cartas' },
    { id: 'decks', label: 'Mis Mazos' },
    { id: 'profile', label: 'Perfil' },
  ];

  protected readonly activeTab = this.bridge.pokedexTab;

  protected selectTab(id: string): void {
    if (id === 'profile' || id === 'storage' || id === 'decks') {
      this.bridge.selectPokedexTab(id);
    }
  }
}
