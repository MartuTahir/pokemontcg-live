/**
 * Acciones lógicas del overworld que el jugador puede disparar (FD-04, #228).
 *
 * El contrato es agnóstico del dispositivo: la misma acción la produce el
 * `KeyboardInputStrategy` (WASD/E/P/ESC) o el `TouchInputStrategy` (D-pad + A/P/ESC).
 * Los consumers (player en FD-12, NPC interactor en FD-13, shell del overworld)
 * leen acciones, nunca teclas ni eventos crudos.
 */
export type InputAction =
  | 'up'
  | 'down'
  | 'left'
  | 'right'
  | 'interact'
  | 'pokedex'
  | 'esc';
