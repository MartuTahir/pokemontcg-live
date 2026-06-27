package ar.edu.utn.frc.tup.piii.engine.event;

import ar.edu.utn.frc.tup.piii.engine.model.state.Player;

/**
 * A Trainer/Item/Stadium/Tool card was played (#402). Published by the
 * {@link ar.edu.utn.frc.tup.piii.engine.effect.TrainerEffectExecutor} after the
 * effect resolves and the bookkeeping per subtype runs, so the transport layer
 * can narrate the play (toast on FE) without reading engine internals.
 *
 * <p>{@code targetCardName} is the human-readable name of the Pokémon the card
 * targeted — captured from the board <em>before</em> the effect mutated it
 * (some effects move the Pokémon, e.g. Cassius) — or the name of the discard
 * card chosen by the player (Max Revive). {@code null} when the card has no
 * target (Sycamore, Shauna, …).</p>
 *
 * @param actor          the player who played the card
 * @param cardId         the played card's id (xy1-122, etc.)
 * @param targetCardName name of the chosen target Pokémon/card, or {@code null}
 */
public record PlayCardEvent(Player actor, String cardId, String targetCardName)
        implements MatchEvent {

    @Override
    public MatchEventType type() {
        return MatchEventType.PLAY_CARD;
    }
}
