package ar.edu.utn.frc.tup.piii.clients.pokemontcg;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import ar.edu.utn.frc.tup.piii.clients.pokemontcg.dto.PokemonTcgAbilityDto;
import ar.edu.utn.frc.tup.piii.clients.pokemontcg.dto.PokemonTcgAttackDto;
import ar.edu.utn.frc.tup.piii.clients.pokemontcg.dto.PokemonTcgCardDto;
import ar.edu.utn.frc.tup.piii.clients.pokemontcg.dto.PokemonTcgSetRefDto;
import ar.edu.utn.frc.tup.piii.clients.pokemontcg.dto.PokemonTcgTypeValueDto;
import ar.edu.utn.frc.tup.piii.engine.model.card.AbilityType;
import com.fasterxml.jackson.core.type.TypeReference;
import ar.edu.utn.frc.tup.piii.clients.tcgdex.TcgDexClient;
import ar.edu.utn.frc.tup.piii.engine.model.card.CardType;
import ar.edu.utn.frc.tup.piii.engine.model.card.ElementType;
import ar.edu.utn.frc.tup.piii.entities.CardEntity;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;

class PokemonTcgCardMapperTest {

    private PokemonTcgCardMapper mapper;
    private ObjectMapper objectMapper;

    @BeforeEach
    void setUp() {
        objectMapper = new ObjectMapper();
        TcgDexClient tcgDexClient = Mockito.mock(TcgDexClient.class);
        Mockito.when(tcgDexClient.fetchAttacks(Mockito.anyString())).thenReturn(List.of());
        mapper = new PokemonTcgCardMapper(objectMapper, tcgDexClient);
    }

    @Nested
    @DisplayName("CardType resolution")
    class TypeResolution {

        @Test
        void basicPokemonMapsToPokemonBasico() {
            PokemonTcgCardDto dto = pokemonBuilder("xy1-1", List.of("Basic")).build();
            assertThat(mapper.toEntity(dto).getType()).isEqualTo(CardType.POKEMON_BASICO);
        }

        @Test
        void stage1PokemonMapsToFase1() {
            PokemonTcgCardDto dto = pokemonBuilder("xy1-2", List.of("Stage 1")).build();
            assertThat(mapper.toEntity(dto).getType()).isEqualTo(CardType.POKEMON_FASE_1);
        }

        @Test
        void stage2PokemonMapsToFase2() {
            PokemonTcgCardDto dto = pokemonBuilder("xy1-3", List.of("Stage 2")).build();
            assertThat(mapper.toEntity(dto).getType()).isEqualTo(CardType.POKEMON_FASE_2);
        }

        @Test
        void basicAndExMapsToPokemonEx() {
            // Plain EX Pokémon (e.g. Xerneas-EX xy1-91) have subtypes ["Basic","EX"].
            PokemonTcgCardDto dto = pokemonBuilder("xy1-91", List.of("Basic", "EX")).build();
            assertThat(mapper.toEntity(dto).getType()).isEqualTo(CardType.POKEMON_EX);
        }

        @Test
        void megaAndExMapToMegaEx() {
            // Defensive: ensure all-caps "MEGA" still resolves correctly after case-insensitive fix.
            PokemonTcgCardDto dto = pokemonBuilder("xy1-2", List.of("MEGA", "EX"))
                    .evolvesFrom("Venusaur-EX").build();
            assertThat(mapper.toEntity(dto).getType()).isEqualTo(CardType.MEGA_EX);
        }

        @Test
        void megaExWithRealApiCasing_mapToMegaEx() {
            // #536 — pokemontcg.io v2 sends "Mega" (capital M only), not "MEGA".
            // The mapper must resolve ["Mega","EX"] to MEGA_EX, not POKEMON_EX.
            PokemonTcgCardDto dto = pokemonBuilder("xy1-13", List.of("Mega", "EX"))
                    .evolvesFrom("Charizard-EX").build();
            assertThat(mapper.toEntity(dto).getType()).isEqualTo(CardType.MEGA_EX);
        }

        @Test
        void megaExPreservesEvolvesFrom() {
            PokemonTcgCardDto dto = pokemonBuilder("xy1-2", List.of("MEGA", "EX"))
                    .evolvesFrom("Venusaur-EX").build();
            assertThat(mapper.toEntity(dto).getEvolvesFrom()).isEqualTo("Venusaur-EX");
        }

