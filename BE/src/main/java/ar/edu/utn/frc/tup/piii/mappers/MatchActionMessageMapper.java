package ar.edu.utn.frc.tup.piii.mappers;

import ar.edu.utn.frc.tup.piii.dtos.matches.ws.BoardPositionDto;
import ar.edu.utn.frc.tup.piii.dtos.matches.ws.PlayerActionMessage;
import ar.edu.utn.frc.tup.piii.dtos.matches.ws.TargetRefDto;
import ar.edu.utn.frc.tup.piii.engine.action.AttachEnergyAction;
import ar.edu.utn.frc.tup.piii.engine.action.AttackAction;
import ar.edu.utn.frc.tup.piii.engine.action.BoardPosition;
import ar.edu.utn.frc.tup.piii.engine.action.DeckSearchResultAction;
import ar.edu.utn.frc.tup.piii.engine.action.EndTurnAction;
import ar.edu.utn.frc.tup.piii.engine.action.EvolveAction;
import ar.edu.utn.frc.tup.piii.engine.action.PlaceBasicAction;
import ar.edu.utn.frc.tup.piii.engine.action.PlayTrainerAction;
import ar.edu.utn.frc.tup.piii.engine.action.PlayerAction;
import ar.edu.utn.frc.tup.piii.engine.action.PromoteAction;
import ar.edu.utn.frc.tup.piii.engine.action.RetreatAction;
import ar.edu.utn.frc.tup.piii.engine.action.TakePrizeAction;
import ar.edu.utn.frc.tup.piii.engine.action.TargetRef;
import ar.edu.utn.frc.tup.piii.engine.action.UseAbilityAction;
import ar.edu.utn.frc.tup.piii.engine.model.board.CardInPlay;
import ar.edu.utn.frc.tup.piii.engine.model.card.Attack;
import ar.edu.utn.frc.tup.piii.engine.model.card.Card;
import ar.edu.utn.frc.tup.piii.engine.model.state.GameState;
import ar.edu.utn.frc.tup.piii.engine.model.state.Player;
import ar.edu.utn.frc.tup.piii.engine.model.state.PlayerState;
import ar.edu.utn.frc.tup.piii.match.CardRegistry;
import ar.edu.utn.frc.tup.piii.match.UnknownCardException;
import ar.edu.utn.frc.tup.piii.services.exceptions.MalformedActionException;
import java.util.List;
import java.util.Optional;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

/**
 * Translates the WS-facing {@link PlayerActionMessage} into the engine's
 * sealed {@code PlayerAction}, injecting the {@code actor} from the
 * authenticated session — never from the payload — and resolving card ids
 * against the {@link CardRegistry} Flyweight pool (#132).
 *
 * <p>If the message references a card the catalog does not know, an attack
 * name the actor's Active Pokémon does not have, or a side that does not
 * match a real {@link Player}, this throws {@link MalformedActionException};
 * the controller maps that to an {@code ACTION_REJECTED} with
 * {@code errorCode = MALFORMED_PAYLOAD}. Engine-level rule violations are NOT
 * the mapper's concern — those surface as a {@code ValidationResult} from
 * {@code GameEngine.play}.</p>
 */
@Component
@RequiredArgsConstructor
public class MatchActionMessageMapper {

    private final CardRegistry cardRegistry;

