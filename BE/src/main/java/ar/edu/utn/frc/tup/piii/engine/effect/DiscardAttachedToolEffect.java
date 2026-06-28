package ar.edu.utn.frc.tup.piii.engine.effect;

import ar.edu.utn.frc.tup.piii.engine.damage.AttackContext;
import ar.edu.utn.frc.tup.piii.engine.event.MatchEventPublisher;
import ar.edu.utn.frc.tup.piii.engine.event.ToolDiscardedEvent;
import ar.edu.utn.frc.tup.piii.engine.model.board.CardInPlay;
import ar.edu.utn.frc.tup.piii.engine.model.card.Card;
import ar.edu.utn.frc.tup.piii.engine.model.state.PlayerState;

/**
 * Cancel-modifier strategy (RF-01c step 5) that discards the Tool card attached
 * to a target Pokémon before damage is computed. Covers XY1 attacks whose text
 * reads "Before doing damage, discard any Tool card attached to your opponent's
 * Active Pokémon" — Skarmory-EX's "Joust" (xy1-80) being the canonical case.
 *
 * <p>This effect overrides {@link #applyCancelModifiers} (step 5), NOT
 * {@code applyPostDamage}, because the card text says "Before doing damage" —
 * the Tool must be gone before the damage step so that Tool-based modifiers
 * (e.g. Muscle Band) no longer apply during step 6.</p>
 *
 * <p>Only {@link Target#DEFENDER} is supported in the current XY1 set. If the
 * target Pokémon has no Tool attached, or if either the resolved Pokémon or its
 * owning {@link PlayerState} is {@code null}, the effect is a no-op.</p>
 */
public final class DiscardAttachedToolEffect implements AttackEffectStrategy {

    private final MatchEventPublisher events;
    private final Target target;

    public DiscardAttachedToolEffect(Target target) {
        this(null, target);
    }

    public DiscardAttachedToolEffect(MatchEventPublisher events, Target target) {
        this.events = events;
        this.target = target;
    }

    @Override
    public void applyCancelModifiers(AttackContext ctx) {
        Resolved resolved = resolve(ctx);
        CardInPlay pokemon = resolved.pokemon();
        PlayerState ownerSide = resolved.side();
        if (pokemon == null || ownerSide == null) {
            return;
        }
        Card tool = pokemon.getAttachedTool();
        if (tool == null) {
            return;
        }
        pokemon.setAttachedTool(null);
        ownerSide.getDiscardPile().add(tool);
        if (events != null) {
            events.publish(new ToolDiscardedEvent(ctx.getAttackerOwner(), pokemon.getCard(), tool.getName()));
        }
    }

    /**
     * Resolves the targeted Pokémon together with its owning {@link PlayerState}
     * in a single pass, so unsupported targets are rejected exactly once.
     */
    private Resolved resolve(AttackContext ctx) {
        return switch (target) {
            case DEFENDER -> new Resolved(ctx.getDefender(), ctx.getDefenderSide());
            case ATTACKER -> new Resolved(ctx.getAttacker(), ctx.getAttackerSide());
            default -> throw new IllegalArgumentException(
                    "DiscardAttachedToolEffect does not accept target " + target);
        };
    }

    /** The Pokémon a target maps to plus the {@link PlayerState} that owns it. */
    private record Resolved(CardInPlay pokemon, PlayerState side) {
    }
}
