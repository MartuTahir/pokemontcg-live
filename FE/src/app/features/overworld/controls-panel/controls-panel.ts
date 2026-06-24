import { ChangeDetectionStrategy, Component } from '@angular/core';

/** One row of the controls list: the key(s) to press and what they do. */
interface ControlHint {
  /** Keycaps shown, in order (e.g. the four movement keys). */
  keys: string[];
  /** Plain-language action, in the game's voice (docs/design-system.md). */
  label: string;
}

/**
 * Keyboard controls cheat-sheet for the overworld, rendered inside the in-game
 * settings menu ({@link SettingsOverlay}).
 *
 * Pure presentational: it mirrors the keys the {@link KeyboardInputStrategy}
 * maps (WASD + E + P + ESC, plus Space to advance dialogs, FD-04).
 */
@Component({
  selector: 'app-controls-panel',
  imports: [],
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
    { keys: ['ESC'], label: 'Abrir o cerrar este menú' },
  ];
}
