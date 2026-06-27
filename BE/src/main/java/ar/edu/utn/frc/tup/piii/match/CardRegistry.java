package ar.edu.utn.frc.tup.piii.match;

import ar.edu.utn.frc.tup.piii.clients.pokemontcg.dto.PokemonTcgAttackDto;
import ar.edu.utn.frc.tup.piii.clients.tcgdex.dto.TcgDexAttackDto;
import ar.edu.utn.frc.tup.piii.engine.model.card.Ability;
import ar.edu.utn.frc.tup.piii.engine.model.card.AbilityType;
import ar.edu.utn.frc.tup.piii.engine.model.card.Attack;
import ar.edu.utn.frc.tup.piii.engine.model.card.Card;
import ar.edu.utn.frc.tup.piii.engine.model.card.ElementType;
import ar.edu.utn.frc.tup.piii.entities.CardEntity;
import ar.edu.utn.frc.tup.piii.repositories.CardRepository;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.concurrent.ConcurrentHashMap;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

/**
 * Flyweight factory that maps a persisted {@link CardEntity} to the engine's
 * immutable {@link Card}, returning a single canonical instance per card id (#132).
 *
 * <p>This is the boundary mapper between persistence (JPA) and the engine: it
 * lives in {@code match/}, not {@code engine/}, because it must touch
 * {@link CardEntity}, and the engine is forbidden from depending on JPA
 * (enforced by {@code EngineIsolationArchTest}). The engine's {@link Card} is
 * the intrinsic state of the Flyweight (#131) — immutable, so a single instance
 * can be shared by reference across deck, hand, discard and prizes without risk.</p>
 *
 * <p>The id -> {@link Card} cache is the Flyweight pool. It is thread-safe (the
 * 146 xy1 definitions are fixed for the app's lifetime), so concurrent matches
 * share the same canonical instances instead of materializing a duplicate
 * {@code Card} per deck slot.</p>
 */
@Component
@RequiredArgsConstructor
public class CardRegistry {

    /** Leading integer of an attack's printed damage ({@code "30+"} -> {@code 30}). */
    private static final Pattern LEADING_DAMAGE = Pattern.compile("^(\\d+)");

    /**
     * Hardcoded ability definitions for the 5 XY1 cards with passive abilities (#506).
     * Abilities are not stored in the DB yet; this map injects them at flyweight-build time.
     */
    private static final Map<String, List<Ability>> ABILITY_OVERRIDES = Map.of(
            "xy1-14",  List.of(new Ability("Spiky Shield",    AbilityType.PASSIVE)), // Chesnaught
            "xy1-44",  List.of(new Ability("Destiny Burst",   AbilityType.PASSIVE)), // Voltorb
            "xy1-114", List.of(new Ability("Fur Coat",        AbilityType.PASSIVE)), // Furfrou
            "xy1-55",  List.of(new Ability("Forest's Curse",  AbilityType.PASSIVE)), // Trevenant
            "xy1-95",  List.of(new Ability("Sweet Veil",      AbilityType.PASSIVE))  // Slurpuff
    );

    private final CardRepository cardRepository;
    private final ObjectMapper objectMapper;

    /** Flyweight pool: one canonical {@link Card} per card id, built on first access. */
    private final Map<String, Card> cache = new ConcurrentHashMap<>();

    /**
     * Returns the canonical {@link Card} for the given id, loading it from the
     * persistence cache and building it on first access. Subsequent calls with
     * the same id return the very same instance.
     */
    public Card forId(String id) {
        Objects.requireNonNull(id, "id");
        return cache.computeIfAbsent(id, this::loadAndMap);
    }

    /**
     * Returns the canonical {@link Card} for the given entity, reusing the cached
     * instance if its id has already been built. Sharing by reference is what
     * lets deckPile/hand/discard/prizeCards point at one definition per id.
     */
    public Card from(CardEntity entity) {
        Objects.requireNonNull(entity, "entity");
        return cache.computeIfAbsent(entity.getId(), k -> toCard(entity));
    }

