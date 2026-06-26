package ar.edu.utn.frc.tup.piii.engine.knockout;

import ar.edu.utn.frc.tup.piii.engine.model.board.CardInPlay;
import ar.edu.utn.frc.tup.piii.engine.model.card.Card;
import ar.edu.utn.frc.tup.piii.engine.model.state.GameState;
import ar.edu.utn.frc.tup.piii.engine.model.state.Player;
import ar.edu.utn.frc.tup.piii.engine.model.state.PlayerState;
import java.util.ArrayList;
import java.util.EnumSet;
import java.util.List;
import java.util.ListIterator;
import java.util.Objects;
import java.util.Set;

/**
 * Default {@link KnockoutResolver}, encoding the KO aftermath of RF-01d/RF-01f.
 *
 * <p>Plain POJO (the engine must not depend on Spring stereotypes —
 * {@code EngineIsolationArchTest}). For each player it resolves Bench KOs first,
 * then the Active, so a board with several simultaneous KOs (relevant to the
 * sudden-death tie-break, RF-01f) is handled in one pass.</p>
 *
 * <h2>Rules</h2>
 * <ul>
 *   <li>A Pokémon is KO'd when {@code damageCounters * 10 >= card.hp} (RF-01d).</li>
 *   <li>The KO'd Pokémon, its attached Energies and its Tool go to its owner's
 *       discard pile.</li>
 *   <li>The <strong>opponent</strong> of the KO'd Pokémon's owner takes one prize
 *       (RF-01f) — symmetric, so a self-inflicted KO (e.g. poison) still rewards
 *       the opponent.</li>
 *   <li>If the Active is KO'd and the owner still has a Bench, choosing the new
 *       Active is left to the player (reported via {@link KnockoutOutcome}).</li>
 * </ul>
 */
public class DefaultKnockoutResolver implements KnockoutResolver {

    /** Each damage counter equals 10 HP (RF-01c/RF-01d). */
    private static final int HP_PER_COUNTER = 10;

    @Override
    public KnockoutOutcome resolve(GameState state) {
        List<KnockoutEvent> knockouts = new ArrayList<>();
        Set<Player> awaitingReplacement = EnumSet.noneOf(Player.class);

        for (Player owner : Player.values()) {
            PlayerState board = state.getPlayers().get(owner);
            if (board == null) {
                continue;
            }
            resolveBench(owner, board, state, knockouts);
            resolveActive(owner, board, state, knockouts, awaitingReplacement);
        }
        return new KnockoutOutcome(List.copyOf(knockouts), awaitingReplacement);
    }

    private void resolveBench(Player owner, PlayerState board, GameState state,
                              List<KnockoutEvent> knockouts) {
        ListIterator<CardInPlay> bench = board.getBench().listIterator();
        while (bench.hasNext()) {
            CardInPlay pokemon = bench.next();
            if (pokemon == null) continue;
            if (isKnockedOut(pokemon)) {
                bench.set(null);
                discard(board, pokemon);
                boolean prizeTaken = takePrize(owner.opponent(), state);
                knockouts.add(new KnockoutEvent(owner, pokemon.getCard(), false, prizeTaken));
            }
        }
    }

    private void resolveActive(Player owner, PlayerState board, GameState state,
                               List<KnockoutEvent> knockouts, Set<Player> awaitingReplacement) {
        CardInPlay active = board.getActivePokemon();
        if (active == null || !isKnockedOut(active)) {
            return;
        }
        board.setActivePokemon(null);
        discard(board, active);
        boolean prizeTaken = takePrize(owner.opponent(), state);
        knockouts.add(new KnockoutEvent(owner, active.getCard(), true, prizeTaken));

        // A new Active is owed only if there is a Bench Pokémon to promote; with an
        // empty Bench the player simply has no Pokémon left (VictoryConditionChecker
        // will report OPPONENT_NO_POKEMON, RF-01f).
        if (board.getBench().stream().anyMatch(Objects::nonNull)) {
            awaitingReplacement.add(owner);
        }
    }

    /** Sends the Pokémon, its attached Energies and its Tool to the owner's discard pile. */
    private void discard(PlayerState owner, CardInPlay pokemon) {
        List<Card> discardPile = owner.getDiscardPile();
        if (pokemon.getCard() != null) {
            discardPile.add(pokemon.getCard());
        }
        discardPile.addAll(pokemon.getAttachedEnergies());
        if (pokemon.getAttachedTool() != null) {
            discardPile.add(pokemon.getAttachedTool());
        }
    }

    /**
     * The taker draws one Prize card into hand (RF-01f).
     *
     * @return {@code true} if a prize was taken, {@code false} if none were left
     */
    private boolean takePrize(Player taker, GameState state) {
        PlayerState board = state.getPlayers().get(taker);
        if (board == null || board.getPrizeCards().isEmpty()) {
            return false;
        }
        Card prize = board.getPrizeCards().remove(0);
        board.getHand().add(prize);
        return true;
    }

    /** A Pokémon is Knocked Out when its damage counters reach its printed HP (RF-01d). */
    private boolean isKnockedOut(CardInPlay pokemon) {
        Integer hp = pokemon.getCard() != null ? pokemon.getCard().getHp() : null;
        return hp != null && pokemon.getDamageCounters() * HP_PER_COUNTER >= hp;
    }
}