        @Test
        void megaAloneWithoutExThrows() {
            // "MEGA" without "EX" is not a valid combination in xy1.
            PokemonTcgCardDto dto = pokemonBuilder("x-1", List.of("MEGA")).build();
            assertThatThrownBy(() -> mapper.toEntity(dto))
                    .isInstanceOf(IllegalArgumentException.class)
                    .hasMessageContaining("Pok");
        }

        @Test
        void basicEnergyMapsToEnergiaBasica() {
            PokemonTcgCardDto dto = energyBuilder("xy1-133", List.of("Basic")).build();
            CardEntity entity = mapper.toEntity(dto);
            assertThat(entity.getType()).isEqualTo(CardType.ENERGIA_BASICA);
            assertThat(entity.getHp()).isNull();
            assertThat(entity.getAttacksJson()).isNull();
            // Element derived from the name ("Grass Energy" -> GRASS).
            assertThat(entity.getElementType()).isEqualTo(ElementType.GRASS);
        }

        @Test
        void specialEnergyMapsToEnergiaEspecial() {
            PokemonTcgCardDto dto = energyBuilder("xy1-132", List.of("Special")).build();
            assertThat(mapper.toEntity(dto).getType()).isEqualTo(CardType.ENERGIA_ESPECIAL);
        }

        @Test
        void itemTrainerMapsToEntrenadorObjeto() {
            PokemonTcgCardDto dto = trainerBuilder("xy1-120", List.of("Item")).build();
            assertThat(mapper.toEntity(dto).getType()).isEqualTo(CardType.ENTRENADOR_OBJETO);
        }

        @Test
        void supporterTrainerMapsToEntrenadorPartidario() {
            PokemonTcgCardDto dto = trainerBuilder("xy1-118", List.of("Supporter")).build();
            assertThat(mapper.toEntity(dto).getType()).isEqualTo(CardType.ENTRENADOR_PARTIDARIO);
        }

        @Test
        void stadiumTrainerMapsToEntrenadorEstadio() {
            PokemonTcgCardDto dto = trainerBuilder("xy1-125", List.of("Stadium")).build();
            assertThat(mapper.toEntity(dto).getType()).isEqualTo(CardType.ENTRENADOR_ESTADIO);
        }

        @Test
        void pokemonToolTrainerMapsToEntrenadorHerramienta() {
            PokemonTcgCardDto dto = trainerBuilder("xy1-126", List.of("Pokémon Tool")).build();
            assertThat(mapper.toEntity(dto).getType()).isEqualTo(CardType.ENTRENADOR_HERRAMIENTA);
        }

        @Test
        void unknownSupertypeThrows() {
            PokemonTcgCardDto dto = pokemonBuilder("x-1", List.of("Basic"))
                    .supertype("Unknown").build();
            assertThatThrownBy(() -> mapper.toEntity(dto))
                    .isInstanceOf(IllegalArgumentException.class)
                    .hasMessageContaining("Unknown supertype");
        }

        @Test
        void unknownPokemonSubtypeThrows() {
            PokemonTcgCardDto dto = pokemonBuilder("x-1", List.of("Unknown")).build();
            assertThatThrownBy(() -> mapper.toEntity(dto))
                    .isInstanceOf(IllegalArgumentException.class)
                    .hasMessageContaining("Pok");
        }

        @Test
        void unknownTrainerSubtypeThrows() {
            PokemonTcgCardDto dto = trainerBuilder("x-1", List.of("Mystery")).build();
            assertThatThrownBy(() -> mapper.toEntity(dto))
                    .isInstanceOf(IllegalArgumentException.class)
                    .hasMessageContaining("Trainer");
        }

        @Test
        void unknownEnergySubtypeThrows() {
            PokemonTcgCardDto dto = energyBuilder("x-1", List.of("Hyper")).build();
            assertThatThrownBy(() -> mapper.toEntity(dto))
                    .isInstanceOf(IllegalArgumentException.class)
                    .hasMessageContaining("Energy");
        }
    }

    @Nested
    @DisplayName("Field mapping")
    class FieldMapping {

