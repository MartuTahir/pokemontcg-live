package ar.edu.utn.frc.tup.piii.clients.pokemontcg;

import ar.edu.utn.frc.tup.piii.clients.pokemontcg.dto.PokemonTcgAbilityDto;
import ar.edu.utn.frc.tup.piii.clients.pokemontcg.dto.PokemonTcgCardDto;
import ar.edu.utn.frc.tup.piii.clients.pokemontcg.dto.PokemonTcgTypeValueDto;
import ar.edu.utn.frc.tup.piii.clients.tcgdex.TcgDexClient;
import ar.edu.utn.frc.tup.piii.clients.tcgdex.dto.TcgDexAttackDto;
import ar.edu.utn.frc.tup.piii.engine.model.card.AbilityType;
import ar.edu.utn.frc.tup.piii.engine.model.card.CardType;
import ar.edu.utn.frc.tup.piii.engine.model.card.ElementType;
import ar.edu.utn.frc.tup.piii.entities.CardEntity;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

/**
 * Translates a {@link PokemonTcgCardDto} (raw shape from pokemontcg.io v2)
 * into the project's {@link CardEntity} (local cache row).
 *
 * <p>This is a pure function — it never touches the database. The importer
 * (#15) calls {@link #toEntity(PokemonTcgCardDto)} for each card returned by
 * {@link PokemonTcgClient} and persists the result.</p>
 *
 * <h3>Decisions encoded here</h3>
 * <ul>
 *   <li>Supertype + subtypes are condensed into the domain {@link CardType}.
 *       For Pokémon, {@code EX} wins over {@code Basic}/{@code Stage N}.</li>
 *   <li>HP arrives as a String on the API; parsed defensively.</li>
 *   <li>The raw {@code attacks} array is stored verbatim as JSON; the engine
 *       parses it lazily.</li>
 *   <li>The entity keeps a single {@code weaknessType}/{@code resistanceType}
 *       while the API returns arrays. xy1 never produces more than one
 *       (verified against the live API), so we take the first and log a
 *       warning if a future set ever ships multiple — see issue #14
 *       discussion.</li>
 * </ul>
 */
@Component
@RequiredArgsConstructor
@Slf4j
public class PokemonTcgCardMapper {

    private static final String SUPERTYPE_POKEMON = "Pokémon";
    private static final String SUPERTYPE_TRAINER = "Trainer";
    private static final String SUPERTYPE_ENERGY = "Energy";
    private static final String TCGDEX_CDN = "https://assets.tcgdex.net";

    /** xy1 never ships more than one weakness/resistance entry; beyond this we persist only the first and warn. */
    private static final int MAX_PERSISTED_TYPE_ENTRIES = 1;

    /**
     * Single source of truth for XY1 ACTIVATED/PASSIVE classification (R3 / spec SSOT).
     *
     * <p>Key: {@code cardId + "|" + abilityName} (compound to be defensive against future
     * sets that might reuse an ability name with a different classification). All 10 entries
     * are explicitly locked in the spec; any ability not found here causes a fail-fast
     * {@link IllegalStateException} at import time (design D7).</p>
     *
     * <p>Exposed with package visibility so {@code PokemonTcgCardMapperTest} can assert the
     * SSOT invariant (T10 / S1).</p>
     */
    static final Map<String, AbilityType> ABILITY_TYPE_CLASSIFICATION_TABLE = Map.ofEntries(
            Map.entry("xy1-14|Spiky Shield",          AbilityType.PASSIVE),
            Map.entry("xy1-26|Mystical Fire",         AbilityType.ACTIVATED),
            Map.entry("xy1-41|Water Shuriken",        AbilityType.ACTIVATED),
            Map.entry("xy1-44|Destiny Burst",         AbilityType.PASSIVE),
            Map.entry("xy1-55|Forest's Curse",        AbilityType.PASSIVE),
            Map.entry("xy1-74|Upside-Down Evolution", AbilityType.ACTIVATED),
            Map.entry("xy1-85|Stance Change",         AbilityType.ACTIVATED),
            Map.entry("xy1-86|Stance Change",         AbilityType.ACTIVATED),
            Map.entry("xy1-93|Fairy Transfer",        AbilityType.ACTIVATED),
            Map.entry("xy1-103|Drive Off",            AbilityType.ACTIVATED),
            Map.entry("xy1-95|Sweet Veil",            AbilityType.PASSIVE),
            Map.entry("xy1-114|Fur Coat",             AbilityType.PASSIVE)
    );

    /**
     * Internal record for on-disk JSON schema of a classified ability.
     *
     * <p>Differs from {@link PokemonTcgAbilityDto} (raw API shape with {@code type} String)
     * in that it carries the engine's {@link AbilityType} enum resolved at import time.
     * Jackson serializes the enum as its String name ({@code "ACTIVATED"} / {@code "PASSIVE"}).</p>
     */
    record AbilityJsonRecord(String name, String text, AbilityType abilityType) {}

