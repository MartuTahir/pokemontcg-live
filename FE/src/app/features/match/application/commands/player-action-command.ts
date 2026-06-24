import type { PlayerActionMessage } from '../../domain/player-action';

/**
 * GoF Command — encapsula una acción del jugador como objeto invocable
 * (#315). Cada implementación conoce su variante de `PlayerActionMessage` y
 * sabe cómo despacharla a través del transport que recibe en `execute`.
 *
 * El comando NO conoce ni `WebSocketService` ni el `matchId` — eso es
 * responsabilidad del invoker (`PlayerActionService`, T4). Mantener al
 * comando "tonto" permite testearlo sin Angular y dejar al service la
 * lógica de `pending` y enrutamiento.
 */
export interface PlayerActionCommand {
  /** Mensaje listo para serializar — armado en el constructor. */
  readonly action: PlayerActionMessage;

  /**
   * Despacha la acción. El `send` viene del invoker e inyecta el transport;
   * la implementación canónica de cada comando es `send(this.action)`.
   */
  execute(send: (action: PlayerActionMessage) => void): void;
}
