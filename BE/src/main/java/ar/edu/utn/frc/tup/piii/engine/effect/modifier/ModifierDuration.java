package ar.edu.utn.frc.tup.piii.engine.effect.modifier;

import ar.edu.utn.frc.tup.piii.engine.model.state.Player;

/**
 * Resuelve el {@code turnsRemaining} inicial de un modifier turn-spanning (#470)
 * para que viva exactamente <em>un</em> turno de su {@code owner}.
 *
 * <p>El decremento corre en {@code BetweenTurnsState} al cierre del turno de cada
 * jugador, solo para los modifiers cuyo {@code owner == jugador que cierra}. Eso
 * funciona para los modifiers <strong>aplicados al rival</strong> (owner =
 * oponente del atacante): nacen durante el turno del atacante, sobreviven ese
 * cierre, actúan en el turno del owner y expiran ahí.</p>
 *
 * <p>Los modifiers <strong>auto-aplicados</strong> (owner == atacante: reuse-lock,
 * disable-attack sobre uno mismo) nacen <em>durante el turno de su propio owner</em>.
 * Ese mismo cierre de turno los decrementaría al toque — un turno antes de que
 * sirvan — dejándolos sin efecto. Por eso el atacante necesita +1: para sobrevivir
 * el cierre inmediato y seguir vivo en su <em>próximo</em> turno.</p>
 */
final class ModifierDuration {

    private ModifierDuration() {
    }

    /**
     * @param owner         de quién es el turno en el que el modifier debe estar activo
     * @param attackerOwner el jugador que está atacando ahora (creador del modifier)
     * @return {@code 2} si el modifier es auto-aplicado (owner == atacante), {@code 1} si no
     */
    static int oneOwnerTurn(Player owner, Player attackerOwner) {
        return owner == attackerOwner ? 2 : 1;
    }
}
