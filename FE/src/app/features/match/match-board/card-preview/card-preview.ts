import { ChangeDetectionStrategy, Component, input, output } from '@angular/core';

import { GbaModal } from '../../../../shared/ui-gba/gba-modal/gba-modal';

/**
 * MB-01 — Esqueleto del preview ampliado de carta.
 *
 * Overlay que se abre al seleccionar una carta del tablero y muestra un
 * marco de carta a gran tamaño. En MB-01 el marco es un placeholder: NO
 * renderiza la `MatchCard` real (sprite, nombre, HP, ataques) — eso lo
 * enchufa MB-03 proyectando el contenido dentro de este marco.
 *
 * Reusa `gba-modal` para el backdrop, el cierre con ESC/click/× y el
 * chrome GBA, sin duplicar estilos (regla del design system FD-02).
 */
@Component({
  selector: 'app-card-preview',
  imports: [GbaModal],
  templateUrl: './card-preview.html',
  styleUrl: './card-preview.scss',
  changeDetection: ChangeDetectionStrategy.OnPush,
})
export class CardPreview {
  /** Controla la visibilidad del overlay. Lo maneja el tablero (MatchBoard). */
  readonly open = input(false);

  /** Se emite cuando el overlay pide cerrarse (ESC, click fuera, ×). */
  readonly closed = output<void>();

  onClose(): void {
    this.closed.emit();
  }
}
