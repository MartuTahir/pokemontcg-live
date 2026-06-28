package ar.edu.utn.frc.tup.piii.engine.model.state;

import ar.edu.utn.frc.tup.piii.engine.action.BoardPosition;
import ar.edu.utn.frc.tup.piii.engine.effect.DeckSearchSpec;
import java.util.EnumMap;
import java.util.EnumSet;
import java.util.Map;
import java.util.Set;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/**
 * Aggregate root of a match's runtime state — the single object every engine
 * component reads from and mutates (RuleValidator, TurnManager, DamageCalculator,
 * StatusEffectManager, VictoryConditionChecker).
 *
 * <p>Holds the turn-level fields plus the per-player board ({@link PlayerState},
 * indexed by {@link Player}) and the shared Stadium field. The action log and any
 * remaining persistence details are added in later engine issues, per
 * docs/roadmap.md and the state shape in RF-05.</p>
 */
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class GameState {

    /** Current lifecycle state of the match (RF-03). */
    private MatchState matchState;

    /** Current phase within the active player's turn (RF-01b). */
    private TurnPhase currentPhase;

    /** Player whose turn it currently is. */
    private Player currentPlayer;

    /** Player who took the first turn; relevant to the turn-1 exceptions (RF-01b). */
    private Player startingPlayer;

    /** 1-based turn counter, incremented when the turn passes to the next player. */
    private int turnNumber;

    /** Per-player board, indexed by {@link Player} (RF-05). */
    @Builder.Default
    private Map<Player, PlayerState> players = new EnumMap<>(Player.class);

    /**
     * The active Stadium in the shared field with the player who placed it, or
     * {@code null} if none (RF-02). The owner determines whose discard pile
     * receives the card when a new Stadium replaces it (#100).
     */
    private StadiumInPlay sharedField;

    /**
     * Players who owe a new Active after a Knock Out (RF-01d, #407). Populated
     * by the {@code KnockoutResolver} consumers ({@code AttackProcessor},
     * {@code BetweenTurnsState}) when the resolver reports
     * {@code awaitingActiveReplacement}; drained by {@code PromoteAction}
     * handlers. Non-empty while {@link #currentPhase} is
     * {@link TurnPhase#AWAIT_REPLACEMENT}.
     */
    @Builder.Default
    private Set<Player> pendingPromotions = EnumSet.noneOf(Player.class);

    /**
     * How many Prize cards the {@code currentPlayer} still owes a choice for after
     * causing one or more KOs (RF-01f, #409). Populated by the
     * {@code AttackProcessor} / {@code BetweenTurnsState} based on the
     * {@code KnockoutOutcome}; drained by {@code TakePrizeAction} handlers. While
     * positive, {@link #currentPhase} is {@link TurnPhase#AWAIT_PRIZE_SELECTION}
     * and the prize cards stay face-down in the wire (no leak).
     */
    @Builder.Default
    private int pendingPrizeSelections = 0;

    // --- RF-01a interactive setup fields (#349) --------------------------------

    /**
     * Current sub-phase of the interactive setup flow. {@code null} when the
     * match is not in {@link MatchState#SETUP}.
     */
    private SetupPhase setupPhase;

    /**
     * Player randomly selected to choose heads or tails at the start of setup.
     * Set during {@code COIN_FLIP_PENDING}; {@code null} otherwise.
     */
    private Player coinFlipChooser;

    /**
     * Player who won the coin flip and therefore decides who takes the first
     * turn. Set during {@code CHOOSE_STARTER_PENDING}; {@code null} otherwise.
     */
    private Player coinFlipWinner;

    /**
     * Number of opening-hand mulligans declared by each player during setup.
     * Used while {@link SetupPhase#MULLIGAN_BONUS_PENDING} waits for eligible
     * opponents to choose optional bonus draws.
     */
    @Builder.Default
    private Map<Player, Integer> setupMulligans = new EnumMap<>(Player.class);

    /**
     * Bonus-card choices submitted by each player during mulligan setup. The key
     * is the player who may draw because their opponent mulliganed.
     */
    @Builder.Default
    private Map<Player, Integer> setupMulliganBonusChoices = new EnumMap<>(Player.class);

    /**
     * The defending player who must swap their Active Pokémon with one of their
     * Benched Pokémon as a result of an attack effect (Whirlwind / Fling Away —
     * #464). Non-null while {@link #currentPhase} is
     * {@link TurnPhase#AWAIT_FORCED_SWITCH}; cleared to {@code null} once the
     * swap is resolved via a {@code PromoteAction} from that player.
     */
    private Player pendingForcedSwitch;

    /**
     * The deck-search specification that the current player must satisfy before
     * the turn can end (e.g. Frogadier Water Duplicates, Sylveon Magical Ribbon —
     * #464 Cat. B). Non-null while {@link #currentPhase} is
     * {@link TurnPhase#AWAIT_DECK_SEARCH}; cleared to {@code null} once the
     * player submits a {@code DeckSearchResultAction}.
     */
    private DeckSearchSpec pendingDeckSearch;

    /**
     * Discriminates which subsystem triggered the current pending interactive state (#505).
     * {@code null} is treated as {@link TriggerKind#ATTACK} for backward compatibility
     * with all pre-existing {@code #464} attack-triggered pause flows.
     * Non-null whenever {@link #currentPhase} is {@link TurnPhase#AWAIT_DECK_SEARCH}
     * and the trigger is an activated ability.
     */
    private TriggerKind pendingTriggerKind;

    /**
     * Source slot of the ability that triggered the pending interactive state (#505).
     * Non-null whenever {@link #pendingTriggerKind} is {@link TriggerKind#ABILITY}.
     * Used by {@code resolveDeckSearch()} to locate the Pokémon slot to evolve in-place.
     */
    private BoardPosition pendingTriggerSource;

    /**
     * Name of the attack that triggered the current deck-search pause (#501 PR3).
     * Populated alongside {@link #pendingDeckSearch} by
     * {@code DefaultAttackProcessor} and consumed by
     * {@code DefaultGameEngine.resolveDeckSearch} when publishing
     * {@code DeckSearchResolvedEvent}. Cleared when the pause resolves.
     */
    private String pendingDeckSearchAttackName;
}
