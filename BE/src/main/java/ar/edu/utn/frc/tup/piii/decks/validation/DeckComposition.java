package ar.edu.utn.frc.tup.piii.decks.validation;

import java.util.List;

/**
 * The full composition of a deck as seen by the {@link DeckValidator}: the set
 * of distinct cards with their copy counts.
 *
 * <p>This is the validator's input contract — a neutral, transport- and
 * persistence-agnostic view of a deck. Callers build it from whatever source
 * they hold (a {@code DeckEntity} loaded from the database, or an incoming
 * request DTO for a dry-run validation) so the rules of RF-04 never depend on
 * JPA.</p>
 *
 * @param lines the deck's distinct card lines; never {@code null}
 */
public record DeckComposition(List<DeckLine> lines) {

    /**
     * @param lines the deck's distinct card lines
     */
    public DeckComposition {
        lines = lines == null ? List.of() : List.copyOf(lines);
    }

    /**
     * Total number of cards in the deck (sum of every line's {@code quantity}).
     * This is the figure the "exactly 60 cards" rule checks.
     *
     * @return the total card count
     */
    public int totalCards() {
        return lines.stream().mapToInt(DeckLine::quantity).sum();
    }
}
