import { ChangeDetectionStrategy, Component, input } from '@angular/core';

/**
 * Placeholder GBA reusable: caja punteada que ocupa una zona vacía del
 * tablero (Activo sin Pokémon, Banca libre, slot del Estadio, etc.).
 *
 * Adaptable: NO impone aspect ratio. El contenedor padre define la
 * geometría (`aspect-ratio: 5/7` para zonas de carta, otro ratio para
 * el Estadio). El componente solo aporta el chrome punteado, el fill
 * suave y el label opcional centrado.
 *
 * Consumers previstos:
 *  - MB-01 — todas las zonas vacías del tablero estático.
 *  - MB-03/04 — highlights de targets válidos (reuso del chrome).
 *  - Banca incompleta en cualquier estado del match.
 */
@Component({
  selector: 'gba-slot-empty',
  imports: [],
  templateUrl: './gba-slot-empty.html',
  styleUrl: './gba-slot-empty.scss',
  changeDetection: ChangeDetectionStrategy.OnPush,
  host: {
    class: 'gba-slot-empty',
    role: 'presentation',
    '[attr.aria-label]': 'ariaLabel()',
  },
})
export class GbaSlotEmpty {
  /** Texto opcional centrado en el slot (ej: "Banca", "Premio", "Estadio"). */
  readonly label = input<string | null>(null);

  /** Etiqueta accesible para lectores de pantalla. Default: "Slot vacío". */
  readonly ariaLabel = input<string>('Slot vacío');
}
