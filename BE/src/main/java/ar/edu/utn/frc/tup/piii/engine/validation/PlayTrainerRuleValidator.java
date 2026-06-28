package ar.edu.utn.frc.tup.piii.engine.validation;

import ar.edu.utn.frc.tup.piii.engine.action.PlayTrainerAction;
import ar.edu.utn.frc.tup.piii.engine.action.TargetRef;
import ar.edu.utn.frc.tup.piii.engine.action.ValidationResult;
import ar.edu.utn.frc.tup.piii.engine.effect.EffectContext;
import ar.edu.utn.frc.tup.piii.engine.effect.EffectStrategy;
import ar.edu.utn.frc.tup.piii.engine.effect.TrainerEffectRegistry;
import ar.edu.utn.frc.tup.piii.engine.effect.TrainerEffectStrategy;
import ar.edu.utn.frc.tup.piii.engine.effect.ability.passive.PassiveAbilityRegistry;
import ar.edu.utn.frc.tup.piii.engine.effect.ability.passive.PassiveContext;
import ar.edu.utn.frc.tup.piii.engine.model.board.CardInPlay;
import ar.edu.utn.frc.tup.piii.engine.model.card.Card;
import ar.edu.utn.frc.tup.piii.engine.action.BoardPosition;
import ar.edu.utn.frc.tup.piii.engine.model.card.CardType;
import ar.edu.utn.frc.tup.piii.engine.model.state.GameState;
import ar.edu.utn.frc.tup.piii.engine.model.state.Player;
import ar.edu.utn.frc.tup.piii.engine.model.state.PlayerState;
import java.util.Optional;
import java.util.Deque;

/**
 * RF-02 per-turn limits for Trainer cards: one Supporter and one Stadium per
 * turn, Items unlimited, and Tools attached one-per-Pokémon (#107).
 */
final class PlayTrainerRuleValidator implements ActionRuleValidator<PlayTrainerAction> {

    private final PassiveAbilityRegistry passiveRegistry;
    private final TrainerEffectRegistry effectRegistry;

    PlayTrainerRuleValidator(PassiveAbilityRegistry passiveRegistry,
                             TrainerEffectRegistry effectRegistry) {
        this.passiveRegistry = passiveRegistry;
        this.effectRegistry = effectRegistry;
    }

    @Override
    public ValidationResult validate(GameState state, PlayTrainerAction action) {
        Card card = action.trainerCard();
        if (card == null || card.getType() == null) {
            return ValidationResult.invalid("Falta indicar la carta de Entrenador.");
        }
        PlayerState ps = ValidatorSupport.playerStateOf(state, action.actor());
        ValidationResult subtypeCheck = switch (card.getType()) {
            case ENTRENADOR_PARTIDARIO -> ps.isSupporterPlayedThisTurn()
                    ? ValidationResult.invalid(
                            "Ya jugaste un Partidario este turno: solo se permite uno por turno.")
                    : ValidationResult.ok();
            case ENTRENADOR_ESTADIO -> ps.isStadiumPlayedThisTurn()
                    ? ValidationResult.invalid(
                            "Ya jugaste un Estadio este turno: solo se permite uno por turno.")
                    : ValidationResult.ok();
            // Objeto: unlimited per turn (RF-02) but may be blocked by Forest's Curse (#506).
            case ENTRENADOR_OBJETO -> validatePlayItem(state, action);
            case ENTRENADOR_HERRAMIENTA -> validatePlayTool(state, action);
            default -> ValidationResult.invalid("Esa carta no es una carta de Entrenador.");
        };
        if (!subtypeCheck.valid()) {
            return subtypeCheck;
        }
        return validateCardSpecific(state, action);
    }

    /**
     * #535 — Delega en la estrategia del efecto la validación específica de la
     * carta (precondiciones que dependen de los targets elegidos, p.ej. mandar
     * el Activo al mazo sin Banca). El registry expone {@link EffectStrategy}
     * porque también guarda efectos de ataque; sólo invocamos el hook cuando es
     * un {@link TrainerEffectStrategy}. Si no hay strategy registrada el
     * {@link ar.edu.utn.frc.tup.piii.engine.effect.TrainerEffectExecutor} la
     * rechazará al ejecutarla — acá no inventamos un error nuevo.
     */
    private ValidationResult validateCardSpecific(GameState state, PlayTrainerAction action) {
        if (effectRegistry == null) {
            return ValidationResult.ok();
        }
        Optional<EffectStrategy> strategy = effectRegistry.find(action.trainerCard().getId());
        if (strategy.isEmpty() || !(strategy.get() instanceof TrainerEffectStrategy trainer)) {
            return ValidationResult.ok();
        }
        EffectContext context = new EffectContext(
                action.targets(),
                action.discardTargetCardId(),
                action.deckTargetCardIds(),
                null,
                (BoardPosition) null);
        return trainer.validate(state, context);
    }

