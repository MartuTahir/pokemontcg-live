package ar.edu.utn.frc.tup.piii.mappers;

import ar.edu.utn.frc.tup.piii.dtos.matches.AbilityDto;
import ar.edu.utn.frc.tup.piii.dtos.matches.ActiveModifierDto;
import ar.edu.utn.frc.tup.piii.dtos.matches.AttackDto;
import ar.edu.utn.frc.tup.piii.dtos.matches.CardDto;
import ar.edu.utn.frc.tup.piii.dtos.matches.CardInPlayDto;
import ar.edu.utn.frc.tup.piii.dtos.matches.CurrentTurnDto;
import ar.edu.utn.frc.tup.piii.dtos.matches.LogEntryDto;
import ar.edu.utn.frc.tup.piii.dtos.matches.MatchStateDto;
import ar.edu.utn.frc.tup.piii.dtos.matches.OpponentViewDto;
import ar.edu.utn.frc.tup.piii.dtos.matches.PendingDeckSearchDto;
import ar.edu.utn.frc.tup.piii.dtos.matches.PlayerViewDto;
import ar.edu.utn.frc.tup.piii.dtos.matches.PrizesDto;
import ar.edu.utn.frc.tup.piii.engine.effect.CardFilter;
import ar.edu.utn.frc.tup.piii.engine.effect.DeckSearchSpec;
import ar.edu.utn.frc.tup.piii.engine.model.board.CardInPlay;
import ar.edu.utn.frc.tup.piii.engine.model.card.Ability;
import ar.edu.utn.frc.tup.piii.engine.model.card.Attack;
import ar.edu.utn.frc.tup.piii.engine.model.card.Card;
import ar.edu.utn.frc.tup.piii.engine.model.state.GameState;
import ar.edu.utn.frc.tup.piii.engine.model.state.Player;
import ar.edu.utn.frc.tup.piii.engine.model.state.PlayerState;
import ar.edu.utn.frc.tup.piii.engine.model.state.SetupPhase;
import ar.edu.utn.frc.tup.piii.engine.model.state.StadiumInPlay;
import ar.edu.utn.frc.tup.piii.engine.model.state.TurnPhase;
import ar.edu.utn.frc.tup.piii.entities.match.MatchLogEntity;
import ar.edu.utn.frc.tup.piii.entities.match.MatchStatus;
import java.util.ArrayList;
import java.util.List;
import org.springframework.stereotype.Component;

/**
 * Builds the per-player {@code MatchStateDto} from the engine's {@code GameState}
 * and maps log rows to {@code LogEntryDto}.
 *
 * <p><strong>Perspective filtering (RF-05 / RNF-05):</strong> the requester's own
 * board becomes {@link PlayerViewDto} with the full hand; the rival's board
 * becomes {@link OpponentViewDto}, which structurally exposes only a
 * {@code handCount} — there is no field that could carry the opponent's hand
 * content, so a leak is impossible by construction.</p>
 */
@Component
public class MatchStateDtoMapper {

    /** Prize cards dealt to each player at setup (RF-01a). */
    private static final int INITIAL_PRIZE_COUNT = 6;

    /**
     * @param matchId          the match id
     * @param status           persisted lifecycle (source of truth for {@code state})
     * @param state            engine state, or {@code null} if the match has no snapshot yet
     * @param perspective      the requesting player's slot
     * @param yourUsername     display name of the requesting player
     * @param opponentUsername display name of the opponent
     * @param winner           {@code 1}/{@code 2}/{@code "TIE"}/{@code null} (already resolved)
     * @param endReason        the {@code MatchEndReason} name, or {@code null} while running
     * @param log              chronological log entries
     */
    public MatchStateDto toMatchStateDto(Long matchId, MatchStatus status, GameState state,
            Player perspective, String yourUsername, String opponentUsername,
            Object winner, String endReason, List<LogEntryDto> log) {
        MatchStateDto.MatchStateDtoBuilder dto = MatchStateDto.builder()
                .matchId(matchId)
                .state(status.name())
                .youSlot(slotNumber(perspective))
                .yourUsername(yourUsername)
                .opponentUsername(opponentUsername)
                .winner(winner)
                .endReason(endReason)
                .log(log);

        if (state == null) {
            return dto.you(emptyPlayerView()).opponent(emptyOpponentView()).build();
        }

        PlayerState perspectiveState = state.getPlayers().get(perspective);
        return dto
                .setupPhase(state.getSetupPhase() == null ? null : state.getSetupPhase().name())
                .coinFlipChooserSlot(slotOrNull(state.getCoinFlipChooser()))
                .coinFlipWinnerSlot(slotOrNull(state.getCoinFlipWinner()))
                .yourSetupConfirmed(perspectiveState != null && perspectiveState.isSetupConfirmed())
                .mulliganBonusAvailable(mulliganBonusAvailable(state, perspective))
                .currentTurn(toCurrentTurn(state))
                .you(toPlayerView(perspectiveState,
                        needsActiveReplacement(state, perspective),
                        needsPrizeSelection(state, perspective),
                        needsForcedSwitch(state, perspective)))
                .opponent(toOpponentView(state.getPlayers().get(perspective.opponent()),
                        needsActiveReplacement(state, perspective.opponent()),
                        needsPrizeSelection(state, perspective.opponent()),
                        needsForcedSwitch(state, perspective.opponent())))
                .sharedStadium(toSharedStadium(state.getSharedField()))
                .pendingDeckSearch(pendingDeckSearch(state, perspective))
                .build();
    }

