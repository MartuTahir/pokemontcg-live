package ar.edu.utn.frc.tup.piii.engine.effect.ability.passive;

import ar.edu.utn.frc.tup.piii.engine.model.board.CardInPlay;
import ar.edu.utn.frc.tup.piii.engine.model.card.Ability;
import ar.edu.utn.frc.tup.piii.engine.model.card.AbilityType;
import ar.edu.utn.frc.tup.piii.engine.model.state.PlayerState;
import ar.edu.utn.frc.tup.piii.engine.model.status.StatusCondition;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;

/**
 * Registry of {@link PassiveAbilityHook} implementations, keyed by ability name.
 *
 * <p>When an engine component needs to check passives, it obtains the relevant
 * {@link CardInPlay} instances, reads each card's {@code abilities} (filtered to
 * {@link AbilityType#PASSIVE}), and looks up the matching hook here. Unknown
 * ability names are silently ignored (no-op), so unregistered abilities have zero
 * effect.</p>
 *
 * <p>The convenience fire/check methods encapsulate the iteration logic used at
 * each hook-point, keeping that logic out of callers (AttackProcessor,
 * CalculateDamageHandler, etc.).</p>
 */
public class PassiveAbilityRegistry {

    private final Map<String, PassiveAbilityHook> hooks;

    public PassiveAbilityRegistry(Map<String, PassiveAbilityHook> hooks) {
        this.hooks = Map.copyOf(hooks);
    }

    /** Looks up the hook for a single ability name; empty if not registered. */
    public Optional<PassiveAbilityHook> find(String abilityName) {
        return Optional.ofNullable(hooks.get(abilityName));
    }

    /**
     * Returns all hooks registered for the PASSIVE abilities of a single {@link CardInPlay}.
     * Cards with no abilities or no registered abilities return an empty list.
     */
    public List<PassiveAbilityHook> hooksFor(CardInPlay card) {
        if (card == null || card.getCard() == null) {
            return List.of();
        }
        List<Ability> abilities = card.getCard().getAbilities();
        if (abilities == null || abilities.isEmpty()) {
            return List.of();
        }
        List<PassiveAbilityHook> result = new ArrayList<>();
        for (Ability ability : abilities) {
            if (ability.getAbilityType() == AbilityType.PASSIVE) {
                PassiveAbilityHook hook = hooks.get(ability.getName());
                if (hook != null) {
                    result.add(hook);
                }
            }
        }
        return result;
    }

    /**
     * Returns all passive hooks registered for any Pokémon currently in play on the
     * given {@link PlayerState} (active + bench). Used when iterating a full side.
     */
    public List<PassiveAbilityHook> hooksForSide(PlayerState ps) {
        if (ps == null) {
            return List.of();
        }
        List<PassiveAbilityHook> result = new ArrayList<>();
        result.addAll(hooksFor(ps.getActivePokemon()));
        for (CardInPlay benched : ps.getBench()) {
            result.addAll(hooksFor(benched));
        }
        return result;
    }

    // -------------------------------------------------------------------------
    // Convenience fire / check methods
    // -------------------------------------------------------------------------

    /**
     * Fires {@link PassiveAbilityHook#onDefenderTookDamage} for all passive hooks
     * registered on {@code defender}.
     */
    public void fireOnDefenderTookDamage(PassiveContext ctx, CardInPlay defender) {
        for (PassiveAbilityHook hook : hooksFor(defender)) {
            hook.onDefenderTookDamage(ctx);
        }
    }

    /**
     * Calls {@link PassiveAbilityHook#adjustIncomingDamage} for all passive hooks
     * on {@code defender}, folding each adjustment into the running damage value.
     */
    public int adjustIncomingDamage(PassiveContext ctx, CardInPlay defender, int damage) {
        for (PassiveAbilityHook hook : hooksFor(defender)) {
            damage = hook.adjustIncomingDamage(ctx, damage);
        }
        return damage;
    }

    /**
     * Returns {@code true} if any passive hook on {@code opponentActive} blocks an
     * Item play by the actor.
     */
    public boolean blocksOpponentItem(PassiveContext ctx, CardInPlay opponentActive) {
        for (PassiveAbilityHook hook : hooksFor(opponentActive)) {
            if (hook.blocksOpponentItem(ctx)) {
                return true;
            }
        }
        return false;
    }

    /**
     * Returns {@code true} if any passive hook registered on any card in {@code ownerSide}
     * blocks the given {@link StatusCondition} from being applied to {@code target}.
     */
    public boolean blocksConditionOn(PassiveContext ctx, PlayerState ownerSide,
                                     CardInPlay target, StatusCondition condition) {
        Objects.requireNonNull(condition);
        for (PassiveAbilityHook hook : hooksForSide(ownerSide)) {
            if (hook.blocksConditionOn(ctx, target, condition)) {
                return true;
            }
        }
        return false;
    }

    /**
     * Fires {@link PassiveAbilityHook#onEnterPlay} for all passive hooks on
     * {@code entering} (the card that just came into play).
     */
    public void fireOnEnterPlay(PassiveContext ctx, CardInPlay entering) {
        for (PassiveAbilityHook hook : hooksFor(entering)) {
            hook.onEnterPlay(ctx, entering);
        }
    }

    /**
     * Fires {@link PassiveAbilityHook#onEnergyAttached} on all passive hooks registered
     * on any card in {@code ownerSide}. Called after an energy is attached to {@code target}.
     */
    public void fireOnEnergyAttached(PassiveContext ctx, PlayerState ownerSide, CardInPlay target) {
        for (PassiveAbilityHook hook : hooksForSide(ownerSide)) {
            hook.onEnergyAttached(ctx, target);
        }
    }
}