        @Test
        void mapsCoreFields() {
            PokemonTcgCardDto dto = pokemonBuilder("xy1-1", List.of("Basic"))
                    .name("Weedle")
                    .hp("50")
                    .types(List.of("Grass"))
                    .number("1")
                    .convertedRetreatCost(1)
                    .images(new PokemonTcgCardDto.Images("small.png", "large.png"))
                    .build();

            CardEntity entity = mapper.toEntity(dto);

            assertThat(entity.getId()).isEqualTo("xy1-1");
            assertThat(entity.getName()).isEqualTo("Weedle");
            assertThat(entity.getElementType()).isEqualTo(ElementType.GRASS);
            assertThat(entity.getHp()).isEqualTo(50);
            assertThat(entity.getRetreatCost()).isEqualTo(1);
            assertThat(entity.getImageUrl()).isEqualTo("large.png");
            assertThat(entity.getSetCode()).isEqualTo("xy1");
            assertThat(entity.getCardNumber()).isEqualTo("1");
        }

        @Test
        void mapsEvolvesFromForEvolutionPokemon() {
            // Charmeleon evolves from Charmander; the chain must reach the entity
            // so the engine can resolve Evosoda (xy1-116).
            PokemonTcgCardDto dto = pokemonBuilder("xy1-18", List.of("Stage 1"))
                    .name("Charmeleon")
                    .evolvesFrom("Charmander")
                    .build();
            assertThat(mapper.toEntity(dto).getEvolvesFrom()).isEqualTo("Charmander");
        }

        @Test
        void basicPokemonHasNullEvolvesFrom() {
            PokemonTcgCardDto dto = pokemonBuilder("xy1-1", List.of("Basic")).build();
            assertThat(mapper.toEntity(dto).getEvolvesFrom()).isNull();
        }

        @Test
        void parsesHpAsInteger() {
            PokemonTcgCardDto dto = pokemonBuilder("xy1-1", List.of("Basic"))
                    .hp("130").build();
            assertThat(mapper.toEntity(dto).getHp()).isEqualTo(130);
        }

        @Test
        void unparseableHpThrows() {
            PokemonTcgCardDto dto = pokemonBuilder("xy1-1", List.of("Basic"))
                    .hp("abc").build();
            assertThatThrownBy(() -> mapper.toEntity(dto))
                    .isInstanceOf(IllegalArgumentException.class)
                    .hasMessageContaining("HP");
        }

        @Test
        void nullImagesProducesNullImageUrl() {
            PokemonTcgCardDto dto = pokemonBuilder("xy1-1", List.of("Basic"))
                    .images(null).build();
            assertThat(mapper.toEntity(dto).getImageUrl()).isNull();
        }

        @Test
        void blankIdRejected() {
            PokemonTcgCardDto dto = pokemonBuilder("", List.of("Basic")).build();
            assertThatThrownBy(() -> mapper.toEntity(dto))
                    .isInstanceOf(IllegalArgumentException.class)
                    .hasMessageContaining("id");
        }

        @Test
        void missingSetIdRejected() {
            PokemonTcgCardDto dto = pokemonBuilder("xy1-1", List.of("Basic"))
                    .set(new PokemonTcgSetRefDto(null)).build();
            assertThatThrownBy(() -> mapper.toEntity(dto))
                    .isInstanceOf(IllegalArgumentException.class)
                    .hasMessageContaining("set.id");
        }
    }

    @Nested
    @DisplayName("Attacks → JSON")
    class AttacksSerialization {

        @Test
        void serializesAttacksToJsonArray() throws Exception {
            PokemonTcgAttackDto attack = new PokemonTcgAttackDto(
                    "Bug Bite", List.of("Grass"), 1, "10", "");
            PokemonTcgCardDto dto = pokemonBuilder("xy1-1", List.of("Basic"))
                    .attacks(List.of(attack)).build();

            CardEntity entity = mapper.toEntity(dto);

            assertThat(entity.getAttacksJson()).isNotNull();
            // round-trip to confirm shape is preserved, no string-matching brittleness.
            List<?> reparsed = objectMapper.readValue(entity.getAttacksJson(), List.class);
            assertThat(reparsed).hasSize(1);
        }

        @Test
        void nullAttacksProduceNullJson() {
            PokemonTcgCardDto dto = pokemonBuilder("xy1-1", List.of("Basic"))
                    .attacks(null).build();
            assertThat(mapper.toEntity(dto).getAttacksJson()).isNull();
        }

        @Test
        void emptyAttacksProduceNullJson() {
            PokemonTcgCardDto dto = pokemonBuilder("xy1-1", List.of("Basic"))
                    .attacks(List.of()).build();
            assertThat(mapper.toEntity(dto).getAttacksJson()).isNull();
        }
    }