    /**
     * An Item play is blocked when the opponent has Trevenant as their Active Pokémon
     * (Forest's Curse passive ability, #506).
     * Evosoda (xy1-116) additionally requires a valid evolution in the deck and that
     * the target Pokémon can evolve by base rules (#538).
     */
    private ValidationResult validatePlayItem(GameState state, PlayTrainerAction action) {
        Player opponent = action.actor().opponent();
        PlayerState opponentBoard = state.getPlayers().get(opponent);
        CardInPlay opponentActive = opponentBoard == null ? null : opponentBoard.getActivePokemon();
        if (opponentActive != null) {
            PassiveContext ctx = PassiveContext.builder()
                    .defender(opponentActive)
                    .build();
            if (passiveRegistry.blocksOpponentItem(ctx, opponentActive)) {
                return ValidationResult.invalid(
                        "No podés jugar Objetos: el Pokémon Activo del rival tiene Forest's Curse.");
            }
        }
        if ("xy1-116".equals(action.trainerCard().getId())) {
            return validateEvosoda(state, action);
        }
        return ValidationResult.ok();
    }

    private ValidationResult validateEvosoda(GameState state, PlayTrainerAction action) {
        if (ValidatorSupport.isFirstTurnOf(state, action.actor())) {
            return ValidationResult.invalid("No podés evolucionar en tu primer turno.");
        }
        PlayerState ps = ValidatorSupport.playerStateOf(state, action.actor());
        CardInPlay target;
        if (!action.targets().isEmpty()) {
            Optional<CardInPlay> resolved = EffectContext.resolve(state, action.targets().get(0));
            target = resolved.orElse(null);
        } else {
            target = ps == null ? null : ps.getActivePokemon();
        }
        if (target == null || target.getCard() == null || target.getCard().getName() == null) {
            return ValidationResult.invalid("No hay un Pokémon objetivo válido para Evosoda.");
        }
        if (target.isEnteredPlayThisTurn()) {
            return ValidationResult.invalid(
                    "Ese Pokémon entró en juego este turno; no podés evolucionarlo todavía.");
        }
        String baseName = target.getCard().getName();
        Deque<Card> deck = ps == null ? null : ps.getDeckPile();
        boolean hasEvolution = deck != null && deck.stream()
                .anyMatch(c -> baseName.equals(c.getEvolvesFrom()));
        if (!hasEvolution) {
            return ValidationResult.invalid(
                    "No hay una evolución válida para ese Pokémon en tu mazo.");
        }
        return ValidationResult.ok();
    }

    /**
     * RF-02: una Herramienta se adjunta a un Pokémon del jugador en turno —
     * Activo o cualquier Pokémon de Banca (#107) — con máx 1 Tool por Pokémon.
     * El límite es por Pokémon, no por turno, así que no consume un flag de turno.
     *
     * <p>El target sale del primer {@link TargetRef} declarado en el action; si
     * el cliente no manda target (compat con clientes previos a #107), se
     * defaultea al Activo del jugador en turno.</p>
     */
    private ValidationResult validatePlayTool(GameState state, PlayTrainerAction action) {
        boolean targetIsDefault = action.targets().isEmpty();
        TargetRef target = targetIsDefault
                ? TargetRef.active(action.actor())
                : action.targets().get(0);

        if (target.owner() != action.actor()) {
            return ValidationResult.invalid(
                    "Solo puedes adjuntar una Herramienta a tus propios Pokémon.");
        }

        Optional<CardInPlay> targetPokemon = EffectContext.resolve(state, target);
        if (targetPokemon.isEmpty()) {
            return ValidationResult.invalid(targetIsDefault
                    ? "No hay un Pokémon Activo al cual unir la Herramienta."
                    : "No hay un Pokémon en esa posición al cual unir la Herramienta.");
        }

        if (targetPokemon.get().getAttachedTool() != null) {
            return ValidationResult.invalid(
                    "No puedes adjuntar más de una Herramienta por Pokémon.");
        }
        return ValidationResult.ok();
    }
}
