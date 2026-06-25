import {
  ChangeDetectionStrategy,
  Component,
  HostListener,
  computed,
  inject,
  input,
  output,
  signal,
} from '@angular/core';
import { toSignal } from '@angular/core/rxjs-interop';

import { GbaBox } from '../../../shared/ui-gba/gba-box/gba-box';
import { GbaButton } from '../../../shared/ui-gba/gba-button/gba-button';
import { GbaSlotEmpty } from '../../../shared/ui-gba/gba-slot-empty/gba-slot-empty';
import { GbaTabs, type GbaTabItem } from '../../../shared/ui-gba/gba-tabs/gba-tabs';
import type { MatchState } from '../domain/match-state';
import { MatchActionPanel } from './action-panel/action-panel';
import type { TargetOption } from './board.models';
import { CardPreview } from './card-preview/card-preview';
import { MatchTargetSelectionModal } from './target-selection-modal/target-selection-modal';
import { MatchBoardFacadeService } from './match-board.facade';
import { MatchHpBar } from './hp-bar/hp-bar';
import { MatchEndOverlay } from './match-end-overlay/match-end-overlay';
import { MatchPlayerProfile } from './player-profile/player-profile';
import {
  activeSlotId,
  benchSlotId,
  BOARD_BENCH_INDEXES,
  type BoardBenchIndex,
  type BenchSlotId,
  normalizeSlotIds,
  type SlotId,
  type TargetSlotState,
  targetSlotState,
} from './target-slot';

/**
 * MB-01 — Layout estático del tablero (adelanto Ventana A, mocks).
 *
 * Render visual de un `MatchState` ya filtrado por perspectiva por el
 * `MatchStateService` (#217). Esta pieza no toca WebSocket ni acciones:
 * solo consume el shape y dibuja las zonas de RF-01 siguiendo el
 * north-star de `docs/design-system.md` §Pantalla de combate.
 *
 * Cuando MB-02 enchufe el stream real, el único cambio es el origen del
 * `state` (mock → adapter); el contrato no se mueve.
 */
@Component({
  selector: 'app-match-board',
  imports: [
    GbaBox,
    GbaButton,
    GbaSlotEmpty,
    GbaTabs,
    MatchHpBar,
    MatchPlayerProfile,
    CardPreview,
    MatchEndOverlay,
    MatchActionPanel,
    MatchTargetSelectionModal,
  ],
  templateUrl: './match-board.html',
  styleUrl: './match-board.scss',
  changeDetection: ChangeDetectionStrategy.OnPush,
})
export class MatchBoard {
  readonly state = input<MatchState | null>(null);

  readonly validTargets = input<readonly SlotId[]>([]);

  readonly targetSelectionCancelled = output<void>();

  protected readonly normalizedValidTargets = computed(() =>
    normalizeSlotIds(this.validTargets()),
  );

  protected readonly targetHighlightsActive = computed(
    () => this.normalizedValidTargets().length > 0,
  );

  protected readonly validTargetSet = computed(
    () => new Set<SlotId>(this.normalizedValidTargets()),
  );

  /** Índices fijos de la Banca (RF-01: hasta 5 slots por jugador). */
  protected readonly benchSlots = BOARD_BENCH_INDEXES;

  protected readonly playerActiveSlotId = activeSlotId('player');
  protected readonly opponentActiveSlotId = activeSlotId('opponent');

  protected playerBenchSlotId(index: BoardBenchIndex): BenchSlotId {
    return benchSlotId('player', index);
  }

  protected opponentBenchSlotId(index: BoardBenchIndex): BenchSlotId {
    return benchSlotId('opponent', index);
  }

  protected targetState(slotId: SlotId): TargetSlotState {
    return targetSlotState(
      slotId,
      this.targetHighlightsActive(),
      this.validTargetSet(),
    );
  }

  protected isValidTarget(slotId: SlotId): boolean {
    return this.targetState(slotId) === 'valid';
  }

  protected isInvalidTarget(slotId: SlotId): boolean {
    return this.targetState(slotId) === 'invalid';
  }

  @HostListener('document:keydown.escape', ['$event'])
  protected onTargetSelectionEscape(event: Event): void {
    if (!this.targetHighlightsActive() || !(event instanceof KeyboardEvent)) {
      return;
    }

    event.preventDefault();
    this.cancelTargetSelection();
  }

  @HostListener('document:click', ['$event'])
  protected onTargetSelectionClick(event: MouseEvent): void {
    if (!this.targetHighlightsActive() || this.isTargetSlotClick(event)) {
      return;
    }

    this.cancelTargetSelection();
  }

