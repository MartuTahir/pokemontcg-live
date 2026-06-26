package ar.edu.utn.frc.tup.piii.engine.model.state;

import ar.edu.utn.frc.tup.piii.engine.model.board.CardInPlay;
import ar.edu.utn.frc.tup.piii.engine.model.card.Card;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.List;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/**
 * Per-player runtime board within a match (RF-05). Holds every zone a player
 * owns plus the once-per-turn flags that bound the actions of RF-01b.
 *
 * <p>This is <strong>pure mutable state</strong> — it carries no rule logic. The
 * engine components (RuleValidator, TurnManager, DamageCalculator,
 * StatusEffectManager, VictoryConditionChecker) read from and mutate it; the
 * rules live in them, not here.</p>
 *
 * <p>{@link GameState} holds one {@code PlayerState} per {@link Player}. Zone
 * names follow the canonical glossary in docs/product.md.</p>
 */
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class PlayerState {

    /** Pokémon in the Active spot; transiently {@code null} while being replaced (RF-01d). */
    private CardInPlay activePokemon;

    /** Benched Pokémon waiting to enter play (max 5, RF-01a). */
    @Builder.Default
    private List<CardInPlay> bench = new ArrayList<>();

    /** Cards in hand — hidden from the opponent, only the count is shared (RF-05). */
    @Builder.Default
    private List<Card> hand = new ArrayList<>();

    /** Shuffled deck with a defined, hidden order; cards are drawn from the top (RF-01b DRAW). */
    @Builder.Default
    private Deque<Card> deckPile = new ArrayDeque<>();

    /** Discard pile, visible to both players (RF-05). */
    @Builder.Default
    private List<Card> discardPile = new ArrayList<>();

    /** Prize cards — 6 face-down at setup, emptied as they are taken (RF-01f). */
    @Builder.Default
    private List<Card> prizeCards = new ArrayList<>();

    /** This player already attached an Energy this turn (RF-01b: 1 per turn). */
    private boolean energyAttachedThisTurn;

    /** This player already retreated their Active this turn (RF-01b: 1 per turn). */
    private boolean retreatedThisTurn;

    /** This player already played a Supporter this turn (RF-01b: 1 per turn). */
    private boolean supporterPlayedThisTurn;

    /** This player already played a Stadium this turn (RF-01b: 1 per turn). */
    private boolean stadiumPlayedThisTurn;

    /** This player explicitly confirmed setup readiness via CONFIRM_PLACEMENT (RF-01a, #349). */
    private boolean setupConfirmed;
}
