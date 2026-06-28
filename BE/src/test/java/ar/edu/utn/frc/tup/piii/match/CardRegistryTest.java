package ar.edu.utn.frc.tup.piii.match;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import ar.edu.utn.frc.tup.piii.clients.pokemontcg.dto.PokemonTcgAttackDto;
import ar.edu.utn.frc.tup.piii.clients.tcgdex.dto.TcgDexAttackDto;
import ar.edu.utn.frc.tup.piii.engine.model.card.Ability;
import ar.edu.utn.frc.tup.piii.engine.model.card.AbilityType;
import ar.edu.utn.frc.tup.piii.engine.model.card.Attack;
import ar.edu.utn.frc.tup.piii.engine.model.card.Card;
import ar.edu.utn.frc.tup.piii.engine.model.card.CardType;
import ar.edu.utn.frc.tup.piii.engine.model.card.ElementType;
import ar.edu.utn.frc.tup.piii.entities.CardEntity;
import ar.edu.utn.frc.tup.piii.repositories.CardRepository;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.Spy;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class CardRegistryTest {

    @Mock
    private CardRepository cardRepository;

    @Spy
    private ObjectMapper objectMapper = new ObjectMapper();

    @InjectMocks
    private CardRegistry registry;

    /** Standalone mapper for building fixtures; never the injected spy, so it
     *  cannot be mistaken for nested stubbing inside a when(...) argument. */
    private final ObjectMapper fixtureMapper = new ObjectMapper();

    @Nested
    @DisplayName("Flyweight pool")
    class FlyweightPool {

        @Test
        void forIdReturnsSameInstanceOnRepeatedCalls() {
            when(cardRepository.findById("xy1-1")).thenReturn(Optional.of(venusaur("xy1-1")));

            Card first = registry.forId("xy1-1");
            Card second = registry.forId("xy1-1");

            assertThat(first).isSameAs(second);
            // Built once and cached: the second call must not re-query the repository.
            verify(cardRepository, times(1)).findById("xy1-1");
        }

        @Test
        void fromAndForIdShareTheCanonicalInstance() {
            CardEntity entity = venusaur("xy1-1");
            when(cardRepository.findById("xy1-1")).thenReturn(Optional.of(entity));

            Card viaId = registry.forId("xy1-1");
            Card viaEntity = registry.from(entity);

            assertThat(viaEntity).isSameAs(viaId);
        }

        @Test
        void fromCachesByIdWithoutHittingTheRepository() {
            CardEntity entity = venusaur("xy1-1");

            Card first = registry.from(entity);
            Card second = registry.from(entity);

            assertThat(first).isSameAs(second);
            verifyNoInteractions(cardRepository);
        }
    }

    @Nested
    @DisplayName("Field mapping")
    class FieldMapping {

        @Test
        void mapsCoreFields() {
            when(cardRepository.findById("xy1-1")).thenReturn(Optional.of(venusaur("xy1-1")));

            Card card = registry.forId("xy1-1");

            assertThat(card.getId()).isEqualTo("xy1-1");
            assertThat(card.getName()).isEqualTo("Venusaur");
            assertThat(card.getType()).isEqualTo(CardType.POKEMON_BASICO);
            assertThat(card.getEvolvesFrom()).isEqualTo("Ivysaur");
            assertThat(card.getElementType()).isEqualTo(ElementType.GRASS);
            assertThat(card.getHp()).isEqualTo(60);
            assertThat(card.getWeaknessType()).isEqualTo(ElementType.FIRE);
            assertThat(card.getResistanceType()).isEqualTo(ElementType.WATER);
            assertThat(card.getRetreatCost()).isEqualTo(2);
            assertThat(card.getImageUrl()).isEqualTo("https://images.pokemontcg.io/xy1/1.png");
        }
    }

    @Nested
    @DisplayName("Attack mapping")
    class AttackMapping {

        @Test
        void mapsAttacksFromJson() {
            when(cardRepository.findById("xy1-1")).thenReturn(Optional.of(venusaur("xy1-1")));

            Card card = registry.forId("xy1-1");

            assertThat(card.getAttacks()).hasSize(1);
            Attack attack = card.getAttacks().get(0);
            assertThat(attack.getName()).isEqualTo("Vine Whip");
            assertThat(attack.getEnergyCost())
                    .containsExactly(ElementType.GRASS, ElementType.COLORLESS);
            assertThat(attack.getBaseDamage()).isEqualTo(30); // "30+" -> 30
            assertThat(attack.getEffectText()).isEqualTo("Flip a coin.");
            assertThat(attack.getNameEs()).isNull(); // no attacksJsonEs on this fixture
        }

        @Test
        void mapsSpanishNameFromEsJsonByIndex() {
            CardEntity entity = venusaur("xy1-1");
            entity.setAttacksJsonEs(esJson(new TcgDexAttackDto("Látigo Cepa", "Lanza una moneda.")));
            when(cardRepository.findById("xy1-1")).thenReturn(Optional.of(entity));

            Card card = registry.forId("xy1-1");

            assertThat(card.getAttacks().get(0).getNameEs()).isEqualTo("Látigo Cepa");
        }

        @Test
        void attackWithoutMatchingEsEntryKeepsNullSpanishName() {
            CardEntity entity = venusaur("xy1-1");
            entity.setAttacksJson(attacksJson(
                    new PokemonTcgAttackDto("Vine Whip", List.of("Grass"), 1, "30+", "Flip a coin."),
                    new PokemonTcgAttackDto("Solar Beam", List.of("Grass"), 4, "60", "")));
            entity.setAttacksJsonEs(esJson(new TcgDexAttackDto("Látigo Cepa", "Lanza una moneda.")));
            when(cardRepository.findById("xy1-1")).thenReturn(Optional.of(entity));

            Card card = registry.forId("xy1-1");

            assertThat(card.getAttacks().get(0).getNameEs()).isEqualTo("Látigo Cepa");
            assertThat(card.getAttacks().get(1).getNameEs()).isNull(); // no ES entry at index 1
        }

        @Test
        void malformedEsJsonDegradesToNullSpanishName() {
            CardEntity entity = venusaur("xy1-1");
            entity.setAttacksJsonEs("{ not valid json");
            when(cardRepository.findById("xy1-1")).thenReturn(Optional.of(entity));

            Card card = registry.forId("xy1-1");

            assertThat(card.getAttacks().get(0).getName()).isEqualTo("Vine Whip");
            assertThat(card.getAttacks().get(0).getNameEs()).isNull();
        }

        @Test
        void effectOnlyAttackHasNullBaseDamage() {
            CardEntity entity = venusaur("xy1-1");
            entity.setAttacksJson(attacksJson(
                    new PokemonTcgAttackDto("Sleep Powder", List.of("Psychic"), 1, "", "Asleep.")));
            when(cardRepository.findById("xy1-1")).thenReturn(Optional.of(entity));

            Card card = registry.forId("xy1-1");

            assertThat(card.getAttacks().get(0).getBaseDamage()).isNull();
        }

        @Test
        void cardWithoutAttacksYieldsEmptyListNeverNull() {
            CardEntity energy = CardEntity.builder()
                    .id("xy1-133")
                    .name("Grass Energy")
                    .type(CardType.ENERGIA_BASICA)
                    .build(); // attacksJson stays null
            when(cardRepository.findById("xy1-133")).thenReturn(Optional.of(energy));

            Card card = registry.forId("xy1-133");

            assertThat(card.getAttacks()).isEmpty();
        }
    }

    @Nested
    @DisplayName("Ability mapping (T6 / S5/S8)")
    class AbilityMapping {

        @Test
        void toAbilitiesRoundTrip() throws Exception {
            // S5: serialize a classified ability → store in entity → from(entity) → ability intact.
            String abilitiesJson = fixtureMapper.writeValueAsString(List.of(
                    new java.util.LinkedHashMap<String, Object>() {{
                        put("name", "Mystical Fire");
                        put("text", "Discard a [R] Energy.");
                        put("abilityType", "ACTIVATED");
                    }}));
            CardEntity entity = venusaur("xy1-26");
            entity.setAbilitiesJson(abilitiesJson);
            when(cardRepository.findById("xy1-26")).thenReturn(Optional.of(entity));

            Card card = registry.forId("xy1-26");

            assertThat(card.getAbilities()).hasSize(1);
            Ability ability = card.getAbilities().get(0);
            assertThat(ability.getName()).isEqualTo("Mystical Fire");
            assertThat(ability.getText()).isEqualTo("Discard a [R] Energy.");
            assertThat(ability.getAbilityType()).isEqualTo(AbilityType.ACTIVATED);
        }

        @Test
        void nullAbilitiesJsonYieldsEmptyUnmodifiableList() {
            // S8: NULL abilities_json → List.of() with no NPE.
            CardEntity entity = CardEntity.builder()
                    .id("xy1-133")
                    .name("Grass Energy")
                    .type(CardType.ENERGIA_BASICA)
                    .abilitiesJson(null)
                    .build();
            when(cardRepository.findById("xy1-133")).thenReturn(Optional.of(entity));

            Card card = registry.forId("xy1-133");

            assertThat(card.getAbilities()).isNotNull().isEmpty();
            assertThatThrownBy(() -> card.getAbilities().add(
                    Ability.builder().name("x").text("y").abilityType(AbilityType.PASSIVE).build()))
                    .isInstanceOf(UnsupportedOperationException.class);
        }
    }

    @Nested
    @DisplayName("Unknown id")
    class UnknownId {

        @Test
        void unknownIdThrowsClearException() {
            when(cardRepository.findById("xy1-999")).thenReturn(Optional.empty());

            assertThatThrownBy(() -> registry.forId("xy1-999"))
                    .isInstanceOf(UnknownCardException.class)
                    .hasMessageContaining("xy1-999");
        }

        @Test
        void unknownIdIsNotCachedSoItCanRecover() {
            when(cardRepository.findById("xy1-999")).thenReturn(Optional.empty());

            assertThatThrownBy(() -> registry.forId("xy1-999"))
                    .isInstanceOf(UnknownCardException.class);
            assertThatThrownBy(() -> registry.forId("xy1-999"))
                    .isInstanceOf(UnknownCardException.class);
            // computeIfAbsent does not store a mapping when the builder throws.
            verify(cardRepository, times(2)).findById("xy1-999");
        }
    }

    // --- fixtures -----------------------------------------------------------

    private CardEntity venusaur(String id) {
        return CardEntity.builder()
                .id(id)
                .name("Venusaur")
                .type(CardType.POKEMON_BASICO)
                .evolvesFrom("Ivysaur")
                .elementType(ElementType.GRASS)
                .hp(60)
                .weaknessType(ElementType.FIRE)
                .resistanceType(ElementType.WATER)
                .retreatCost(2)
                .imageUrl("https://images.pokemontcg.io/xy1/1.png")
                .attacksJson(attacksJson(new PokemonTcgAttackDto(
                        "Vine Whip", List.of("Grass", "Colorless"), 2, "30+", "Flip a coin.")))
                .setCode("xy1")
                .build();
    }

    /** Serializes attacks the same way the importer (#15) persists them. */
    private String attacksJson(PokemonTcgAttackDto... attacks) {
        try {
            return fixtureMapper.writeValueAsString(List.of(attacks));
        } catch (JsonProcessingException ex) {
            throw new IllegalStateException("Failed to build test attacksJson", ex);
        }
    }

    /** Serializes the TCGDex Spanish attacks blob (#15) for fixtures. */
    private String esJson(TcgDexAttackDto... attacks) {
        try {
            return fixtureMapper.writeValueAsString(List.of(attacks));
        } catch (JsonProcessingException ex) {
            throw new IllegalStateException("Failed to build test attacksJsonEs", ex);
        }
    }
}
