import { ChangeDetectionStrategy, Component, computed, inject, signal } from '@angular/core';

import { GameBridge } from '../../../core/services/game-bridge';
import { CardCell } from '../../../shared/components/card-cell/card-cell';
import { CardDetail } from '../../../shared/components/card-detail/card-detail';
import type { Card } from '../../../shared/models/card.model';
import { GbaAvatar } from '../../../shared/ui-gba/gba-avatar/gba-avatar';
import { GbaBox } from '../../../shared/ui-gba/gba-box/gba-box';
import { GbaButton } from '../../../shared/ui-gba/gba-button/gba-button';
import { GbaChip } from '../../../shared/ui-gba/gba-chip/gba-chip';
import { GbaConfirm } from '../../../shared/ui-gba/gba-confirm/gba-confirm';
import { GbaDialog } from '../../../shared/ui-gba/gba-dialog/gba-dialog';
import { GbaDpad, GbaDpadDirection } from '../../../shared/ui-gba/gba-dpad/gba-dpad';
import { GbaEnergyIcon, EnergyIconSize } from '../../../shared/ui-gba/gba-energy-icon/gba-energy-icon';
import {
  FLOATING_TEXT_DURATION_MS,
  GbaFloatingText,
  type FloatingTextTone,
} from '../../../shared/ui-gba/gba-floating-text/gba-floating-text';
import { GbaModal } from '../../../shared/ui-gba/gba-modal/gba-modal';
import { GbaTabs, type GbaTabItem } from '../../../shared/ui-gba/gba-tabs/gba-tabs';
import { GbaToast } from '../../../shared/ui-gba/gba-toast/gba-toast';
import { GbaToastService, type GbaToastType } from '../../../shared/ui-gba/gba-toast/gba-toast.service';
import { ELEMENT_TYPES } from '../../../shared/models/card.model';

/**
 * Living documentation for the GBA design system (issue #235, FD-02).
 * Dev-only route /dev/ds (see devOnlyGuard) — replaces Storybook (DoD).
 */
@Component({
  selector: 'app-design-system-playground',
  imports: [CardCell, CardDetail, GbaAvatar, GbaBox, GbaButton, GbaChip, GbaConfirm, GbaDialog, GbaDpad, GbaEnergyIcon, GbaFloatingText, GbaModal, GbaTabs, GbaToast],
  templateUrl: './design-system-playground.html',
  styleUrl: './design-system-playground.scss',
  changeDetection: ChangeDetectionStrategy.OnPush,
})
export class DesignSystemPlayground {
  readonly modalOpen = signal(false);
  readonly confirmOpen = signal(false);
  readonly chipSelected = signal(false);
  readonly loading = signal(false);

  // #502 — demo de gba-floating-text. El cue se autolimpia tras la animación.
  private readonly floatingCue = signal<{ value: string; tone: FloatingTextTone } | null>(null);
  readonly floatingValue = computed(() => this.floatingCue()?.value ?? null);
  readonly floatingTone = computed<FloatingTextTone>(() => this.floatingCue()?.tone ?? 'neutral');
  readonly floatingPlaying = computed(() => this.floatingCue() !== null);
  private floatingClearHandle: ReturnType<typeof setTimeout> | null = null;

  // #464 preview — deck search mock
  readonly deckSearchOpen = signal(false);
  readonly deckSearchSelected = signal<Set<string>>(new Set());
  readonly deckSearchMockCards = signal([
    { id: 'xy1-15', name: 'Frogadier', imageUrl: 'https://images.pokemontcg.io/xy1/15.png' },
    { id: 'xy1-1',  name: 'Venusaur-EX', imageUrl: 'https://images.pokemontcg.io/xy1/1.png' },
    { id: 'xy1-25', name: 'Machamp-EX', imageUrl: 'https://images.pokemontcg.io/xy1/25.png' },
    { id: 'xy1-38', name: 'Charmander', imageUrl: 'https://images.pokemontcg.io/xy1/38.png' },
  ]);

  toggleDeckSearchCard(id: string): void {
    if (this.deckSearchSelected().has(id)) {
      this.deckSearchSelected.set(new Set());
    } else {
      this.deckSearchSelected.set(new Set([id]));
    }
  }

