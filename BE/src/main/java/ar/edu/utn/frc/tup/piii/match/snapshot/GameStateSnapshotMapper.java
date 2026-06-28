package ar.edu.utn.frc.tup.piii.match.snapshot;

import ar.edu.utn.frc.tup.piii.engine.model.board.CardInPlay;
import ar.edu.utn.frc.tup.piii.engine.model.card.Card;
import ar.edu.utn.frc.tup.piii.engine.model.state.GameState;
import ar.edu.utn.frc.tup.piii.engine.model.state.Player;
import ar.edu.utn.frc.tup.piii.engine.model.state.PlayerState;
import ar.edu.utn.frc.tup.piii.engine.model.state.StadiumInPlay;
import ar.edu.utn.frc.tup.piii.engine.modifier.*;
import ar.edu.utn.frc.tup.piii.engine.status.CoinFlipper;
import ar.edu.utn.frc.tup.piii.match.CardRegistry;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

/**
 * Converts the engine's mutable {@code GameState} to its Jackson-friendly
 * {@link GameStateSnapshot} and back. Cards travel as ids; on the way back they
 * are rehydrated through {@link CardRegistry} so the canonical Flyweight
 * instances are shared by reference, exactly as a freshly dealt match would.
 *
 * <p>Lives in {@code match/} (not {@code engine/}) because it touches the
 * persistence-facing snapshot types and {@link CardRegistry}; the engine must
 * stay free of those dependencies (ArchUnit isolation).</p>
 */
@Component
@RequiredArgsConstructor
public class GameStateSnapshotMapper {

    private final CardRegistry cardRegistry;
    private final CoinFlipper coinFlipper;

    public GameStateSnapshot toSnapshot(GameState state) {
        Map<Player, PlayerStateSnapshot> players = new EnumMap<>(Player.class);
        state.getPlayers().forEach((player, board) -> players.put(player, toPlayerSnapshot(board)));
        return GameStateSnapshot.builder()
                .matchState(state.getMatchState())
                .currentPhase(state.getCurrentPhase())
                .currentPlayer(state.getCurrentPlayer())
                .startingPlayer(state.getStartingPlayer())
                .turnNumber(state.getTurnNumber())
                .players(players)
                .sharedField(toStadiumSnapshot(state.getSharedField()))
                .setupPhase(state.getSetupPhase())
                .coinFlipChooser(state.getCoinFlipChooser())
                .coinFlipWinner(state.getCoinFlipWinner())
                .setupMulligans(copyPlayerIntMap(state.getSetupMulligans()))
                .setupMulliganBonusChoices(copyPlayerIntMap(state.getSetupMulliganBonusChoices()))
                .build();
    }

    public GameState toGameState(GameStateSnapshot snapshot) {
        Map<Player, PlayerState> players = new EnumMap<>(Player.class);
        snapshot.getPlayers().forEach((player, board) -> players.put(player, toPlayerState(board)));
        return GameState.builder()
                .matchState(snapshot.getMatchState())
                .currentPhase(snapshot.getCurrentPhase())
                .currentPlayer(snapshot.getCurrentPlayer())
                .startingPlayer(snapshot.getStartingPlayer())
                .turnNumber(snapshot.getTurnNumber())
                .players(players)
                .sharedField(toStadium(snapshot.getSharedField()))
                .setupPhase(snapshot.getSetupPhase())
                .coinFlipChooser(snapshot.getCoinFlipChooser())
                .coinFlipWinner(snapshot.getCoinFlipWinner())
                .setupMulligans(copyPlayerIntMap(snapshot.getSetupMulligans()))
                .setupMulliganBonusChoices(copyPlayerIntMap(snapshot.getSetupMulliganBonusChoices()))
                .build();
    }

    private static Map<Player, Integer> copyPlayerIntMap(Map<Player, Integer> source) {
        Map<Player, Integer> copy = new EnumMap<>(Player.class);
        if (source != null) {
            copy.putAll(source);
        }
        return copy;
    }