    @Nested
    @DisplayName("Weaknesses / resistances")
    class WeaknessAndResistance {

        @Test
        void singleWeaknessExtractsType() {
            PokemonTcgCardDto dto = pokemonBuilder("xy1-1", List.of("Basic"))
                    .weaknesses(List.of(new PokemonTcgTypeValueDto("Fire", "×2")))
                    .build();
            assertThat(mapper.toEntity(dto).getWeaknessType()).isEqualTo(ElementType.FIRE);
        }

        @Test
        void nullWeaknessesProduceNull() {
            PokemonTcgCardDto dto = pokemonBuilder("xy1-1", List.of("Basic"))
                    .weaknesses(null).build();
            assertThat(mapper.toEntity(dto).getWeaknessType()).isNull();
        }

        @Test
        void multipleWeaknessesTakeFirst() {
            // Defensive: xy1 never produces this, but the mapper must not crash if a
            // future set ships multi-weakness cards. Just take [0].
            PokemonTcgCardDto dto = pokemonBuilder("xy1-1", List.of("Basic"))
                    .weaknesses(List.of(
                            new PokemonTcgTypeValueDto("Fire", "×2"),
                            new PokemonTcgTypeValueDto("Water", "×2")))
                    .build();
            assertThat(mapper.toEntity(dto).getWeaknessType()).isEqualTo(ElementType.FIRE);
        }

        @Test
        void singleResistanceExtractsType() {
            PokemonTcgCardDto dto = pokemonBuilder("xy1-1", List.of("Basic"))
                    .resistances(List.of(new PokemonTcgTypeValueDto("Water", "-20")))
                    .build();
            assertThat(mapper.toEntity(dto).getResistanceType()).isEqualTo(ElementType.WATER);
        }

        @Test
        void nullResistancesProduceNull() {
            PokemonTcgCardDto dto = pokemonBuilder("xy1-1", List.of("Basic"))
                    .resistances(null).build();
            assertThat(mapper.toEntity(dto).getResistanceType()).isNull();
        }
    }

    @Nested
    @DisplayName("Element (elementType) resolution")
    class ElementResolution {

        @Test
        void pokemonElementComesFromApiTypes() {
            PokemonTcgCardDto dto = pokemonBuilder("xy1-1", List.of("Basic"))
                    .types(List.of("Water")).build();
            assertThat(mapper.toEntity(dto).getElementType()).isEqualTo(ElementType.WATER);
        }

        @Test
        void basicEnergyElementComesFromName() {
            PokemonTcgCardDto dto = energyBuilder("xy1-134", List.of("Basic"))
                    .name("Fire Energy").build();
            assertThat(mapper.toEntity(dto).getElementType()).isEqualTo(ElementType.FIRE);
        }

        @Test
        void specialEnergyHasNoElement() {
            PokemonTcgCardDto dto = energyBuilder("xy1-132", List.of("Special"))
                    .name("Double Colorless Energy").build();
            assertThat(mapper.toEntity(dto).getElementType()).isNull();
        }

        @Test
        void trainerHasNoElement() {
            PokemonTcgCardDto dto = trainerBuilder("xy1-120", List.of("Item")).build();
            assertThat(mapper.toEntity(dto).getElementType()).isNull();
        }

        @Test
        void unparseableBasicEnergyNameThrows() {
            PokemonTcgCardDto dto = energyBuilder("xy1-999", List.of("Basic"))
                    .name("Mystery Card").build();
            assertThatThrownBy(() -> mapper.toEntity(dto))
                    .isInstanceOf(IllegalArgumentException.class);
        }
    }

    @Nested
    @DisplayName("Abilities → JSON (T4/T5 / S1/S2)")
    class AbilitiesSerialization {

        @Test
        void nullAbilitiesOnDtoProducesNullAbilitiesJson() {
            // A card without abilities (e.g. xy1-1) must have null abilitiesJson, not
            // an empty JSON array. This mirrors the attacks_json null semantics.
            PokemonTcgCardDto dto = pokemonBuilder("xy1-1", List.of("Basic"))
                    .abilities(null)
                    .build();

            assertThat(mapper.toEntity(dto).getAbilitiesJson()).isNull();
        }

        @Test
        void emptyAbilitiesOnDtoProducesNullAbilitiesJson() {
            PokemonTcgCardDto dto = pokemonBuilder("xy1-1", List.of("Basic"))
                    .abilities(List.of())
                    .build();

            assertThat(mapper.toEntity(dto).getAbilitiesJson()).isNull();
        }