    private Card loadAndMap(String id) {
        CardEntity entity = cardRepository.findById(id)
                .orElseThrow(() -> new UnknownCardException(id));
        return toCard(entity);
    }

    /**
     * Maps a {@link CardEntity} to a {@link Card}, including its attacks. The
     * persisted {@code attacksJson} blob (written verbatim by the importer, #15)
     * is deserialized into the engine's typed {@link Attack} list.
     */
    private Card toCard(CardEntity entity) {
        return Card.builder()
                .id(entity.getId())
                .name(entity.getName())
                .type(entity.getType())
                .evolvesFrom(entity.getEvolvesFrom())
                .elementType(entity.getElementType())
                .hp(entity.getHp())
                .weaknessType(entity.getWeaknessType())
                .resistanceType(entity.getResistanceType())
                .retreatCost(entity.getRetreatCost())
                .imageUrl(entity.getImageUrl())
                .imageUrlEs(entity.getImageUrlEs())
                .attacks(toAttacks(entity))
                .abilities(ABILITY_OVERRIDES.getOrDefault(entity.getId(), List.of()))
                .build();
    }

    /**
     * Deserializes the entity's {@code attacksJson} into engine {@link Attack}s,
     * pairing each attack with its Spanish name from {@code attacksJsonEs} by
     * index (the same positional merge {@code CardServiceImpl} uses for the card
     * browser). Non-Pokémon cards (no attacks) yield an empty list, never
     * {@code null}; cards without Spanish data keep {@code nameEs == null}.
     */
    private List<Attack> toAttacks(CardEntity entity) {
        String json = entity.getAttacksJson();
        if (json == null || json.isBlank()) {
            return List.of();
        }
        List<PokemonTcgAttackDto> dtos;
        try {
            dtos = objectMapper.readValue(json, new TypeReference<>() {});
        } catch (JsonProcessingException ex) {
            throw new IllegalStateException(
                    "Failed to parse attacksJson for card " + entity.getId(), ex);
        }
        List<TcgDexAttackDto> es = parseEsAttacks(entity);
        List<Attack> attacks = new ArrayList<>(dtos.size());
        for (int i = 0; i < dtos.size(); i++) {
            String nameEs = i < es.size() && es.get(i) != null ? es.get(i).name() : null;
            attacks.add(toAttack(dtos.get(i), nameEs));
        }
        return List.copyOf(attacks);
    }

    /**
     * Parses the entity's {@code attacksJsonEs} blob (TCGDex Spanish locale).
     * Missing or malformed data degrades gracefully to an empty list so a card
     * still loads with its English names.
     */
    private List<TcgDexAttackDto> parseEsAttacks(CardEntity entity) {
        String json = entity.getAttacksJsonEs();
        if (json == null || json.isBlank()) {
            return List.of();
        }
        try {
            return objectMapper.readValue(json, new TypeReference<>() {});
        } catch (JsonProcessingException ex) {
            return List.of();
        }
    }

    private Attack toAttack(PokemonTcgAttackDto dto, String nameEs) {
        List<ElementType> energyCost = dto.cost() == null
                ? List.of()
                : dto.cost().stream().map(ElementType::fromApi).toList();
        return Attack.builder()
                .name(dto.name())
                .nameEs(nameEs)
                .energyCost(energyCost)
                .baseDamage(parseBaseDamage(dto.damage()))
                .effectText(dto.text())
                .build();
    }

    /**
     * Extracts the numeric base damage from the API's free-form string
     * ({@code "30"}, {@code "30+"}, {@code "20×"}); effect-only attacks (blank or
     * no leading digits) have no base damage and map to {@code null}.
     */
    private Integer parseBaseDamage(String damage) {
        if (damage == null || damage.isBlank()) {
            return null;
        }
        Matcher matcher = LEADING_DAMAGE.matcher(damage.trim());
        return matcher.find() ? Integer.valueOf(matcher.group(1)) : null;
    }
}
