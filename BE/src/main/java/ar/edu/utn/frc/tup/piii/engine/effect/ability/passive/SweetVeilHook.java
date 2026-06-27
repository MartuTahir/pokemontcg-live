package ar.edu.utn.frc.tup.piii.engine.effect.ability.passive;

import ar.edu.utn.frc.tup.piii.engine.event.AbilityTriggeredEvent;
import ar.edu.utn.frc.tup.piii.engine.model.board.CardInPlay;
import ar.edu.utn.frc.tup.piii.engine.model.card.ElementType;
import ar.edu.utn.frc.tup.piii.engine.model.state.PlayerState;
import ar.edu.utn.frc.tup.piii.engine.model.status.StatusCondition;
import java.util.List;
import java.util.Objects;

/**
 * Slurpuff (xy1-95) — Sweet Veil.
 *
 * <p>While Slurpuff is in play on the owner's side:</p>
 * <ul>
 *   <li>The owner's Pokémon that have at least one Fairy Energy attached are
 *       immune to Special Conditions — any attempt to apply a condition is blocked.</li>
 *   <li>When Slurpuff enters play, existing Special Conditions are removed from
 *       owner Pokémon that currently have a Fairy Energy.</li>
 *   <li>When a Fairy Energy is attached to an owner Pokémon, any Special Conditions
 *       on that Pokémon are removed immediately.</li>
 * </ul>
 *
 * <p>The hook is registered on Slurpuff's card, so it only fires when Slurpuff is
 * actually in play. The registry iterates all board cards each time, so the hook is
 * not called when Slurpuff is in the hand, deck, or discard pile.</p>
 */
public class SweetVeilHook implements PassiveAbilityHook {

    public static final String ABILITY_NAME = "Sweet Veil";

    @Override
    public boolean blocksConditionOn(PassiveContext ctx, CardInPlay target, StatusCondition condition) {
        return hasFairyEnergy(target);
    }

    @Override
    public void onEnterPlay(PassiveContext ctx, CardInPlay self) {
        PlayerState ownerSide = ctx.getAttackerSide();
        if (ownerSide == null) {
            return;
        }
        sweepConditions(ownerSide, ctx);
    }

    @Override
    public void onEnergyAttached(PassiveContext ctx, CardInPlay target) {
        if (!hasFairyEnergy(target)) {
            return;
        }
        if (!target.getConditions().isEmpty()) {
            target.getConditions().clear();
            publishSweep(ctx, target, "Fairy Energy attached");
        }
    }

    // -------------------------------------------------------------------------

    private static boolean hasFairyEnergy(CardInPlay card) {
        if (card == null) {
            return false;
        }
        return card.getAttachedEnergies().stream()
                .anyMatch(e -> e.getElementType() == ElementType.FAIRY);
    }

    private void sweepConditions(PlayerState ownerSide, PassiveContext ctx) {
        sweep(ownerSide.getActivePokemon(), ctx);
        for (CardInPlay benched : ownerSide.getBench()) {
            sweep(benched, ctx);
        }
    }

    private void sweep(CardInPlay card, PassiveContext ctx) {
        if (card == null || !hasFairyEnergy(card) || card.getConditions().isEmpty()) {
            return;
        }
        card.getConditions().clear();
        publishSweep(ctx, card, "Slurpuff entered play");
    }

    private void publishSweep(PassiveContext ctx, CardInPlay target, String reason) {
        if (ctx.getEventPublisher() == null) {
            return;
        }
        String targetName = target.getCard() != null ? target.getCard().getName() : "Pokémon";
        ctx.getEventPublisher().publish(new AbilityTriggeredEvent(
                "Slurpuff", ABILITY_NAME,
                "Conditions removed from " + targetName + " (" + reason + ")"));
    }

    /**
     * Returns all owner Pokémon (active + bench) that have at least one Fairy Energy.
     * Used by callers who need to enumerate protected targets.
     */
    public static List<CardInPlay> fairyTargets(PlayerState side) {
        Objects.requireNonNull(side);
        java.util.stream.Stream<CardInPlay> active = side.getActivePokemon() != null
                ? java.util.stream.Stream.of(side.getActivePokemon())
                : java.util.stream.Stream.empty();
        return java.util.stream.Stream.concat(active, side.getBench().stream())
                .filter(Objects::nonNull)
                .filter(SweetVeilHook::hasFairyEnergy)
                .collect(java.util.stream.Collectors.toList());
    }
}