        @Test
        void dtoRoundTripPreservesAbilitiesField() {
            // PokemonTcgCardDto must deserialize abilities[] from JSON without NPE.
            PokemonTcgAbilityDto ability = new PokemonTcgAbilityDto("Mystical Fire",
                    "Discard a Fire energy.", "Ability");
            PokemonTcgCardDto dto = pokemonBuilder("xy1-26", List.of("Stage 2"))
                    .abilities(List.of(ability))
                    .build();

            // abilities field is present; deeper classification is T5's concern.
            assertThat(dto.abilities()).hasSize(1);
            assertThat(dto.abilities().get(0).name()).isEqualTo("Mystical Fire");
        }

        @Test
        void serializesKnownAbilityWithClassifiedAbilityType() throws Exception {
            // S5 (partial): toEntity() on xy1-26 with Mystical Fire stores a JSON blob
            // whose abilityType field is "ACTIVATED" (from the classification table).
            PokemonTcgAbilityDto ability = new PokemonTcgAbilityDto("Mystical Fire",
                    "Discard a [R] Energy.", "Ability");
            PokemonTcgCardDto dto = pokemonBuilder("xy1-26", List.of("Stage 2"))
                    .abilities(List.of(ability))
                    .build();

            String json = mapper.toEntity(dto).getAbilitiesJson();
            assertThat(json).isNotNull();
            List<?> parsed = objectMapper.readValue(json, new TypeReference<List<java.util.Map<String, Object>>>() {});
            assertThat(parsed).hasSize(1);
            @SuppressWarnings("unchecked")
            java.util.Map<String, Object> entry = (java.util.Map<String, Object>) parsed.get(0);
            assertThat(entry.get("name")).isEqualTo("Mystical Fire");
            assertThat(entry.get("abilityType")).isEqualTo("ACTIVATED");
        }

        @Test
        void unknownAbilityKeyThrowsIllegalState() {
            // D7: fail-fast for any ability not in the classification table.
            PokemonTcgAbilityDto unknownAbility = new PokemonTcgAbilityDto("Mystery Move",
                    "Unknown effect.", "Ability");
            PokemonTcgCardDto dto = pokemonBuilder("xy1-26", List.of("Stage 2"))
                    .abilities(List.of(unknownAbility))
                    .build();

            assertThatThrownBy(() -> mapper.toEntity(dto))
                    .isInstanceOf(IllegalStateException.class)
                    .hasMessageContaining("Unclassified ability");
        }
    }

    @Nested
    @DisplayName("Classification table SSOT (T5/T10 / S1)")
    class ClassificationTableSsot {

        @Test
        void tableHasExactlyTwelveEntries() {
            // R3: 12 locked XY1 abilities (10 original + xy1-93 Fairy Transfer + xy1-103 Drive Off, #545).
            assertThat(PokemonTcgCardMapper.ABILITY_TYPE_CLASSIFICATION_TABLE).hasSize(12);
        }

        @Test
        void allActivatedAbilitiesClassifiedCorrectly() {
            var table = PokemonTcgCardMapper.ABILITY_TYPE_CLASSIFICATION_TABLE;
            assertThat(table.get("xy1-26|Mystical Fire")).isEqualTo(AbilityType.ACTIVATED);
            assertThat(table.get("xy1-41|Water Shuriken")).isEqualTo(AbilityType.ACTIVATED);
            assertThat(table.get("xy1-74|Upside-Down Evolution")).isEqualTo(AbilityType.ACTIVATED);
            assertThat(table.get("xy1-85|Stance Change")).isEqualTo(AbilityType.ACTIVATED);
            assertThat(table.get("xy1-86|Stance Change")).isEqualTo(AbilityType.ACTIVATED);
            // #545 — Fairy Transfer moves Fairy energies between own Pokémon during the turn.
            assertThat(table.get("xy1-93|Fairy Transfer")).isEqualTo(AbilityType.ACTIVATED);
            // #545 — Drive Off forces the opponent to switch their Active Pokémon.
            assertThat(table.get("xy1-103|Drive Off")).isEqualTo(AbilityType.ACTIVATED);
        }

