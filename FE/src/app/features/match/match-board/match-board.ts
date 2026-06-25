import {
  ChangeDetectionStrategy,
  Component,
  HostListener,
  computed,
  input,
  output,
  signal,
} from '@angular/core';

import { GbaBox } from '../../../shared/ui-gba/gba-box/gba-box';
import { GbaButton } from '../../../shared/ui-gba/gba-button/gba-button';
import { GbaSlotEmpty } from '../../../shared/ui-gba/gba-slot-empty/gba-slot-empty';
import { GbaTabs, type GbaTabItem } from '../../../shared/ui-gba/gba-tabs/gba-tabs';
import type { MatchState } from '../domain/match-state';
import { CardPreview } from './card-preview/card-preview';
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
  ],
  templateUrl: './match-board.html',
  styleUrl: './match-board.scss',
  changeDetection: ChangeDetectionStrategy.OnPush,
})
export class MatchBoard {
  // TODO(MB-02): revisar si `MatchState | null` sigue siendo el contrato
  // correcto al enchufar el stream real, o si conviene un discriminated
  // union ({ status: 'loading' | 'ready', state?: MatchState }) para
  // distinguir "esperando primer frame" de "match terminado".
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

  // TODO(MB-02): consumir username + prizes desde `state()` cuando el
  // stream esté enchufado. Por ahora los dos perfiles muestran datos
  // demo para que MB-01 pueda validar el layout visualmente.
  protected readonly playerUsername = 'Tú';
  protected readonly opponentUsername = 'Rival';
  protected readonly playerPrizesTaken = 0;
  protected readonly opponentPrizesTaken = 0;

  // TODO(MB-02): leer current/max desde `state.you.active.card.hp` y los
  // damage counters cuando aterricen los datos reales. Por ahora valores
  // demo para validar visualmente la integración de la placa PS.
  protected readonly playerHpCurrent = 70;
  protected readonly playerHpMax = 70;
  protected readonly opponentHpCurrent = 90;
  protected readonly opponentHpMax = 90;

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

  // TODO(MB-07): leer turno + fase desde `state.currentTurn` cuando el stream
  // esté enchufado, y habilitar el botón Finalizar Turno cuando sea el turno
  // del jugador y la fase lo permita. Por ahora valores demo + disabled.
  protected readonly turnLabel = 'Turno 1 · DRAW';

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
}
