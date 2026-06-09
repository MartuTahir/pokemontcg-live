package ar.edu.utn.frc.tup.piii.engine.effect;

import ar.edu.utn.frc.tup.piii.engine.model.card.Card;
import java.util.Deque;

/**
 * Shuffles a player's deck, the only deck-randomness several Trainer effects of
 * RF-02 need (Shauna, Cassius, Great Ball, Professor's Letter, Evosoda, Red Card
 * all "shuffle your/their deck afterward").
 *
 * <p>Abstracted behind an interface for the same reason as
 * {@link ar.edu.utn.frc.tup.piii.engine.status.CoinFlipper}: the engine must stay
 * deterministic under test. Production wires a {@link RandomDeckShuffler}, while
 * tests inject a scripted double (e.g. a reversing or no-op shuffler) so the
 * resulting deck order is asserted exactly (RNF-04: randomness must be
 * injectable/mockeable).</p>
 */
@FunctionalInterface
public interface DeckShuffler {

    /**
     * Shuffles the given deck in place.
     *
     * @param deck the deck pile to shuffle, mutated in place; never {@code null}
     */
    void shuffle(Deque<Card> deck);
}
