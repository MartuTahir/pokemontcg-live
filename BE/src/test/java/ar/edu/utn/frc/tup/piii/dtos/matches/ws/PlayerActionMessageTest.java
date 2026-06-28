package ar.edu.utn.frc.tup.piii.dtos.matches.ws;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;

/**
 * Contract lock for {@link PlayerActionMessage.UseAbility}: picker fields must be present
 * and the two-arg compat constructor must default them to null (#505).
 */
class PlayerActionMessageTest {

    @Test
    void useAbilityDeserializesWithNullTargetsAndHandDiscardCardId() {
        BoardPositionDto source = new BoardPositionDto(BoardPositionDto.SlotDto.ACTIVE, -1);

        PlayerActionMessage.UseAbility msg = new PlayerActionMessage.UseAbility(source, "Water Shuriken");

        assertThat(msg.source()).isEqualTo(source);
        assertThat(msg.abilityId()).isEqualTo("Water Shuriken");
        assertThat(msg.targets()).isNull();
        assertThat(msg.handDiscardCardId()).isNull();
    }

    @Test
    void useAbilityFourArgConstructorCarriesPickers() {
        BoardPositionDto source = new BoardPositionDto(BoardPositionDto.SlotDto.ACTIVE, -1);
        TargetRefDto target = new TargetRefDto(2, new BoardPositionDto(BoardPositionDto.SlotDto.ACTIVE, -1));

        PlayerActionMessage.UseAbility msg = new PlayerActionMessage.UseAbility(
                source, "Water Shuriken", java.util.List.of(target), "energy-1");

        assertThat(msg.targets()).containsExactly(target);
        assertThat(msg.handDiscardCardId()).isEqualTo("energy-1");
    }
}
