package ar.edu.utn.frc.tup.piii.engine.model.card;

/**
 * Canonical card categories for the game domain (RF-02).
 *
 * <p>Domain vocabulary owned by the engine: the game rules (RF-02, deck
 * validation in RF-04) are defined in terms of these categories. The
 * persistence layer ({@code CardEntity}) merely stores the value; it does not
 * own it. Defined in docs/product.md.</p>
 *
 * <p>Values are derived in the importer (#15) from the pokemontcg.io
 * {@code supertype} + {@code subtypes} fields.</p>
 */
public enum CardType {
    POKEMON_BASICO,
    POKEMON_FASE_1,
    POKEMON_FASE_2,
    POKEMON_EX,
    ENERGIA_BASICA,
    ENERGIA_ESPECIAL,
    ENTRENADOR_OBJETO,
    ENTRENADOR_AS_TACTICO,
    ENTRENADOR_PARTIDARIO,
    ENTRENADOR_ESTADIO,
    ENTRENADOR_HERRAMIENTA
}