    public LogEntryDto toLogEntryDto(MatchLogEntity entity) {
        return LogEntryDto.builder()
                .seq(entity.getSeq())
                .turnNumber(entity.getTurnNumber())
                .eventType(entity.getEventType())
                .payload(entity.getPayload())
                .createdAt(entity.getCreatedAt())
                .build();
    }

    private CurrentTurnDto toCurrentTurn(GameState state) {
        return CurrentTurnDto.builder()
                .player(slotNumber(state.getCurrentPlayer()))
                .phase(state.getCurrentPhase() == null ? null : state.getCurrentPhase().name())
                .turnNumber(state.getTurnNumber())
                .build();
    }

    private PlayerViewDto toPlayerView(PlayerState board, boolean needsActiveReplacement,
                                       boolean needsPrizeSelection, boolean needsForcedSwitch) {
        if (board == null) {
            return emptyPlayerView();
        }
        return PlayerViewDto.builder()
                .active(toCardInPlayDto(board.getActivePokemon()))
                .bench(board.getBench().stream().map(this::toCardInPlayDto).toList())
                .hand(toCardDtos(board.getHand()))
                .deckCount(board.getDeckPile().size())
                .discardPile(toCardDtos(board.getDiscardPile()))
                .prizes(toPrizes(board.getPrizeCards().size()))
                .needsActiveReplacement(needsActiveReplacement)
                .needsPrizeSelection(needsPrizeSelection)
                .needsForcedSwitch(needsForcedSwitch)
                .build();
    }

    private OpponentViewDto toOpponentView(PlayerState board, boolean needsActiveReplacement,
                                           boolean needsPrizeSelection, boolean needsForcedSwitch) {
        if (board == null) {
            return emptyOpponentView();
        }
        return OpponentViewDto.builder()
                .active(toCardInPlayDto(board.getActivePokemon()))
                .bench(board.getBench().stream().map(this::toCardInPlayDto).toList())
                .handCount(board.getHand().size())
                .deckCount(board.getDeckPile().size())
                .discardPile(toCardDtos(board.getDiscardPile()))
                .prizes(toPrizes(board.getPrizeCards().size()))
                .needsActiveReplacement(needsActiveReplacement)
                .needsPrizeSelection(needsPrizeSelection)
                .needsForcedSwitch(needsForcedSwitch)
                .build();
    }

    /**
     * #409 — the prize claim belongs to the player who just caused the KO (the
     * {@code currentPlayer}). The defender never owes a prize selection, even
     * if {@code pendingPrizeSelections > 0}.
     */
    private static boolean needsPrizeSelection(GameState state, Player perspective) {
        return state.getPendingPrizeSelections() > 0
                && state.getCurrentPlayer() == perspective;
    }

    /**
     * #407/#409 — la UI del defensor solo debe activarse cuando la fase es
     * efectivamente AWAIT_REPLACEMENT. Durante AWAIT_PRIZE_SELECTION ya está
     * en {@code pendingPromotions}, pero el validator del engine rechaza
     * cualquier PROMOTE hasta drenar la pila de premios. Sin este gate el FE
     * activaba la UI antes de tiempo y los taps morían con un toast de error.
     */
    private static boolean needsActiveReplacement(GameState state, Player perspective) {
        return state.getCurrentPhase() == TurnPhase.AWAIT_REPLACEMENT
                && state.getPendingPromotions().contains(perspective);
    }

    /**
     * #464 — {@code true} when {@code perspective} is the defending player who
     * must swap their Active with a Benched Pokémon (Whirlwind / Fling Away).
     */
    private static boolean needsForcedSwitch(GameState state, Player perspective) {
        return perspective == state.getPendingForcedSwitch();
    }

