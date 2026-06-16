import {
  ChangeDetectionStrategy,
  Component,
  computed,
  input,
  output,
} from '@angular/core';

import type { Card } from '../../models/card.model';

/**
 * Celda de carta para grillas tipo inventario (FD-21 deck inspector,
 * FD-20 deck builder).
 *
 * Renderiza la imagen de la carta + nombre + badge opcional de cantidad,
 * pensada para grillas de 4 columnas. Emite `pressed` cuando se la apreta
 * para que el padre abra el detalle. Estética GBA: borde, bajorrelieve
 * sutil, hover que la levanta 1px.
 *
 * TODO(FD-20 / juli): cuando entren los íconos de elementos de marti
 * (issue de assets de tipos), sumar un `<gba-energy-icon>` chico arriba a
 * la izquierda del arte para indicar el elemento de la carta sin tener
 * que abrir el detalle. Mismo cambio se replica en `<app-card-detail>`.
 */
@Component({
  selector: 'app-card-cell',
  imports: [],
  templateUrl: './card-cell.html',
  styleUrl: './card-cell.scss',
  changeDetection: ChangeDetectionStrategy.OnPush,
})
export class CardCell {
  readonly card = input.required<Card>();
  /** Cuántas copias del mazo lleva esta carta. Si es 0/undefined no se muestra. */
  readonly quantity = input<number>();
  readonly pressed = output<Card>();

  protected readonly showQty = computed(() => (this.quantity() ?? 0) > 0);

  protected onClick(): void {
    this.pressed.emit(this.card());
  }
}
