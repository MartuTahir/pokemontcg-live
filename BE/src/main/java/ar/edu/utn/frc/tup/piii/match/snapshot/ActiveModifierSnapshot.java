package ar.edu.utn.frc.tup.piii.match.snapshot;

import ar.edu.utn.frc.tup.piii.engine.model.state.Player;
import com.fasterxml.jackson.annotation.JsonSubTypes;
import com.fasterxml.jackson.annotation.JsonTypeInfo;

@JsonTypeInfo(
    use = JsonTypeInfo.Id.NAME,
    include = JsonTypeInfo.As.PROPERTY,
    property = "type"
)
@JsonSubTypes({
    @JsonSubTypes.Type(value = ActiveModifierSnapshot.PreventDamageSnapshot.class, name = "PREVENT_DAMAGE"),
    @JsonSubTypes.Type(value = ActiveModifierSnapshot.DamageReductionSnapshot.class, name = "DAMAGE_REDUCTION"),
    @JsonSubTypes.Type(value = ActiveModifierSnapshot.DisableAttackSnapshot.class, name = "DISABLE_ATTACK"),
    @JsonSubTypes.Type(value = ActiveModifierSnapshot.DisableRetreatSnapshot.class, name = "DISABLE_RETREAT"),
    @JsonSubTypes.Type(value = ActiveModifierSnapshot.DisableAbilitySnapshot.class, name = "DISABLE_ABILITY"),
    @JsonSubTypes.Type(value = ActiveModifierSnapshot.ReuseLockSnapshot.class, name = "REUSE_LOCK"),
    @JsonSubTypes.Type(value = ActiveModifierSnapshot.ParryOnAttackSnapshot.class, name = "PARRY_ON_ATTACK")
})
public sealed interface ActiveModifierSnapshot {

    int turnsRemaining();
    Player owner();

    record PreventDamageSnapshot(Player owner, int turnsRemaining) implements ActiveModifierSnapshot {}
    record DamageReductionSnapshot(int amount, Player owner, int turnsRemaining) implements ActiveModifierSnapshot {}
    record DisableAttackSnapshot(Player owner, int turnsRemaining) implements ActiveModifierSnapshot {}
    record DisableRetreatSnapshot(Player owner, int turnsRemaining) implements ActiveModifierSnapshot {}
    record DisableAbilitySnapshot(Player owner, int turnsRemaining) implements ActiveModifierSnapshot {}
    record ReuseLockSnapshot(String attackName, Player owner, int turnsRemaining) implements ActiveModifierSnapshot {}
    record ParryOnAttackSnapshot(Player owner, int turnsRemaining) implements ActiveModifierSnapshot {}
}
