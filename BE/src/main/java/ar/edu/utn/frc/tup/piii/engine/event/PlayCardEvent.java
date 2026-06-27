package ar.edu.utn.frc.tup.piii.engine.event;

import ar.edu.utn.frc.tup.piii.engine.model.state.Player;

/**
 * A Trainer/Item/Stadium/Tool card was played (#402). Published by the
 * {@link ar.edu.utn.frc.tup.piii.engine.effect.TrainerEffectExecutor} after the
 * effect resolves and the bookkeeping per subtype runs, so the transport layer
 * can narrate the play (toast + registro on FE) without reading engine internals.
 *
 * <p>{@code cardName} is the human-readable name of the played Trainer card
 * (e.g. "Professor Sycamore"), so the FE can show it in the log without
 * having to maintain a parallel id→name catalog.</p>
 *
 * <p>{@code targetCardName} is the name of the Pokémon the card targeted —
 * captured from the board <em>before</em> the effect mutated it (some effects
 * move the Pokémon, e.g. Cassius) — or the name of the discard card chosen by
 * the player (Max Revive). {@code null} when the card has no target
 * (Sycamore, Shauna, …).</p>
 *
 * @param actor          the player who played the card
 * @param cardId         the played card's id (xy1-122, etc.)
 * @param cardName       the played card's name (Professor Sycamore, …)
 * @param targetCardName name of the chosen target Pokémon/card, or {@code null}
 */
public record PlayCardEvent(Player actor, String cardId, String cardName, String targetCardName)
        implements MatchEvent {

    @Override
    public MatchEventType type() {
        return MatchEventType.PLAY_CARD;
    }
}
