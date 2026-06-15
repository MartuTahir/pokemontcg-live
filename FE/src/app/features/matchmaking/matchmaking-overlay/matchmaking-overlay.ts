import {
  ChangeDetectionStrategy,
  Component,
  DestroyRef,
  computed,
  inject,
  signal,
} from '@angular/core';
import { takeUntilDestroyed } from '@angular/core/rxjs-interop';
import { Router } from '@angular/router';

import { GameBridge } from '../../../core/services/game-bridge';
import { MatchService } from '../../../core/services/match.service';
import { GbaBox } from '../../../shared/ui-gba/gba-box/gba-box';
import { GbaButton } from '../../../shared/ui-gba/gba-button/gba-button';
import { GbaModal } from '../../../shared/ui-gba/gba-modal/gba-modal';
import {
  GbaTabs,
  type GbaTabItem,
} from '../../../shared/ui-gba/gba-tabs/gba-tabs';
import { BrowseView } from '../browse-view/browse-view';
import { CreateView } from '../create-view/create-view';
import { WaitingView } from '../waiting-view/waiting-view';

/** Sub-vistas internas del overlay (state machine simple). */
type View = 'browse' | 'create' | 'waiting';

/**
 * Overlay de matchmaking del Gym (FD-21, #229).
 *
 * Modal único con sub-vistas que cambian dentro: `browse` (lista de mesas
 * abiertas) y `create` (crear mesa propia) se alternan vía `<gba-tabs>`;
 * `waiting` ocupa la modal entera mientras la sala espera al rival, sin
 * tabs porque el jugador no debería volver atrás sin cancelar.
 *
 * Estado inicial gobernado por `bridge.matchmaking()` ('browse' | 'create'),
 * que el NPC del Gym (FD-13) o el deep-link setean antes de montar el
 * overlay. El cierre delega al bridge, que también responde al ESC del
 * shell (FD-04, `requestClose`).
 *
 * Las sub-vistas reales llegan en los commits siguientes (FD-21 c5-c7).
 */
@Component({
  selector: 'app-matchmaking-overlay',
  imports: [
    BrowseView,
    CreateView,
    GbaBox,
    GbaButton,
    GbaModal,
    GbaTabs,
    WaitingView,
  ],
  templateUrl: './matchmaking-overlay.html',
  styleUrl: './matchmaking-overlay.scss',
  changeDetection: ChangeDetectionStrategy.OnPush,
})
export class MatchmakingOverlay {
  private readonly bridge = inject(GameBridge);
  private readonly matches = inject(MatchService);
  private readonly router = inject(Router);
  private readonly destroyRef = inject(DestroyRef);

  protected readonly tabs: readonly GbaTabItem[] = [
    { id: 'browse', label: 'Mesas abiertas' },
    { id: 'create', label: 'Crear mesa' },
  ];

  protected readonly view = signal<View>('browse');
  /** Id de la mesa propia cuando estamos en WAITING (la trae c8). */
  protected readonly currentMatchId = signal<number | null>(null);
  protected readonly createError = signal<string | null>(null);

  /** Label de aria del modal — varía según la sub-vista. */
  protected readonly modalLabel = computed(() =>
    this.view() === 'waiting' ? 'Esperando a tu rival' : 'Sala de combate',
  );

  constructor() {
    const mode = this.bridge.matchmaking();
    if (mode !== null) {
      this.view.set(mode);
    }
  }

  protected onTabChange(id: string): void {
    if (id === 'browse' || id === 'create') {
      this.view.set(id);
    }
  }

  /**
   * BrowseView pidió unirse a una mesa. El picker de mazo (c7) va a
   * encadenarse acá; por ahora solo registramos el intento para que el
   * commit sea testeable end-to-end sin romper el flujo.
   */
  protected onBrowseJoin(matchId: number): void {
    // TODO(FD-21 c7/c8): abrir picker de mazo y llamar matches.join(id, deckId).
    void matchId;
  }

  /** BrowseView (empty state) pidió pasar a la pestaña de crear mesa. */
  protected onBrowseCreate(): void {
    this.view.set('create');
  }

  /**
   * CreateView confirmó. Pegamos al backend; en éxito guardamos el matchId
   * y saltamos a la sala de espera, en error volvemos a CREATE con un copy
   * amigable.
   */
  protected onCreateConfirm(deckId: number): void {
    this.createError.set(null);
    this.matches
      .create(deckId)
      .pipe(takeUntilDestroyed(this.destroyRef))
      .subscribe({
        next: (matchId) => {
          this.currentMatchId.set(matchId);
          this.view.set('waiting');
        },
        error: () => {
          this.createError.set(
            'La mesa no se pudo armar. Probá de nuevo en unos segundos.',
          );
        },
      });
  }

  /**
   * CreateView (empty state) pidió ir al Centro Pokémon (deck builder).
   * Cerramos matchmaking y abrimos el deck builder vía el bridge — el shell
   * hace el swap visual automáticamente.
   */
  protected onCreateOpenBuilder(): void {
    this.bridge.closeMatchmaking();
    this.bridge.openDeckBuilder();
  }

  /**
   * WaitingView detectó que el rival llegó (state = SETUP): cerramos el
   * overlay y navegamos al tablero.
   */
  protected onWaitingSetup(matchId: number): void {
    this.bridge.closeMatchmaking();
    void this.router.navigate(['/match', matchId]);
  }

  /**
   * WaitingView se canceló (surrender propio o el rival borró la mesa):
   * volvemos a la pestaña BROWSE para que el jugador busque otra mesa o
   * cree una nueva.
   */
  protected onWaitingCancelled(): void {
    this.currentMatchId.set(null);
    this.view.set('browse');
  }

  protected close(): void {
    this.bridge.closeMatchmaking();
  }
}