    private final ObjectMapper objectMapper;
    private final TcgDexClient tcgDexClient;

    /**
     * @throws IllegalArgumentException if required fields are missing or the
     *     supertype + subtypes combination has no known {@link CardType}.
     */
    public CardEntity toEntity(PokemonTcgCardDto dto) {
        Objects.requireNonNull(dto, "dto");
        requireNonBlank(dto.id(), "id");
        requireNonBlank(dto.name(), "name");
        if (dto.set() == null || isBlank(dto.set().id())) {
            throw new IllegalArgumentException(
                    "set.id is required on pokemontcg.io card " + dto.id());
        }

        CardType cardType = resolveCardType(dto);
        return CardEntity.builder()
                .id(dto.id())
                .name(dto.name())
                .type(cardType)
                .evolvesFrom(dto.evolvesFrom())
                .elementType(resolveElement(dto, cardType))
                .hp(parseHp(dto.hp()))
                .attacksJson(serializeAttacks(dto))
                .abilitiesJson(serializeAbilities(dto))
                .weaknessType(firstElementOrWarn(dto.weaknesses(), "weaknesses", dto.id()))
                .resistanceType(firstElementOrWarn(dto.resistances(), "resistances", dto.id()))
                .retreatCost(dto.convertedRetreatCost())
                .imageUrl(dto.images() == null ? null : dto.images().large())
                .imageUrlEs(buildSpanishImageUrl(dto.set().id(), dto.number()))
                .setCode(dto.set().id())
                .cardNumber(dto.number())
                .attacksJsonEs(serializeSpanishAttacks(dto.id()))
                .build();
    }

    private CardType resolveCardType(PokemonTcgCardDto dto) {
        String supertype = dto.supertype();
        List<String> subtypes = dto.subtypes() == null ? List.of() : dto.subtypes();
        if (SUPERTYPE_POKEMON.equals(supertype)) {
            return resolvePokemon(subtypes, dto.id());
        }
        if (SUPERTYPE_TRAINER.equals(supertype)) {
            return resolveTrainer(subtypes, dto.id());
        }
        if (SUPERTYPE_ENERGY.equals(supertype)) {
            return resolveEnergy(subtypes, dto.id());
        }
        throw new IllegalArgumentException(
                "Unknown supertype '" + supertype + "' on card " + dto.id());
    }

    private CardType resolvePokemon(List<String> subtypes, String cardId) {
        // Mega EX must be checked before plain EX: both carry "EX" in subtypes,
        // but only Mega Evolution cards also carry "Mega" (pokemontcg.io v2 sends
        // "Mega", not "MEGA" — case-insensitive to be defensive, see #536).
        if (subtypes.stream().anyMatch(s -> s.equalsIgnoreCase("mega")) && subtypes.contains("EX")) {
            return CardType.MEGA_EX;
        }
        // Plain EX Pokémon carry ["Basic","EX"]; EX wins over Basic.
        if (subtypes.contains("EX")) {
            return CardType.POKEMON_EX;
        }
        if (subtypes.contains("Stage 2")) {
            return CardType.POKEMON_FASE_2;
        }
        if (subtypes.contains("Stage 1")) {
            return CardType.POKEMON_FASE_1;
        }
        if (subtypes.contains("Basic")) {
            return CardType.POKEMON_BASICO;
        }
        throw new IllegalArgumentException(
                "Unknown Pokémon subtypes " + subtypes + " on card " + cardId);
    }

    private CardType resolveTrainer(List<String> subtypes, String cardId) {
        if (subtypes.contains("Item")) {
            return CardType.ENTRENADOR_OBJETO;
        }
        if (subtypes.contains("Supporter")) {
            return CardType.ENTRENADOR_PARTIDARIO;
        }
        if (subtypes.contains("Stadium")) {
            return CardType.ENTRENADOR_ESTADIO;
        }
        if (subtypes.contains("Pokémon Tool")) {
            return CardType.ENTRENADOR_HERRAMIENTA;
        }
        throw new IllegalArgumentException(
                "Unknown Trainer subtypes " + subtypes + " on card " + cardId);
    }

    private CardType resolveEnergy(List<String> subtypes, String cardId) {
        if (subtypes.contains("Special")) {
            return CardType.ENERGIA_ESPECIAL;
        }
        if (subtypes.contains("Basic")) {
            return CardType.ENERGIA_BASICA;
        }
        throw new IllegalArgumentException(
                "Unknown Energy subtypes " + subtypes + " on card " + cardId);
    }

    private Integer parseHp(String hp) {
        if (isBlank(hp)) {
            return null;
        }
        try {
            return Integer.valueOf(hp.trim());
        } catch (NumberFormatException ex) {
            throw new IllegalArgumentException("Unparseable HP value: '" + hp + "'", ex);
        }
    }

