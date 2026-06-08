package ar.edu.utn.frc.tup.piii.engine.event;

import ar.edu.utn.frc.tup.piii.engine.model.state.Player;

/**
 * A player took a Prize card after a Knock Out (RF-01f). Published by the
 * game-engine facade (#103) once the {@code KnockoutResolver} has granted the
 * prize, so the RF-06 listeners can reflect the remaining Prize count.
 *
 * @param taker            the player who took the Prize (the KO'd Pokémon's opponent)
 * @param prizesRemaining  the taker's remaining Prize cards after taking this one
 */
public record PrizeTakenEvent(Player taker, int prizesRemaining) implements MatchEvent {

    @Override
    public MatchEventType type() {
        return MatchEventType.PRIZE_TAKEN;
    }
}
