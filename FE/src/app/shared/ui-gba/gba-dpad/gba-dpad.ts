import { ChangeDetectionStrategy, Component, input, output } from '@angular/core';

export type GbaDpadDirection = 'up' | 'down' | 'left' | 'right';

/**
 * D-pad GBA — cruz direccional para input táctil (FD-04, #228).
 *
 * Componente presentacional puro: el padre le pasa el `Set` de direcciones
 * activas (para el feedback visual de "apretado") y escucha `press`/`release`
 * para actualizar su estado lógico (típicamente el `TouchInputStrategy`).
 *
 * Estilo derivado de tokens del DS (`docs/design-system.md`): superficie de
 * caja, sombra retro, focus azul, accent rojo en estado activo. Sin HEX literal.
 */
@Component({
  selector: 'gba-dpad',
  imports: [],
  templateUrl: './gba-dpad.html',
  styleUrl: './gba-dpad.scss',
  changeDetection: ChangeDetectionStrategy.OnPush,
})
export class GbaDpad {
  /** Direcciones actualmente presionadas — se usa para el feedback visual. */
  readonly active = input<ReadonlySet<GbaDpadDirection>>(new Set());

  /** Flanco no-presionado → presionado en una dirección. */
  readonly press = output<GbaDpadDirection>();

  /** Flanco presionado → liberado (`pointerup` / `pointercancel` / `pointerleave`). */
  readonly release = output<GbaDpadDirection>();

  readonly directions: readonly GbaDpadDirection[] = ['up', 'down', 'left', 'right'];

  isActive(dir: GbaDpadDirection): boolean {
    return this.active().has(dir);
  }

  onPointerDown(dir: GbaDpadDirection, event: PointerEvent): void {
    // setPointerCapture: el pointer queda atado al botón hasta el up — sin esto,
    // deslizar el dedo de "up" a "right" no genera nuevos pointerdown en "right".
    // try/catch: navegadores sin soporte o eventos sintéticos en tests pueden
    // tirar; el D-pad sigue funcionando aunque la captura no esté disponible.
    try {
      (event.target as Element).setPointerCapture(event.pointerId);
    } catch {
      // graceful degradation — sin captura, pero el press/release sigue andando.
    }
    event.preventDefault();
    this.press.emit(dir);
  }

  onPointerUp(dir: GbaDpadDirection): void {
    this.release.emit(dir);
  }

  /** Long-press en mobile abre menú contextual nativo — lo bloqueamos. */
  onContextMenu(event: Event): void {
    event.preventDefault();
  }
}
