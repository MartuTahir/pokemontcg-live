import { Observable } from 'rxjs';

import { InputAction } from './input-action';

/**
 * Abstracción de input del overworld (Strategy — FD-04, #228).
 *
 * Una sola interfaz para que el `Player` (FD-12), el shell del overworld y los
 * NPC interactores (FD-13) lean input sin conocer si el dispositivo es teclado
 * o táctil. Cambiar la implementación no requiere tocar a los consumers.
 *
 * Tres APIs porque los consumers tienen necesidades distintas:
 *  - `isDown` (polling sostenido): movimiento continuo en el game loop de Phaser.
 *  - `justPressed` (polling edge): acciones one-shot leídas en el game loop
 *    (interact / pokedex), sin que cada consumer reinvente edge-detection.
 *  - `presses$` (push event-driven): el shell DOM reacciona a `esc` sin armar
 *    un loop de polling propio.
 *
 * Quien instancia el Strategy (el provider, sección 11 del spec) llama
 * `destroy()` cuando el scope termina; quien corre el game loop llama
 * `update()` una vez por frame para refrescar el buffer de `justPressed`.
 */
export interface InputStrategy {
  /** True mientras la acción esté activa (tecla sostenida o botón apretado). */
  isDown(action: InputAction): boolean;

  /** True SOLO en el frame en que la acción transicionó de no-presionada a presionada. */
  justPressed(action: InputAction): boolean;

  /** Emite una vez por cada flanco no-presionado → presionado. */
  readonly presses$: Observable<InputAction>;

  /**
   * Snapshot end-of-frame.
   *
   * El game loop la invoca al final de su `update()` para vaciar el buffer
   * de `justPressed`. Sin esta llamada `justPressed` jamás retorna a `false`.
   */
  update(): void;

  /** Libera listeners / subjects / buffers internos. Llamada al destruir el scope. */
  destroy(): void;
}