    /**
     * @param message DTO the FE sent
     * @param actor   {@link Player} resolved from the authenticated principal
     * @param state   current {@link GameState}, used to look up the Active Pokémon
     *                whose attack is being invoked (Attack only)
     * @return the engine action ready to feed {@code GameEngine.play(state, action)}
     */
    public PlayerAction toAction(PlayerActionMessage message, Player actor, GameState state) {
        return switch (message) {
            case PlayerActionMessage.EndTurn ignored -> new EndTurnAction(actor);
            case PlayerActionMessage.PlaceBasic m -> new PlaceBasicAction(actor, requireCard(m.cardId()), m.benchIndex());
            case PlayerActionMessage.Evolve m ->
                    new EvolveAction(actor, requireCard(m.evolutionCardId()), toBoardPosition(m.target()));
            case PlayerActionMessage.AttachEnergy m ->
                    new AttachEnergyAction(actor, requireCard(m.energyCardId()), toBoardPosition(m.target()));
            case PlayerActionMessage.PlayTrainer m -> new PlayTrainerAction(
                    actor, requireCard(m.trainerCardId()), toTargetRefs(m.targets()),
                    m.discardTargetCardId(), m.deckTargetCardIds());
            case PlayerActionMessage.UseAbility m ->
                    new UseAbilityAction(actor, toBoardPosition(m.source()), m.abilityId());
            case PlayerActionMessage.Retreat m -> new RetreatAction(
                    actor, toBoardPosition(m.replacement()), requireCards(m.energiesToDiscardIds()));
            case PlayerActionMessage.Attack m ->
                    new AttackAction(actor, resolveAttack(actor, state, m.attackName()),
                            toTargetRefs(m.selectedTargets()));
            case PlayerActionMessage.Promote m -> new PromoteAction(actor, m.benchIndex());
            case PlayerActionMessage.TakePrize m -> new TakePrizeAction(actor, m.prizeIndex());
            case PlayerActionMessage.DeckSearchResult m -> new DeckSearchResultAction(
                    actor,
                    m.selectedCardIds() != null ? m.selectedCardIds() : List.of(),
                    toTargetRefs(m.attachTargets()));
            // Setup actions are intercepted in MatchActionServiceImpl before reaching here.
            case PlayerActionMessage.ChooseSide ignored ->
                    throw new MalformedActionException("CHOOSE_SIDE es una acción de setup.");
            case PlayerActionMessage.ChooseStarter ignored ->
                    throw new MalformedActionException("CHOOSE_STARTER es una acción de setup.");
            case PlayerActionMessage.PlaceActiveSetup ignored ->
                    throw new MalformedActionException("PLACE_ACTIVE_SETUP es una acción de setup.");
            case PlayerActionMessage.PlaceBenchSetup ignored ->
                    throw new MalformedActionException("PLACE_BENCH_SETUP es una acción de setup.");
            case PlayerActionMessage.ConfirmPlacement ignored ->
                    throw new MalformedActionException("CONFIRM_PLACEMENT es una acción de setup.");
            case PlayerActionMessage.MulliganBonus ignored ->
                    throw new MalformedActionException("MULLIGAN_BONUS es una acción de setup.");
        };
    }

    // ---- helpers -----------------------------------------------------------

    private Card requireCard(String id) {
        if (id == null || id.isBlank()) {
            throw new MalformedActionException("Falta el id de carta en la acción.");
        }
        try {
            return cardRegistry.forId(id);
        } catch (UnknownCardException ex) {
            throw new MalformedActionException("La carta '" + id + "' no existe en el catálogo.");
        }
    }

    private List<Card> requireCards(List<String> ids) {
        if (ids == null || ids.isEmpty()) {
            return List.of();
        }
        return ids.stream().map(this::requireCard).toList();
    }

    private BoardPosition toBoardPosition(BoardPositionDto dto) {
        if (dto == null || dto.slot() == null) {
            throw new MalformedActionException("Posición del tablero inválida.");
        }
        return switch (dto.slot()) {
            case ACTIVE -> BoardPosition.active();
            case BENCH -> BoardPosition.bench(dto.benchIndex());
        };
    }

    private List<TargetRef> toTargetRefs(List<TargetRefDto> dtos) {
        if (dtos == null || dtos.isEmpty()) {
            return List.of();
        }
        return dtos.stream().map(this::toTargetRef).toList();
    }

    private TargetRef toTargetRef(TargetRefDto dto) {
        Player owner = toPlayer(dto.ownerSlot());
        return new TargetRef(owner, toBoardPosition(dto.position()));
    }

    private Player toPlayer(int slot) {
        return switch (slot) {
            case 1 -> Player.ONE;
            case 2 -> Player.TWO;
            default -> throw new MalformedActionException(
                    "ownerSlot debe ser 1 o 2 (recibido: " + slot + ").");
        };
    }

    private Attack resolveAttack(Player actor, GameState state, String attackName) {
        if (attackName == null || attackName.isBlank()) {
            throw new MalformedActionException("Falta el nombre del ataque.");
        }
        CardInPlay active = Optional.ofNullable(state)
                .map(GameState::getPlayers)
                .map(players -> players.get(actor))
                .map(PlayerState::getActivePokemon)
                .orElseThrow(() -> new MalformedActionException(
                        "No hay un Pokémon Activo desde el cual lanzar el ataque."));
        List<Attack> attacks = active.getCard().getAttacks();
        if (attacks == null) {
            throw new MalformedActionException(
                    "El Pokémon Activo no tiene ataques disponibles.");
        }
        return attacks.stream()
                .filter(a -> attackName.equals(a.getName()))
                .findFirst()
                .orElseThrow(() -> new MalformedActionException(
                        "El ataque '" + attackName + "' no pertenece al Pokémon Activo."));
    }
}
