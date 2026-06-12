package ar.edu.utn.frc.tup.piii.engine.knockout;

import ar.edu.utn.frc.tup.piii.engine.model.card.Card;
import ar.edu.utn.frc.tup.piii.engine.model.state.Player;

/**
 * A single Pokémon Knocked Out while resolving a board (RF-01d). Reported by the
 * {@link KnockoutResolver} so the caller (and ultimately the RF-06 event layer)
 * can narrate the KO and the prize it triggered.
 *
 * @param owner      the player who owned the Knocked Out Pokémon
 * @param pokemon    the card definition of the Knocked Out Pokémon
 * @param fromActive {@code true} if it was the Active spot, {@code false} if Bench
 * @param prizeTaken {@code true} if the opponent actually took a prize for it
 *                   ({@code false} only when no prizes were left to take)
 */
public record KnockoutEvent(Player owner, Card pokemon, boolean fromActive, boolean prizeTaken) {
}