    private PlayerStateSnapshot toPlayerSnapshot(PlayerState board) {
        return PlayerStateSnapshot.builder()
                .active(toCardInPlaySnapshot(board.getActivePokemon()))
                .bench(board.getBench().stream().map(this::toCardInPlaySnapshot).toList())
                .handIds(toIds(board.getHand()))
                .deckPileIds(board.getDeckPile().stream().map(Card::getId).toList())
                .discardPileIds(toIds(board.getDiscardPile()))
                .prizeCardIds(toIds(board.getPrizeCards()))
                .energyAttachedThisTurn(board.isEnergyAttachedThisTurn())
                .retreatedThisTurn(board.isRetreatedThisTurn())
                .supporterPlayedThisTurn(board.isSupporterPlayedThisTurn())
                .stadiumPlayedThisTurn(board.isStadiumPlayedThisTurn())
                .setupConfirmed(board.isSetupConfirmed())
                .build();
    }

    private PlayerState toPlayerState(PlayerStateSnapshot snapshot) {
        return PlayerState.builder()
                .activePokemon(toCardInPlay(snapshot.getActive()))
                .bench(snapshot.getBench().stream().map(this::toCardInPlay)
                        .collect(Collectors.toCollection(ArrayList::new)))
                .hand(toCards(snapshot.getHandIds()))
                .deckPile(new ArrayDeque<>(toCards(snapshot.getDeckPileIds())))
                .discardPile(toCards(snapshot.getDiscardPileIds()))
                .prizeCards(toCards(snapshot.getPrizeCardIds()))
                .energyAttachedThisTurn(snapshot.isEnergyAttachedThisTurn())
                .retreatedThisTurn(snapshot.isRetreatedThisTurn())
                .supporterPlayedThisTurn(snapshot.isSupporterPlayedThisTurn())
                .stadiumPlayedThisTurn(snapshot.isStadiumPlayedThisTurn())
                .setupConfirmed(snapshot.isSetupConfirmed())
                .build();
    }

    private CardInPlaySnapshot toCardInPlaySnapshot(CardInPlay inPlay) {
        if (inPlay == null) {
            return null;
        }
        Card tool = inPlay.getAttachedTool();
        List<ActiveModifierSnapshot> modifiersSnapshot = new ArrayList<>();
        if (inPlay.getActiveModifiers() != null) {
            for (ActiveModifier m : inPlay.getActiveModifiers()) {
                modifiersSnapshot.add(toActiveModifierSnapshot(m));
            }
        }
        return CardInPlaySnapshot.builder()
                .cardId(inPlay.getCard().getId())
                .damageCounters(inPlay.getDamageCounters())
                .attachedEnergyIds(toIds(inPlay.getAttachedEnergies()))
                .attachedToolId(tool == null ? null : tool.getId())
                .conditions(new ArrayList<>(inPlay.getConditions()))
                .enteredPlayThisTurn(inPlay.isEnteredPlayThisTurn())
                .abilitiesUsedThisTurn(new ArrayList<>(inPlay.getAbilitiesUsedThisTurn()))
                .activeModifiers(modifiersSnapshot)
                .build();
    }

    private CardInPlay toCardInPlay(CardInPlaySnapshot snapshot) {
        if (snapshot == null) {
            return null;
        }
        String toolId = snapshot.getAttachedToolId();
        List<ActiveModifier> modifiers = new ArrayList<>();
        if (snapshot.getActiveModifiers() != null) {
            for (ActiveModifierSnapshot s : snapshot.getActiveModifiers()) {
                modifiers.add(toActiveModifier(s));
            }
        }
        return CardInPlay.builder()
                .card(cardRegistry.forId(snapshot.getCardId()))
                .damageCounters(snapshot.getDamageCounters())
                .attachedEnergies(toCards(snapshot.getAttachedEnergyIds()))
                .attachedTool(toolId == null ? null : cardRegistry.forId(toolId))
                .conditions(new ArrayList<>(snapshot.getConditions()))
                .enteredPlayThisTurn(snapshot.isEnteredPlayThisTurn())
                .abilitiesUsedThisTurn(new HashSet<>(safeList(snapshot.getAbilitiesUsedThisTurn())))
                .activeModifiers(modifiers)
                .build();
    }