    /**
     * #464 Cat. B — builds the deck-search DTO for {@code perspective} when the
     * engine is paused at {@code AWAIT_DECK_SEARCH} and {@code perspective} is
     * the current player (the attacker who must pick cards). Returns {@code null}
     * in every other case so the opponent never sees the spec or the eligible IDs.
     */
    private PendingDeckSearchDto pendingDeckSearch(GameState state, Player perspective) {
        if (state.getCurrentPhase() != TurnPhase.AWAIT_DECK_SEARCH
                || state.getPendingDeckSearch() == null
                || perspective != state.getCurrentPlayer()) {
            return null;
        }
        DeckSearchSpec spec = state.getPendingDeckSearch();
        PlayerState attackerState = state.getPlayers().get(perspective);
        List<String> eligible = attackerState == null ? List.of()
                : attackerState.getDeckPile().stream()
                        .filter(c -> spec.filter().matches(c))
                        .map(Card::getId)
                        .distinct()
                        .toList();
        return PendingDeckSearchDto.builder()
                .maxCount(spec.maxCount())
                .filterDescription(filterDescription(spec.filter()))
                .destination(spec.destination().name())
                .eligibleCardIds(eligible)
                .build();
    }

    private static String filterDescription(CardFilter filter) {
        return switch (filter) {
            case CardFilter.Any ignored -> "any";
            case CardFilter.ByName f -> "byName:" + f.name();
            case CardFilter.ByBasicEnergyType f -> "basicEnergy:" + f.type().name();
        };
    }

    private CardInPlayDto toSharedStadium(StadiumInPlay stadium) {
        if (stadium == null) {
            return null;
        }
        return CardInPlayDto.builder()
                .card(toCardDto(stadium.getCard()))
                .attachedEnergies(List.of())
                .conditions(List.of())
                .build();
    }

    private CardInPlayDto toCardInPlayDto(CardInPlay inPlay) {
        if (inPlay == null) {
            return null;
        }
        List<ActiveModifierDto> modifiers = java.util.Collections.emptyList();
        if (inPlay.getActiveModifiers() != null) {
            modifiers = inPlay.getActiveModifiers().stream()
                    .map(this::toActiveModifierDto)
                    .toList();
        }
        return CardInPlayDto.builder()
                .card(toCardDto(inPlay.getCard()))
                .damageCounters(inPlay.getDamageCounters())
                .attachedEnergies(toCardDtos(inPlay.getAttachedEnergies()))
                .attachedTool(toCardDto(inPlay.getAttachedTool()))
                .conditions(inPlay.getConditions().stream().map(Enum::name).toList())
                .enteredPlayThisTurn(inPlay.isEnteredPlayThisTurn())
                .activeModifiers(modifiers)
                // Belt-and-braces: explicitly set an empty mutable list so #504 can append
                // ability names per turn. @Builder.Default on CardInPlayDto already covers
                // the builder path; this explicit set guards against any future Lombok quirk.
                .abilitiesUsedThisTurn(new ArrayList<>())
                .build();
    }

    private ActiveModifierDto toActiveModifierDto(ar.edu.utn.frc.tup.piii.engine.modifier.ActiveModifier m) {
        return switch (m) {
            case ar.edu.utn.frc.tup.piii.engine.modifier.PreventDamageModifier pd -> ActiveModifierDto.builder()
                    .type("PREVENT_DAMAGE")
                    .owner(pd.owner().name())
                    .turnsRemaining(pd.turnsRemaining())
                    .build();
            case ar.edu.utn.frc.tup.piii.engine.modifier.DamageReductionModifier dr -> ActiveModifierDto.builder()
                    .type("DAMAGE_REDUCTION")
                    .owner(dr.owner().name())
                    .turnsRemaining(dr.turnsRemaining())
                    .amount(dr.amount())
                    .build();
            case ar.edu.utn.frc.tup.piii.engine.modifier.DisableAttackModifier da -> ActiveModifierDto.builder()
                    .type("DISABLE_ATTACK")
                    .owner(da.owner().name())
                    .turnsRemaining(da.turnsRemaining())
                    .build();
            case ar.edu.utn.frc.tup.piii.engine.modifier.DisableRetreatModifier dr -> ActiveModifierDto.builder()
                    .type("DISABLE_RETREAT")
                    .owner(dr.owner().name())
                    .turnsRemaining(dr.turnsRemaining())
                    .build();
            case ar.edu.utn.frc.tup.piii.engine.modifier.DisableAbilityModifier da -> ActiveModifierDto.builder()
                    .type("DISABLE_ABILITY")
                    .owner(da.owner().name())
                    .turnsRemaining(da.turnsRemaining())
                    .build();
            case ar.edu.utn.frc.tup.piii.engine.modifier.ReuseLockModifier rl -> ActiveModifierDto.builder()
                    .type("REUSE_LOCK")
                    .owner(rl.owner().name())
                    .turnsRemaining(rl.turnsRemaining())
                    .attackName(rl.attackName())
                    .build();
            case ar.edu.utn.frc.tup.piii.engine.modifier.ParryOnAttackModifier poa -> ActiveModifierDto.builder()
                    .type("PARRY_ON_ATTACK")
                    .owner(poa.owner().name())
                    .turnsRemaining(poa.turnsRemaining())
                    .build();
        };
    }