  private cancelTargetSelection(): void {
    this.targetSelectionCancelled.emit();
  }

  private isTargetSlotClick(event: MouseEvent): boolean {
    const target = event.target;
    return target instanceof Element && target.closest('.match-board__target-slot') !== null;
  }

  private readonly facade = inject(MatchBoardFacadeService);

  protected readonly playerUsername = toSignal(this.facade.myUsername$, { initialValue: 'Tú' });
  protected readonly opponentUsername = toSignal(this.facade.opponentUsername$, { initialValue: 'Rival' });

  private readonly myActive = toSignal(this.facade.myActivePokemon$, { initialValue: null });
  private readonly opponentActive = toSignal(this.facade.opponentActivePokemon$, { initialValue: null });
  private readonly currentTurnData = toSignal(this.facade.currentTurn$, { initialValue: null });

  protected readonly isMyTurn = toSignal(this.facade.isMyTurn$, { initialValue: false });
  protected readonly playerPrizesTaken = toSignal(this.facade.myPrizesTaken$, { initialValue: 0 });
  protected readonly opponentPrizesTaken = toSignal(this.facade.opponentPrizesTaken$, { initialValue: 0 });
  protected readonly opponentHandCount = toSignal(this.facade.opponentHandCount$, { initialValue: 0 });

  protected readonly playerHpCurrent = computed(() => this.myActive()?.currentHp ?? 0);
  protected readonly playerHpMax = computed(() => this.myActive()?.maxHp ?? 0);
  protected readonly opponentHpCurrent = computed(() => this.opponentActive()?.currentHp ?? 0);
  protected readonly opponentHpMax = computed(() => this.opponentActive()?.maxHp ?? 0);

  // ---------------------------------------------------------------------------
  // Side panel — tabs Registro/Chat. La pestaña activa la maneja MB-01 con un
  // signal local; los cuerpos de las tabs son placeholders en MB-01 (el
  // contenido real lo aterriza MB-07 para el log y MB-13 para el chat).
  // ---------------------------------------------------------------------------
  protected readonly tabItems: readonly GbaTabItem[] = [
    { id: 'registro', label: 'Registro', controls: 'side-panel-registro' },
    { id: 'chat', label: 'Chat', controls: 'side-panel-chat' },
  ];
  protected readonly activeTab = signal<'registro' | 'chat'>('registro');

  protected onTabChange(id: string): void {
    if (id === 'registro' || id === 'chat') {
      this.activeTab.set(id);
    }
  }

  protected readonly turnLabel = computed(() => {
    const turn = this.currentTurnData();
    return turn ? `Turno ${turn.turnNumber} · ${turn.phase}` : '—';
  });

  // ---------------------------------------------------------------------------
  // Mano del jugador — fila de cartas placeholder en MB-01. El render real con
  // las cartas de `state.you.hand` y el drag&drop lo entrega MB-03.
  // ---------------------------------------------------------------------------
  protected readonly handSlots = [0, 1, 2, 3, 4, 5, 6] as const;

  // ---------------------------------------------------------------------------
  // Preview de carta (FD/§ MB-01) — esqueleto. Seleccionar una carta abre un
  // overlay con el marco ampliado. En MB-01 el marco es placeholder; MB-03
  // proyecta adentro la `MatchCard` real. Sin lógica de acción todavía.
  // ---------------------------------------------------------------------------
  readonly previewOpen = signal(false);

  openPreview(): void {
    this.previewOpen.set(true);
  }

  closePreview(): void {
    this.previewOpen.set(false);
  }

  // ---------------------------------------------------------------------------
  // Side panel (Registro/Chat + turno/Finalizar) — en desktop está siempre
  // visible; en tablet/mobile colapsa y se despliega con un toggle (flecha).
  // ---------------------------------------------------------------------------
  readonly sidePanelOpen = signal(false);

  toggleSidePanel(): void {
    this.sidePanelOpen.update((open) => !open);
  }

  // ---------------------------------------------------------------------------
  // Target selection modal (MB-10) — signals placeholder. MB-06 los llenará
  // con la carta Entrenador activa y la lista de targets válidos del backend.
  // ---------------------------------------------------------------------------
  readonly targetModalOpen = signal(false);
  readonly targetModalCardName = signal('');
  readonly targetModalTargets = signal<TargetOption[]>([]);

  onTargetSelected(): void {
    this.targetModalOpen.set(false);
  }

  onTargetModalCancelled(): void {
    this.targetModalOpen.set(false);
  }
}