    private ActiveModifierSnapshot toActiveModifierSnapshot(ActiveModifier m) {
        return switch (m) {
            case PreventDamageModifier pd -> new ActiveModifierSnapshot.PreventDamageSnapshot(pd.owner(), pd.turnsRemaining());
            case DamageReductionModifier dr -> new ActiveModifierSnapshot.DamageReductionSnapshot(dr.amount(), dr.owner(), dr.turnsRemaining());
            case DisableAttackModifier da -> new ActiveModifierSnapshot.DisableAttackSnapshot(da.owner(), da.turnsRemaining());
            case DisableRetreatModifier dr -> new ActiveModifierSnapshot.DisableRetreatSnapshot(dr.owner(), dr.turnsRemaining());
            case DisableAbilityModifier da -> new ActiveModifierSnapshot.DisableAbilitySnapshot(da.owner(), da.turnsRemaining());
            case ReuseLockModifier rl -> new ActiveModifierSnapshot.ReuseLockSnapshot(rl.attackName(), rl.owner(), rl.turnsRemaining());
            case ParryOnAttackModifier poa -> new ActiveModifierSnapshot.ParryOnAttackSnapshot(poa.owner(), poa.turnsRemaining());
        };
    }

    private ActiveModifier toActiveModifier(ActiveModifierSnapshot s) {
        return switch (s) {
            case ActiveModifierSnapshot.PreventDamageSnapshot pd -> new PreventDamageModifier(pd.owner(), pd.turnsRemaining());
            case ActiveModifierSnapshot.DamageReductionSnapshot dr -> new DamageReductionModifier(dr.amount(), dr.owner(), dr.turnsRemaining());
            case ActiveModifierSnapshot.DisableAttackSnapshot da -> new DisableAttackModifier(da.owner(), da.turnsRemaining());
            case ActiveModifierSnapshot.DisableRetreatSnapshot dr -> new DisableRetreatModifier(dr.owner(), dr.turnsRemaining());
            case ActiveModifierSnapshot.DisableAbilitySnapshot da -> new DisableAbilityModifier(da.owner(), da.turnsRemaining());
            case ActiveModifierSnapshot.ReuseLockSnapshot rl -> new ReuseLockModifier(rl.attackName(), rl.owner(), rl.turnsRemaining());
            case ActiveModifierSnapshot.ParryOnAttackSnapshot poa -> new ParryOnAttackModifier(coinFlipper, poa.owner(), poa.turnsRemaining());
        };
    }

    private StadiumSnapshot toStadiumSnapshot(StadiumInPlay stadium) {
        if (stadium == null) {
            return null;
        }
        return StadiumSnapshot.builder()
                .cardId(stadium.getCard().getId())
                .owner(stadium.getOwner())
                .build();
    }

    private StadiumInPlay toStadium(StadiumSnapshot snapshot) {
        if (snapshot == null) {
            return null;
        }
        return StadiumInPlay.builder()
                .card(cardRegistry.forId(snapshot.getCardId()))
                .owner(snapshot.getOwner())
                .build();
    }

    private static <T> List<T> safeList(List<T> source) {
        return source == null ? List.of() : source;
    }

    private List<String> toIds(List<Card> cards) {
        return cards.stream().map(Card::getId).toList();
    }

    private List<Card> toCards(List<String> ids) {
        return ids.stream().map(cardRegistry::forId)
                .collect(Collectors.toCollection(ArrayList::new));
    }
}

