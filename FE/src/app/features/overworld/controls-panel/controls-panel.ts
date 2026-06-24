import { ChangeDetectionStrategy, Component } from '@angular/core';

import { GbaBox } from '../../../shared/ui-gba/gba-box/gba-box';

/** One row of the controls panel: the key(s) to press and what they do. */
interface ControlHint {
  /** Keycaps shown, in order (e.g. the four movement keys). */
  keys: string[];
  /** Plain-language action, in the game's voice (docs/design-system.md). */
  label: string;
}

/**
 * Keyboard controls cheat-sheet shown beside the overworld canvas (desktop).
 *
 * Pure presentational: it mirrors the keys the {@link KeyboardInputStrategy}
 * maps (WASD + E + P + ESC, plus Space to advance dialogs, FD-04) so the player
 * always has the bindings in view. Touch devices use the on-screen
 * `<app-touch-controls>` instead, so the shell hides this panel there.
 */
@Component({
  selector: 'app-controls-panel',
  imports: [GbaBox],
  templateUrl: './controls-panel.html',
  styleUrl: './controls-panel.scss',
  changeDetection: ChangeDetectionStrategy.OnPush,
})
export class ControlsPanel {
  protected readonly hints: ControlHint[] = [
    { keys: ['W', 'A', 'S', 'D'], label: 'Moverte' },
    { keys: ['E'], label: 'Hablar e interactuar' },
    { keys: ['P'], label: 'Abrir la Pokédex' },
    { keys: ['ESPACIO'], label: 'Seguir el diálogo' },
    { keys: ['ESC'], label: 'Volver atrás' },
  ];
}
