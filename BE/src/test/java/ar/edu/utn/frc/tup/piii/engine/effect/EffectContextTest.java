package ar.edu.utn.frc.tup.piii.engine.effect;

import static org.assertj.core.api.Assertions.assertThat;

import ar.edu.utn.frc.tup.piii.engine.action.BoardPosition;
import ar.edu.utn.frc.tup.piii.engine.action.TargetRef;
import ar.edu.utn.frc.tup.piii.engine.model.board.CardInPlay;
import ar.edu.utn.frc.tup.piii.engine.model.card.Card;
import ar.edu.utn.frc.tup.piii.engine.model.state.GameState;
import ar.edu.utn.frc.tup.piii.engine.model.state.Player;
import ar.edu.utn.frc.tup.piii.engine.model.state.PlayerState;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/**
 * Target-passing contract of #101: the {@link EffectContext} carries the
 * player's chosen {@link TargetRef}s into an effect's {@code apply}, and
 * resolves them against the {@link GameState} board (Active or Bench slot of
 * either side). Resolution is best-effort: anything missing resolves to empty,
 * never throws — target legality is the RuleValidator's job (#59).
 */
class EffectContextTest {

    @Test
    @DisplayName("#101 — sin targets: none() comparte instancia y no tiene primario")
    void none_hasNoTargets() {
        assertThat(EffectContext.none().targets()).isEmpty();
        assertThat(EffectContext.none().primaryTarget()).isEmpty();
        assertThat(EffectContext.none()).isSameAs(EffectContext.none());
    }

    @Test
    @DisplayName("#101 — of(...) expone los targets en orden y el primero como primario")
    void of_exposesTargetsInOrder() {
        TargetRef first = TargetRef.active(Player.ONE);
        TargetRef second = TargetRef.bench(Player.TWO, 1);

        EffectContext context = EffectContext.of(first, second);

        assertThat(context.targets()).containsExactly(first, second);
        assertThat(context.primaryTarget()).contains(first);
    }

    @Test
    @DisplayName("#101 — lista null se normaliza a vacía (payload transport-friendly)")
    void nullTargets_normalizeToEmpty() {
        EffectContext context = new EffectContext(null, null, List.of(), null, null);

        assertThat(context.targets()).isEmpty();
    }

    @Test
    @DisplayName("#101 — resuelve el Activo del lado indicado")
    void resolvePrimary_findsActive() {
        CardInPlay active = pokemon("xy1-1");
        GameState state = boardWith(playerWith(active), playerWith(null));

        EffectContext context = EffectContext.of(TargetRef.active(Player.ONE));

        assertThat(context.resolvePrimary(state)).contains(active);
    }

    @Test
    @DisplayName("#101 — resuelve un slot de Banca por índice, de cualquier lado")
    void resolvePrimary_findsBenchSlotOfEitherSide() {
        CardInPlay benched = pokemon("xy1-2");
        PlayerState rival = playerWith(pokemon("xy1-9"));
        rival.getBench().add(benched);
        GameState state = boardWith(playerWith(null), rival);

        EffectContext context = EffectContext.of(TargetRef.bench(Player.TWO, 0));

        assertThat(context.resolvePrimary(state)).contains(benched);
    }

    @Test
    @DisplayName("#101 — target inexistente (índice fuera de rango, sin Activo): empty, nunca explota")
    void resolvePrimary_missingTargets_resolveEmpty() {
        GameState state = boardWith(playerWith(null), playerWith(null));

        assertThat(EffectContext.of(TargetRef.active(Player.ONE)).resolvePrimary(state))
                .as("lado sin Activo")
                .isEmpty();
        assertThat(EffectContext.of(TargetRef.bench(Player.ONE, 5)).resolvePrimary(state))
                .as("índice de banca fuera de rango")
                .isEmpty();
        assertThat(EffectContext.none().resolvePrimary(state))
                .as("sin target primario")
                .isEmpty();
    }

    @Test
    @DisplayName("#505 — forAbility populates handDiscardCardId and abilitySource; targets normalised")
    void forAbility_populatesFields() {
        TargetRef target = TargetRef.active(Player.TWO);
        BoardPosition source = BoardPosition.active();

        EffectContext ctx = EffectContext.forAbility(List.of(target), "energy-id", source);

        assertThat(ctx.targets()).containsExactly(target);
        assertThat(ctx.handDiscardTarget()).contains("energy-id");
        assertThat(ctx.abilitySource()).contains(source);
    }

    @Test
    @DisplayName("#505 — existing factories return null for new handDiscardCardId and abilitySource fields")
    void existingFactoriesReturnNullForNewFields() {
        EffectContext none = EffectContext.none();
        EffectContext ofCtx = EffectContext.of(TargetRef.active(Player.ONE));

        assertThat(none.handDiscardTarget()).isEmpty();
        assertThat(none.abilitySource()).isEmpty();
        assertThat(ofCtx.handDiscardTarget()).isEmpty();
        assertThat(ofCtx.abilitySource()).isEmpty();
    }

    @Test
    @DisplayName("#505 — resolveHandDiscardCard finds card by id in current player's hand")
    void resolveHandDiscardCard_findsCardInHand() {
        Card energy = Card.builder().id("energy-1").name("Water Energy").build();
        PlayerState board = PlayerState.builder()
                .hand(new ArrayList<>(List.of(energy)))
                .build();
        Map<Player, PlayerState> players = new EnumMap<>(Player.class);
        players.put(Player.ONE, board);
        players.put(Player.TWO, playerWith(null));
        GameState state = GameState.builder().players(players).currentPlayer(Player.ONE).build();

        EffectContext ctx = EffectContext.forAbility(List.of(), "energy-1", BoardPosition.active());

        assertThat(ctx.resolveHandDiscardCard(state)).contains(energy);
    }

    // ----- helpers -----

    private static CardInPlay pokemon(String id) {
        return CardInPlay.builder().card(Card.builder().id(id).build()).build();
    }

    private static PlayerState playerWith(CardInPlay active) {
        return PlayerState.builder()
                .activePokemon(active)
                .bench(new ArrayList<>())
                .build();
    }

    private static GameState boardWith(PlayerState one, PlayerState two) {
        Map<Player, PlayerState> players = new EnumMap<>(Player.class);
        players.put(Player.ONE, one);
        players.put(Player.TWO, two);
        return GameState.builder().players(players).currentPlayer(Player.ONE).build();
    }
}
