import { ChangeDetectionStrategy, Component, computed, input, output, signal } from '@angular/core';

import { GbaButton } from '../../../../shared/ui-gba/gba-button/gba-button';
import { GbaEnergyIcon } from '../../../../shared/ui-gba/gba-energy-icon/gba-energy-icon';
import { GbaModal } from '../../../../shared/ui-gba/gba-modal/gba-modal';
import { MatchHpBar } from '../hp-bar/hp-bar';
import type { CardView } from '../board.models';
import { kindToLabel, normalizeElementType } from '../player-hand/hand-card/hand-card';

export interface CardPreviewAction {
  label: string;
  handler: () => void;
}

/**
 * Preview ampliado de carta. Si `card().imageUrl` está disponible y carga
 * bien, muestra el arte XY1 a tamaño completo dentro del modal. Si la URL
 * viene vacía o falla la carga, cae al marco GBA con nombre/PS/tipo + ícono
 * de energía (placeholder histórico de MB-03).
 *
 * Reusa `gba-modal` para el backdrop, ESC/click/× y chrome GBA (FD-02).
 */
@Component({
  selector: 'app-card-preview',
  imports: [GbaModal, GbaEnergyIcon, GbaButton, MatchHpBar],
  templateUrl: './card-preview.html',
  styleUrl: './card-preview.scss',
  changeDetection: ChangeDetectionStrategy.OnPush,
})
export class CardPreview {
  /** Controla la visibilidad del overlay. Lo maneja el tablero (MatchBoard). */
  readonly open = input(false);

  /** Carta a mostrar. `null` mientras no haya selección — render placeholder. */
  readonly card = input<CardView | null>(null);

  /** Se emite cuando el overlay pide cerrarse (ESC, click fuera, ×). */
  readonly closed = output<void>();

  /**
   * Acción primaria opcional (ej: "Seleccionar" en AWAIT_REPLACEMENT o retirada).
   * Cuando se provee, se renderiza un botón debajo de la carta.
   */
  readonly primaryAction = input<CardPreviewAction | null>(null);

  /**
   * PS actuales del Pokémon en juego. Solo se setea cuando la carta está en la
   * banca (propia o rival) para mostrar la barra de vida en el preview.
   */
  readonly hpInfo = input<{ current: number; max: number } | null>(null);

  protected readonly elementType = computed(() => {
    const value = this.card();
    return value ? normalizeElementType(value.elementType) : null;
  });

  protected readonly kindLabel = computed(() => {
    const value = this.card();
    return value ? kindToLabel(value.kind) : '';
  });

  private readonly imageFailed = signal(false);

  protected readonly showImage = computed<boolean>(() => {
    const value = this.card();
    return !!(value?.imageUrlEs ?? value?.imageUrl) && !this.imageFailed();
  });

  protected onImageError(event: Event): void {
    const img = event.target as HTMLImageElement;
    const fallback = this.card()?.imageUrl ?? '';
    if (img.src !== fallback) {
      img.src = fallback;
    } else {
      this.imageFailed.set(true);
    }
  }

  onClose(): void {
    this.closed.emit();
  }
}