    private String serializeAttacks(PokemonTcgCardDto dto) {
        if (dto.attacks() == null || dto.attacks().isEmpty()) {
            return null;
        }
        try {
            return objectMapper.writeValueAsString(dto.attacks());
        } catch (JsonProcessingException ex) {
            throw new IllegalStateException(
                    "Failed to serialize attacks for card " + dto.id(), ex);
        }
    }

    /**
     * Classifies and serializes the card's abilities to a JSON blob for {@code abilities_json}.
     *
     * <p>Each {@link PokemonTcgAbilityDto} is paired with its {@link AbilityType} from
     * {@link #ABILITY_TYPE_CLASSIFICATION_TABLE} (key: {@code cardId|abilityName}).
     * An unrecognised key causes an immediate {@link IllegalStateException} — fail-fast
     * (design D7). Empty or null abilities list → {@code null} stored, matching the
     * {@code serializeAttacks} contract (design D5).</p>
     *
     * <p>Mirrors {@link #serializeAttacks(PokemonTcgCardDto)} line-by-line.</p>
     */
    private String serializeAbilities(PokemonTcgCardDto dto) {
        if (dto.abilities() == null || dto.abilities().isEmpty()) {
            return null;
        }
        List<AbilityJsonRecord> records = new java.util.ArrayList<>(dto.abilities().size());
        for (PokemonTcgAbilityDto a : dto.abilities()) {
            AbilityType classified = ABILITY_TYPE_CLASSIFICATION_TABLE.get(abilityKey(dto.id(), a.name()));
            if (classified == null) {
                throw new IllegalStateException(
                        "Unclassified ability '" + a.name() + "' on card " + dto.id()
                                + ". Add it to ABILITY_TYPE_CLASSIFICATION_TABLE.");
            }
            records.add(new AbilityJsonRecord(a.name(), a.text(), classified));
        }
        try {
            return objectMapper.writeValueAsString(records);
        } catch (JsonProcessingException ex) {
            throw new IllegalStateException(
                    "Failed to serialize abilities for card " + dto.id(), ex);
        }
    }

    private static String abilityKey(String cardId, String abilityName) {
        return cardId + "|" + abilityName;
    }

    /**
     * Resolves the card's {@link ElementType}. For Pokémon it comes from the
     * API {@code types}; for <em>basic</em> Energy cards the API gives no
     * {@code types}, so it is derived from the name ({@code "Fire Energy"} ->
     * {@link ElementType#FIRE}). Trainers and special energies have no single
     * element and map to {@code null}.
     */
    private ElementType resolveElement(PokemonTcgCardDto dto, CardType cardType) {
        if (isPokemon(cardType)) {
            String raw = firstOrNull(dto.types());
            return raw == null ? null : ElementType.fromApi(raw);
        }
        if (cardType == CardType.ENERGIA_BASICA) {
            return ElementType.fromEnergyCardName(dto.name());
        }
        return null;
    }

    private static boolean isPokemon(CardType cardType) {
        return cardType == CardType.POKEMON_BASICO
                || cardType == CardType.POKEMON_FASE_1
                || cardType == CardType.POKEMON_FASE_2
                || cardType == CardType.POKEMON_EX
                || cardType == CardType.MEGA_EX;
    }

    private ElementType firstElementOrWarn(List<PokemonTcgTypeValueDto> values,
                                           String fieldName,
                                           String cardId) {
        if (values == null || values.isEmpty()) {
            return null;
        }
        if (values.size() > MAX_PERSISTED_TYPE_ENTRIES) {
            log.warn("Card {} has {} {} entries; persisting only the first ({}). "
                    + "Extend CardEntity if multi-type support becomes required.",
                    cardId, values.size(), fieldName, values.get(0).type());
        }
        return ElementType.fromApi(values.get(0).type());
    }

    private static String firstOrNull(List<String> values) {
        return (values == null || values.isEmpty()) ? null : values.get(0);
    }

    private static boolean isBlank(String s) {
        return s == null || s.isBlank();
    }

    private static void requireNonBlank(String value, String field) {
        if (isBlank(value)) {
            throw new IllegalArgumentException(field + " is required");
        }
    }

    private static String buildSpanishImageUrl(String setCode, String cardNumber) {
        if (isBlank(setCode) || isBlank(cardNumber)) return null;
        return TCGDEX_CDN + "/es/xy/" + setCode + "/" + cardNumber + "/high.webp";
    }

    private String serializeSpanishAttacks(String cardId) {
        List<TcgDexAttackDto> attacks = tcgDexClient.fetchAttacks(cardId);
        if (attacks.isEmpty()) {
            return null;
        }
        try {
            return objectMapper.writeValueAsString(attacks);
        } catch (JsonProcessingException ex) {
            log.warn("Failed to serialize Spanish attacks for card {}: {}", cardId, ex.getMessage());
            return null;
        }
    }
}