        @Test
        void allPassiveAbilitiesClassifiedCorrectly() {
            var table = PokemonTcgCardMapper.ABILITY_TYPE_CLASSIFICATION_TABLE;
            assertThat(table.get("xy1-14|Spiky Shield")).isEqualTo(AbilityType.PASSIVE);
            assertThat(table.get("xy1-44|Destiny Burst")).isEqualTo(AbilityType.PASSIVE);
            assertThat(table.get("xy1-55|Forest's Curse")).isEqualTo(AbilityType.PASSIVE);
            assertThat(table.get("xy1-95|Sweet Veil")).isEqualTo(AbilityType.PASSIVE);
            assertThat(table.get("xy1-114|Fur Coat")).isEqualTo(AbilityType.PASSIVE);
        }
    }

    @Nested
    @DisplayName("Spanish image URL (TCGDex)")
    class SpanishImageUrl {

        @Test
        void buildsCorrectTcgDexUrl() {
            PokemonTcgCardDto dto = pokemonBuilder("xy1-1", List.of("Basic"))
                    .set(new PokemonTcgSetRefDto("xy1")).number("1").build();
            assertThat(mapper.toEntity(dto).getImageUrlEs())
                    .isEqualTo("https://assets.tcgdex.net/es/xy/xy1/1/high.webp");
        }

        @Test
        void nullCardNumberProducesNullImageUrlEs() {
            PokemonTcgCardDto dto = pokemonBuilder("xy1-1", List.of("Basic"))
                    .number(null).build();
            assertThat(mapper.toEntity(dto).getImageUrlEs()).isNull();
        }
    }

    // --- builders -----------------------------------------------------------

    private static DtoBuilder pokemonBuilder(String id, List<String> subtypes) {
        return new DtoBuilder(id, "Pokémon", subtypes).hp("50").types(List.of("Grass"));
    }

    private static DtoBuilder trainerBuilder(String id, List<String> subtypes) {
        return new DtoBuilder(id, "Trainer", subtypes);
    }

    private static DtoBuilder energyBuilder(String id, List<String> subtypes) {
        // Basic energies are named "<Element> Energy"; the element is derived from it.
        return new DtoBuilder(id, "Energy", subtypes).name("Grass Energy");
    }

    /** Tiny test-only builder; production code uses Lombok on the entity. */
    private static final class DtoBuilder {
        private final String id;
        private String supertype;
        private final List<String> subtypes;
        private String name = "Test Card";
        private String evolvesFrom;
        private String hp;
        private List<String> types;
        private List<PokemonTcgAttackDto> attacks;
        private List<PokemonTcgAbilityDto> abilities;
        private List<PokemonTcgTypeValueDto> weaknesses;
        private List<PokemonTcgTypeValueDto> resistances;
        private Integer convertedRetreatCost;
        private PokemonTcgCardDto.Images images;
        private PokemonTcgSetRefDto set = new PokemonTcgSetRefDto("xy1");
        private String number = "1";

        DtoBuilder(String id, String supertype, List<String> subtypes) {
            this.id = id;
            this.supertype = supertype;
            this.subtypes = subtypes;
        }

        DtoBuilder supertype(String v) { this.supertype = v; return this; }
        DtoBuilder name(String v) { this.name = v; return this; }
        DtoBuilder evolvesFrom(String v) { this.evolvesFrom = v; return this; }
        DtoBuilder hp(String v) { this.hp = v; return this; }
        DtoBuilder types(List<String> v) { this.types = v; return this; }
        DtoBuilder attacks(List<PokemonTcgAttackDto> v) { this.attacks = v; return this; }
        DtoBuilder abilities(List<PokemonTcgAbilityDto> v) { this.abilities = v; return this; }
        DtoBuilder weaknesses(List<PokemonTcgTypeValueDto> v) { this.weaknesses = v; return this; }
        DtoBuilder resistances(List<PokemonTcgTypeValueDto> v) { this.resistances = v; return this; }
        DtoBuilder convertedRetreatCost(Integer v) { this.convertedRetreatCost = v; return this; }
        DtoBuilder images(PokemonTcgCardDto.Images v) { this.images = v; return this; }
        DtoBuilder set(PokemonTcgSetRefDto v) { this.set = v; return this; }
        DtoBuilder number(String v) { this.number = v; return this; }

        PokemonTcgCardDto build() {
            return new PokemonTcgCardDto(id, name, supertype, subtypes, evolvesFrom, hp,
                    types, attacks, abilities, weaknesses, resistances, convertedRetreatCost,
                    images, set, number);
        }
    }
}
