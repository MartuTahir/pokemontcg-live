package ar.edu.utn.frc.tup.piii.decks.validation;

import ar.edu.utn.frc.tup.piii.engine.model.card.CardType;

/**
 * One line of a deck for validation purposes: a distinct card and how many
 * copies of it the deck contains.
 *
 * <p>Deliberately decoupled from the persistence model
 * ({@code DeckEntity}/{@code DeckCardEntity}): the {@link DeckValidator} works
 * over this neutral shape so the deck rules (RF-04) stay pure logic, free of
 * JPA and lazy-loading concerns. Callers (the deck CRUD in #68 and the dry-run
 * endpoint in #69) map their entities into a {@link DeckComposition} before
 * validating.</p>
 *
 * <p>Only the fields the rules actually need are carried: the {@code cardName}
 * (copy limits are counted by name, not by id) and the {@link CardType}
 * (basic-Pokémon and AS TÁCTICO checks). {@code quantity} is the number of
 * copies of this exact card.</p>
 *
 * @param cardName the printed card name, used to enforce the per-name copy limit
 * @param type     the canonical card category
 * @param quantity number of copies of this card in the deck (expected ≥ 1)
 */
public record DeckLine(String cardName, CardType type, int quantity) {
}
