import { ChangeDetectionStrategy, Component, inject } from '@angular/core';

import { GbaBox } from '../gba-box/gba-box';
import { GbaToastService, type GbaToastType } from './gba-toast.service';

/** Glifo (pixel-font) por severidad. */
const TOAST_ICONS: Record<GbaToastType, string> = {
  info: 'i',
  warning: '!',
  error: '×',
};

/**
 * Stack de notificaciones GBA (MB-07, Entregable 2). Renderiza la cola del
 * {@link GbaToastService} anclada arriba a la derecha, cada toast sobre un
 * `<gba-box>` con acento de color por tipo y un slide-in retro. No tiene estado
 * propio: montá UNA instancia (p. ej. en el shell del tablero) y disparalo con
 * `GbaToastService.show(...)`. Auto-dismiss y cap de 3 los maneja el servicio.
 */
@Component({
  selector: 'gba-toast',
  imports: [GbaBox],
  templateUrl: './gba-toast.html',
  styleUrl: './gba-toast.scss',
  changeDetection: ChangeDetectionStrategy.OnPush,
})
export class GbaToast {
  private readonly service = inject(GbaToastService);

  /** Cola viva de toasts (signal de solo lectura del servicio). */
  readonly toasts = this.service.toasts;

  protected icon(type: GbaToastType): string {
    return TOAST_ICONS[type];
  }

  dismiss(id: number): void {
    this.service.dismiss(id);
  }
}
