package ar.edu.utn.frc.tup.piii.engine.effect;

import ar.edu.utn.frc.tup.piii.engine.model.card.Card;
import ar.edu.utn.frc.tup.piii.engine.model.card.CardType;
import ar.edu.utn.frc.tup.piii.engine.model.card.ElementType;

/**
 * Predicate that determines which cards are eligible for a deck search effect
 * (#464). Sealed so the set of filter kinds is exhaustive and the engine's
 * {@code DeckSearchRuleValidator} can pattern-match over it without a fallthrough.
 */
public sealed interface CardFilter permits CardFilter.Any, CardFilter.ByName,
        CardFilter.ByBasicEnergyType {

    /** Returns {@code true} when {@code card} satisfies this filter. */
    boolean matches(Card card);

    /** Convenience factory — matches any card in the deck. */
    static CardFilter any() {
        return new Any();
    }

    /** Convenience factory — matches cards whose {@link Card#getName()} equals {@code name}. */
    static CardFilter byName(String name) {
        return new ByName(name);
    }

    /** Convenience factory — matches basic Energy cards of the given element. */
    static CardFilter byBasicEnergyType(ElementType type) {
        return new ByBasicEnergyType(type);
    }

    /** Matches every card. */
    record Any() implements CardFilter {
        @Override
        public boolean matches(Card card) {
            return true;
        }
    }

    /** Matches cards whose name equals the given string (exact, case-sensitive). */
    record ByName(String name) implements CardFilter {
        @Override
        public boolean matches(Card card) {
            return name.equals(card.getName());
        }
    }

    /**
     * Matches basic Energy cards ({@link CardType#ENERGIA_BASICA}) whose element
     * equals the given type (e.g. Xerneas Geomancy searches for Fairy energy).
     */
    record ByBasicEnergyType(ElementType type) implements CardFilter {
        @Override
        public boolean matches(Card card) {
            return card.getType() == CardType.ENERGIA_BASICA
                    && card.getElementType() == type;
        }
    }
}
