package ar.edu.utn.frc.tup.piii.entities;

/**
 * Canonical card categories for the game domain.
 *
 * <p>Values are derived in the importer (#15) from the pokemontcg.io
 * {@code supertype} + {@code subtypes} fields and stored as the {@code type}
 * column. Defined in docs/product.md.</p>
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
