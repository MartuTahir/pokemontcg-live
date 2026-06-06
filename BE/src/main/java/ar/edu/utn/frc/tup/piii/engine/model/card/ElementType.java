package ar.edu.utn.frc.tup.piii.engine.model.card;

import java.util.Locale;

/**
 * Canonical Pokémon TCG energy/element type (RF-01c, RF-01b attack cost).
 *
 * <p>Single source of truth for the element vocabulary across the engine: a
 * Pokémon's type, the element a basic Energy card provides, an attack's energy
 * cost, and weakness/resistance are all expressed with this enum — never with
 * free-form strings. Modelled after {@link CardType}: the domain owns the
 * vocabulary, the persistence layer ({@code CardEntity}) merely stores the
 * value as a string ({@code @Enumerated(STRING)}).</p>
 *
 * <p>Names match the pokemontcg.io v2 {@code types} values upper-cased, so
 * {@link #fromApi(String)} is a trivial, lossless mapping.</p>
 *
 * <p>{@code COLORLESS} is special: it is a valid <em>attack cost</em> (payable
 * by any energy) but there is no basic Colorless energy card — see the energy
 * matching rules in the attack validator.</p>
 */
public enum ElementType {
    FIRE("Fuego"),
    WATER("Agua"),
    GRASS("Planta"),
    LIGHTNING("Rayo"),
    PSYCHIC("Psíquico"),
    FIGHTING("Lucha"),
    DARKNESS("Oscuridad"),
    METAL("Metal"),
    FAIRY("Hada"),
    DRAGON("Dragón"),
    COLORLESS("Incoloro");

    private static final String ENERGY_SUFFIX = " Energy";

    /** Spanish label for user-facing messages (RNF-06), e.g. "te falta 1 Energía de Fuego". */
    private final String displayName;

    ElementType(String displayName) {
        this.displayName = displayName;
    }

    /** @return the Spanish display name of this element (for RNF-06 messages). */
    public String getDisplayName() {
        return displayName;
    }

    /**
     * Parses a pokemontcg.io type token (e.g. {@code "Fire"}, {@code "Colorless"})
     * into the matching constant. Used for Pokémon {@code types}, attack
     * {@code cost} symbols and weakness/resistance — all of which the API
     * delivers as proper type fields.
     *
     * @throws IllegalArgumentException if the token is blank or unknown; this is
     *     fail-fast on purpose (consistent with {@code PokemonTcgCardMapper}'s
     *     handling of unknown supertypes/subtypes).
     */
    public static ElementType fromApi(String raw) {
        if (raw == null || raw.isBlank()) {
            throw new IllegalArgumentException("Element type token is blank");
        }
        try {
            return valueOf(raw.trim().toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException ex) {
            throw new IllegalArgumentException("Unknown element type: '" + raw + "'", ex);
        }
    }

    /**
     * Derives the element a <em>basic</em> Energy card provides from its name.
     * The API gives Energy cards no {@code types}; the element lives in the name
     * ({@code "Fire Energy"} -> {@link #FIRE}). This is the one place name
     * parsing is allowed, and it runs once at the import boundary — never at
     * validation time.
     *
     * <p>Special energies ({@code "Double Colorless Energy"}, Rainbow, ...) have
     * no single element and are out of scope here: they fail fast and must be
     * handled by their own rules.</p>
     *
     * @throws IllegalArgumentException if the name is blank, is not a
     *     {@code "<Element> Energy"} card, or names an unknown element.
     */
    public static ElementType fromEnergyCardName(String name) {
        if (name == null || name.isBlank()) {
            throw new IllegalArgumentException("Energy card name is blank");
        }
        String trimmed = name.trim();
        if (!trimmed.endsWith(ENERGY_SUFFIX)) {
            throw new IllegalArgumentException("Not a basic energy card name: '" + name + "'");
        }
        String element = trimmed.substring(0, trimmed.length() - ENERGY_SUFFIX.length());
        return fromApi(element);
    }
}
