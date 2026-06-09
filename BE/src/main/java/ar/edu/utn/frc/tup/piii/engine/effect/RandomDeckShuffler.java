package ar.edu.utn.frc.tup.piii.engine.effect;

import ar.edu.utn.frc.tup.piii.engine.model.card.Card;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Deque;
import java.util.List;
import java.util.Random;

/**
 * Production {@link DeckShuffler} backed by {@link Collections#shuffle} over a
 * {@link Random}. A seed-bearing constructor is exposed so a match can be made
 * reproducible end-to-end if needed, mirroring
 * {@link ar.edu.utn.frc.tup.piii.engine.status.RandomCoinFlipper}.
 */
public class RandomDeckShuffler implements DeckShuffler {

    private final Random random;

    /** Creates a shuffler seeded from the default {@link Random} source. */
    public RandomDeckShuffler() {
        this(new Random());
    }

    /**
     * Creates a shuffler over a caller-provided {@link Random}, allowing a fixed
     * seed for reproducible matches.
     *
     * @param random the randomness source backing each shuffle
     */
    public RandomDeckShuffler(Random random) {
        this.random = random;
    }

    @Override
    public void shuffle(Deque<Card> deck) {
        List<Card> cards = new ArrayList<>(deck);
        Collections.shuffle(cards, random);
        deck.clear();
        deck.addAll(cards);
    }
}