    private List<CardDto> toCardDtos(List<Card> cards) {
        return cards.stream().map(this::toCardDto).toList();
    }

    private CardDto toCardDto(Card card) {
        if (card == null) {
            return null;
        }
        return CardDto.builder()
                .id(card.getId())
                .name(card.getName())
                .type(name(card.getType()))
                .elementType(name(card.getElementType()))
                .hp(card.getHp())
                .weaknessType(name(card.getWeaknessType()))
                .resistanceType(name(card.getResistanceType()))
                .retreatCost(card.getRetreatCost())
                .evolvesFrom(card.getEvolvesFrom())
                .imageUrl(card.getImageUrl())
                .imageUrlEs(card.getImageUrlEs())
                .attacks(toAttackDtos(card.getAttacks()))
                .abilities(toAbilityDtos(card.getAbilities()))
                .build();
    }

    private List<AttackDto> toAttackDtos(List<Attack> attacks) {
        if (attacks == null || attacks.isEmpty()) {
            return List.of();
        }
        return attacks.stream().map(this::toAttackDto).toList();
    }

    /**
     * Converts engine {@link Ability} objects to their wire representation.
     *
     * <p>{@code ability.getAbilityType().name()} converts the engine enum to the
     * wire String (design D4 — enums on engine side, Strings on wire side). This is
     * the sole bridge that calls {@code .name()}; no other layer should do this
     * conversion (boundary mapper rule).</p>
     */
    private List<AbilityDto> toAbilityDtos(List<Ability> abilities) {
        if (abilities == null || abilities.isEmpty()) {
            return List.of();
        }
        return abilities.stream().map(this::toAbilityDto).toList();
    }

    private AbilityDto toAbilityDto(Ability ability) {
        return AbilityDto.builder()
                .name(ability.getName())
                .text(ability.getText())
                .abilityType(ability.getAbilityType().name())
                .build();
    }

    private AttackDto toAttackDto(Attack attack) {
        return AttackDto.builder()
                .name(attack.getName())
                .nameEs(attack.getNameEs())
                .baseDamage(attack.getBaseDamage())
                .energyCost(toEnergyCostNames(attack))
                .effectText(attack.getEffectText())
                .build();
    }

    private List<String> toEnergyCostNames(Attack attack) {
        if (attack.getEnergyCost() == null || attack.getEnergyCost().isEmpty()) {
            return List.of();
        }
        return attack.getEnergyCost().stream().map(Enum::name).toList();
    }

    private PrizesDto toPrizes(int remaining) {
        return PrizesDto.builder()
                .taken(Math.max(0, INITIAL_PRIZE_COUNT - remaining))
                .remaining(remaining)
                .build();
    }

    private PlayerViewDto emptyPlayerView() {
        return PlayerViewDto.builder()
                .bench(List.of()).hand(List.of()).discardPile(List.of())
                .deckCount(0).prizes(toPrizes(0))
                .build();
    }

    private OpponentViewDto emptyOpponentView() {
        return OpponentViewDto.builder()
                .bench(List.of()).discardPile(List.of())
                .handCount(0).deckCount(0).prizes(toPrizes(0))
                .build();
    }

    private int slotNumber(Player player) {
        return player == Player.ONE ? 1 : 2;
    }

    private Integer slotOrNull(Player player) {
        return player == null ? null : slotNumber(player);
    }

    private Integer mulliganBonusAvailable(GameState state, Player perspective) {
        if (state.getSetupPhase() == SetupPhase.MULLIGAN_BONUS_PENDING) {
            int available = state.getSetupMulligans().getOrDefault(perspective.opponent(), 0);
            return available > 0 && !state.getSetupMulliganBonusChoices().containsKey(perspective)
                    ? available
                    : null;
        }
        return null;
    }

    private String name(Enum<?> value) {
        return value == null ? null : value.name();
    }
}