  // #464 preview — forced switch bench highlight
  readonly forcedSwitchBenchSlots = signal([
    { index: 0, occupied: true,  imageUrl: 'https://images.pokemontcg.io/xy1/15.png' },
    { index: 1, occupied: true,  imageUrl: 'https://images.pokemontcg.io/xy1/38.png' },
    { index: 2, occupied: false, imageUrl: '' },
    { index: 3, occupied: false, imageUrl: '' },
    { index: 4, occupied: false, imageUrl: '' },
  ]);
  readonly demoUsernames = ['juan', 'Ana', 'Leo', 'Sol', 'Martín', 'juanetecosmic'];
  /** GbaDialog (FD-16) mirrors this bridge, so the demo drives it through it. */
  private readonly bridge = inject(GameBridge);
  /** GbaToast (MB-07) lee la cola de este servicio; el demo lo alimenta. */
  private readonly toasts = inject(GbaToastService);

  // Cartas de muestra para card-cell + card-detail.
  readonly demoCards: readonly Card[] = [
    {
      id: 'xy1-1',
      name: 'Venusaur-EX',
      type: 'POKEMON_EX',
      elementType: 'GRASS',
      hp: 180,
      weaknessType: 'FIRE',
      retreatCost: 4,
      attacks: [
        { name: 'Poison Powder', cost: ['Grass', 'Colorless', 'Colorless'], damage: '60', text: 'Tu rival queda envenenado.' },
        { name: 'Jungle Hammer', cost: ['Grass', 'Grass', 'Colorless', 'Colorless'], damage: '90', text: 'Curá 30 a este Pokémon.' },
      ],
      imageUrl: 'https://images.pokemontcg.io/xy1/1_hires.png',
      setCode: 'xy1',
      cardNumber: '1',
    },
    {
      id: 'xy1-10',
      name: 'Pansage',
      type: 'POKEMON_BASICO',
      elementType: 'GRASS',
      hp: 60,
      weaknessType: 'FIRE',
      retreatCost: 1,
      attacks: [
        { name: 'Vine Whip', cost: ['Grass'], damage: '10' },
      ],
      imageUrl: 'https://images.pokemontcg.io/xy1/10_hires.png',
      setCode: 'xy1',
      cardNumber: '10',
    },
    {
      id: 'xy1-132',
      name: 'Grass Energy',
      type: 'ENERGIA_BASICA',
      elementType: 'GRASS',
      imageUrl: 'https://images.pokemontcg.io/xy1/132_hires.png',
      setCode: 'xy1',
      cardNumber: '132',
    },
  ];
  readonly demoCardQuantities = [4, 2, 56];
  readonly focusedDemoCard = signal<Card | null>(null);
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

  readonly energyTypes = ELEMENT_TYPES;
  readonly energySizes: readonly EnergyIconSize[] = ['sm', 'md', 'lg'];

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

  openConfirm(): void {
    this.confirmOpen.set(true);
  }

  closeConfirm(): void {
    this.confirmOpen.set(false);
  }

  setChip(value: boolean): void {
    this.chipSelected.set(value);
  }

  toggleLoading(): void {
    this.loading.update((value) => !value);
  }

  focusCard(card: Card): void {
    this.focusedDemoCard.set(card);
  }

  clearFocusedCard(): void {
    this.focusedDemoCard.set(null);
  }

  /** Demo del `<gba-toast>` (MB-07): encola un toast de la severidad pedida. */
  showToast(type: GbaToastType): void {
    const messages: Record<GbaToastType, string> = {
      info: 'Tu rival se está preparando…',
      warning: 'Te queda poco tiempo para mover.',
      error: 'No podés adjuntar dos herramientas al mismo Pokémon.',
    };
    this.toasts.show(messages[type], type);
  }

  /*
     * Opens a sample NPC dialog (FD-16). The copy follows the "Profesor" narrator
     * voice from design-system.md (tono de voz): warm, voseo, Pokémon lexicon,
     * inclusive (no género-vocativo), no emojis. Advance with SPACE/ENTER/A, skip
     * the current block with ESC.
   */
    openDialogDemo(): void {
      this.bridge.openDialog({
        speaker: 'Profesor',
        lines: [
          '¡Hola! Qué bueno verte de nuevo por el laboratorio.',
          'Tu equipo ya descansó y está listo para el próximo combate.',
          '¿Vamos a buscar un rival? El Centro Pokémon te espera.',
        ],
      });
    }

  playFloating(tone: FloatingTextTone): void {
    const value = tone === 'heal' ? '+30' : tone === 'damage' ? '−40' : '×2';
    if (this.floatingClearHandle !== null) clearTimeout(this.floatingClearHandle);
    this.floatingCue.set({ value, tone });
    this.floatingClearHandle = setTimeout(() => {
      this.floatingCue.set(null);
      this.floatingClearHandle = null;
    }, FLOATING_TEXT_DURATION_MS + 50);
  }
}
