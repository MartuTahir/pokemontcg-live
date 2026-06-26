import { ChangeDetectionStrategy, Component } from '@angular/core';

/**
 * Dorso de carta Pokémon XY como `<img>` pixel-art.
 *
 * Reemplaza el degradado provisional (`--board-card-back-top` /
 * `--board-card-back-bottom`) por el sprite real. Sin inputs: es
 * puramente decorativo. El padre define el tamaño; el componente
 * ocupa el 100% y respeta `aspect-ratio: 5 / 7` para mantener la
 * proporción de carta TCG.
 */
@Component({
  selector: 'gba-card-back',
  imports: [],
  templateUrl: './gba-card-back.html',
  styleUrl: './gba-card-back.scss',
  changeDetection: ChangeDetectionStrategy.OnPush,
  host: {
    class: 'gba-card-back',
    role: 'presentation',
    'aria-hidden': 'true',
  },
})
export class GbaCardBack {}
