package ar.edu.utn.frc.tup.piii.engine.validation;

import ar.edu.utn.frc.tup.piii.engine.action.AttachEnergyAction;
import ar.edu.utn.frc.tup.piii.engine.action.AttackAction;
import ar.edu.utn.frc.tup.piii.engine.action.BoardPosition;
import ar.edu.utn.frc.tup.piii.engine.action.EndTurnAction;
import ar.edu.utn.frc.tup.piii.engine.action.EvolveAction;
import ar.edu.utn.frc.tup.piii.engine.action.PlaceBasicAction;
import ar.edu.utn.frc.tup.piii.engine.action.PlayTrainerAction;
import ar.edu.utn.frc.tup.piii.engine.action.PlayerAction;
import ar.edu.utn.frc.tup.piii.engine.action.RetreatAction;
import ar.edu.utn.frc.tup.piii.engine.action.TargetRef;
import ar.edu.utn.frc.tup.piii.engine.action.UseAbilityAction;
import ar.edu.utn.frc.tup.piii.engine.action.ValidationResult;
import ar.edu.utn.frc.tup.piii.engine.effect.EffectContext;
import ar.edu.utn.frc.tup.piii.engine.model.board.CardInPlay;
import ar.edu.utn.frc.tup.piii.engine.model.card.Card;
import ar.edu.utn.frc.tup.piii.engine.model.card.CardType;
import ar.edu.utn.frc.tup.piii.engine.model.card.ElementType;
import ar.edu.utn.frc.tup.piii.engine.model.state.GameState;
import ar.edu.utn.frc.tup.piii.engine.model.state.Player;
import ar.edu.utn.frc.tup.piii.engine.model.state.PlayerState;
import ar.edu.utn.frc.tup.piii.engine.model.state.StadiumInPlay;
import ar.edu.utn.frc.tup.piii.engine.model.state.TurnPhase;
import ar.edu.utn.frc.tup.piii.engine.model.status.StatusCondition;
import java.util.Optional;

/**
 * Default {@link RuleValidator}. Implements RF-01 / RF-03 in two cohesive
 * layers, in this order:
 *
 * <ol>
 *   <li><strong>Turn / phase / ownership</strong> — only the current player may
 *       act, MAIN-phase actions are bound to MAIN, an attack only happens in
 *       ATTACK and never on the starting player's first turn (RF-01b, RF-03).
 *       Reads only the turn-level fields of {@link GameState}.</li>
 *   <li><strong>Resource / board</strong> — bench space, evolution timing,
 *       energy/trainer per-turn limits, retreat cost, attack blocked by a
 *       special condition. Reads the per-action payload and the per-player
 *       {@link PlayerState}.</li>
 * </ol>
 *
 * <h2>Why not Chain of Responsibility or Strategy here</h2>
 * <p>Both patterns shine when there are <em>many</em> rules and the set is
 * configurable. RF-01b lists ~8 rules tightly coupled to the action type and
 * already ordered semantically (you cannot meaningfully test "attack blocked
 * by DORMIDO" before "is it the ATTACK phase"). A {@code switch} with private
 * helpers makes that ordering explicit, audit-friendly for the cátedra, and
 * avoids the overhead of a {@code List<RuleHandler>} for handlers that are
 * never reused or swapped. When the rules grow (e.g. tournament modes with
 * extra constraints) we will refactor to Chain of Responsibility; premature
 * abstraction would cost more than it pays here.</p>
 *
 * <p>Like the rest of the engine, this component only reads the {@link GameState}
 * — it never mutates it (RF-03).</p>
 */
public class DefaultRuleValidator implements RuleValidator {

    /** Maximum number of Pokémon a player may have benched at once (RF-01a). */
    private static final int BENCH_MAX_SIZE = 5;

    /** Fairy Garden (xy1-117): Fairy-type Pokémon have no Retreat Cost (#119). */
    private static final String FAIRY_GARDEN_ID = "xy1-117";

    @Override
    public ValidationResult validate(GameState state, PlayerAction action) {
        // RF-03 — solo el jugador en turno puede actuar.
        if (action.actor() != state.getCurrentPlayer()) {
            return ValidationResult.invalid(
                    "No es tu turno: esperá a que el oponente termine su turno.");
        }

        // RF-01b — fase/turno (independiente del payload).
        ValidationResult phaseCheck = validatePhase(state, action);
        if (!phaseCheck.valid()) {
            return phaseCheck;
        }

        // RF-01b — capa de recurso/board, específica por tipo de acción.
        // Pattern matching exhaustivo sobre el sealed PlayerAction: si mañana
        // se agrega una acción nueva, el compilador obliga a manejarla acá.
        return switch (action) {
            case PlaceBasicAction a   -> validatePlaceBasic(state, a);
            case EvolveAction a       -> validateEvolve(state, a);
            case AttachEnergyAction a -> validateAttachEnergy(state, a);
            case PlayTrainerAction a  -> validatePlayTrainer(state, a);
            case UseAbilityAction a   -> validateUseAbility(state, a);
            case RetreatAction a      -> validateRetreat(state, a);
            case AttackAction a       -> validateAttackTarget(state, a);
            case EndTurnAction a      -> ValidationResult.ok();
        };
    }

    // ---------- layer 1: turn / phase / ownership ----------

    private ValidationResult validatePhase(GameState state, PlayerAction action) {
        if (action.type() == PlayerAction.Type.ATTACK) {
            return validateAttackTiming(state);
        }
        if (isMainPhaseAction(action.type()) && state.getCurrentPhase() != TurnPhase.MAIN) {
            return ValidationResult.invalid(
                    "Esa acción solo puede realizarse en la fase principal (MAIN) del turno.");
        }
        return ValidationResult.ok();
    }

    /**
     * An attack is legal only during {@link TurnPhase#ATTACK} and never on the
     * starting player's first turn (RF-01b).
     */
    private ValidationResult validateAttackTiming(GameState state) {
        if (state.getCurrentPhase() != TurnPhase.ATTACK) {
            return ValidationResult.invalid(
                    "No podés atacar ahora: el ataque solo es posible en la fase de ataque.");
        }
        boolean startingPlayersFirstTurn = state.getTurnNumber() == 1
                && state.getCurrentPlayer() == state.getStartingPlayer();
        if (startingPlayersFirstTurn) {
            return ValidationResult.invalid(
                    "El jugador que empieza no puede atacar en su primer turno.");
        }
        return ValidationResult.ok();
    }

    /** Action categories that the rules confine to the MAIN phase (RF-01b). */
    private boolean isMainPhaseAction(PlayerAction.Type type) {
        return switch (type) {
            case PLACE_BASIC, EVOLVE, ATTACH_ENERGY, PLAY_TRAINER, USE_ABILITY, RETREAT -> true;
            case ATTACK, END_TURN -> false;
        };
    }

    // ---------- layer 2: resource / board ----------

    private ValidationResult validatePlaceBasic(GameState state, PlaceBasicAction action) {
        if (action.card() == null || action.card().getType() != CardType.POKEMON_BASICO) {
            return ValidationResult.invalid("Solo podés colocar Pokémon Básicos en la Banca.");
        }
        PlayerState ps = playerStateOf(state, action.actor());
        if (ps.getBench().size() >= BENCH_MAX_SIZE) {
            return ValidationResult.invalid(
                    "No queda lugar en tu Banca: ya tenés " + BENCH_MAX_SIZE + " Pokémon allí.");
        }
        return ValidationResult.ok();
    }

    private ValidationResult validateEvolve(GameState state, EvolveAction action) {
        if (isFirstTurnOf(state, action.actor())) {
            return ValidationResult.invalid("No podés evolucionar en tu primer turno.");
        }
        PlayerState ps = playerStateOf(state, action.actor());
        CardInPlay target = resolveTarget(ps, action.target());
        if (target == null) {
            return ValidationResult.invalid("No hay un Pokémon en esa posición para evolucionar.");
        }
        if (target.isEnteredPlayThisTurn()) {
            return ValidationResult.invalid(
                    "Ese Pokémon entró en juego este turno; no podés evolucionarlo todavía.");
        }
        return ValidationResult.ok();
    }

    private ValidationResult validateAttachEnergy(GameState state, AttachEnergyAction action) {
        Card energy = action.energyCard();
        if (energy == null
                || (energy.getType() != CardType.ENERGIA_BASICA
                    && energy.getType() != CardType.ENERGIA_ESPECIAL)) {
            return ValidationResult.invalid("Esa carta no es una Energía.");
        }
        PlayerState ps = playerStateOf(state, action.actor());
        // Básica y Especial comparten el mismo límite (RF-02 tabla de cartas).
        if (ps.isEnergyAttachedThisTurn()) {
            return ValidationResult.invalid(
                    "Ya uniste una Energía este turno: solo se permite una por turno.");
        }
        if (resolveTarget(ps, action.target()) == null) {
            return ValidationResult.invalid(
                    "No hay un Pokémon en esa posición al cual unir la Energía.");
        }
        return ValidationResult.ok();
    }

    private ValidationResult validatePlayTrainer(GameState state, PlayTrainerAction action) {
        Card card = action.trainerCard();
        if (card == null || card.getType() == null) {
            return ValidationResult.invalid("Falta indicar la carta de Entrenador.");
        }
        PlayerState ps = playerStateOf(state, action.actor());
        return switch (card.getType()) {
            case ENTRENADOR_PARTIDARIO -> ps.isSupporterPlayedThisTurn()
                    ? ValidationResult.invalid(
                            "Ya jugaste un Partidario este turno: solo se permite uno por turno.")
                    : ValidationResult.ok();
            case ENTRENADOR_ESTADIO -> ps.isStadiumPlayedThisTurn()
                    ? ValidationResult.invalid(
                            "Ya jugaste un Estadio este turno: solo se permite uno por turno.")
                    : ValidationResult.ok();
            // Objeto es ilimitado por turno (RF-02). La validación de target
            // específico por carta (#99, parte Objeto) queda pendiente para Jero.
            case ENTRENADOR_OBJETO -> ValidationResult.ok();
            case ENTRENADOR_HERRAMIENTA -> validatePlayTool(state, action);
            default -> ValidationResult.invalid("Esa carta no es una carta de Entrenador.");
        };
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

    /**
     * #59 only places ability usage in the MAIN phase; the per-ability rules
     * (cost, restrictions, targets) belong to a future ability registry and
     * are intentionally out of scope here.
     */
    @SuppressWarnings("PMD.UnusedFormalParameter") // Signature kept parallel to the sibling validators for uniform dispatch; rules are out of scope (#59).
    private ValidationResult validateUseAbility(GameState state, UseAbilityAction action) {
        return ValidationResult.ok();
    }

    private ValidationResult validateRetreat(GameState state, RetreatAction action) {
        PlayerState ps = playerStateOf(state, action.actor());
        if (ps.isRetreatedThisTurn()) {
            return ValidationResult.invalid(
                    "Ya retiraste a tu Activo este turno: solo se permite una vez por turno.");
        }
        CardInPlay active = ps.getActivePokemon();
        if (active == null) {
            return ValidationResult.invalid("No hay un Pokémon Activo para retirar.");
        }
        if (resolveTarget(ps, action.replacement()) == null) {
            return ValidationResult.invalid(
                    "No hay un Pokémon en la Banca para reemplazar al Activo.");
        }
        // El validador solo chequea viabilidad del costo (cantidad de Energías
        // unidas). La elección concreta de qué Energías descartar la ejecuta el
        // handler de la acción cuando muta el GameState — el RuleValidator
        // nunca muta.
        int retreatCost = effectiveRetreatCost(state, active);
        if (active.getAttachedEnergies().size() < retreatCost) {
            return ValidationResult.invalid(
                    "No tenés Energías suficientes unidas al Activo para pagar el costo de retiro"
                    + " (necesitás " + retreatCost + ").");
        }
        return ValidationResult.ok();
    }

    /**
     * Effective retreat cost after passive Stadium effects (#119). Fairy Garden
     * (xy1-117) makes any Fairy-type Pokémon retreat for free; every other
     * combination falls back to the card's printed {@code retreatCost} (null is
     * treated as 0, matching {@link #validateRetreat}'s original semantics).
     */
    private static int effectiveRetreatCost(GameState state, CardInPlay active) {
        if (isFairyGardenActiveFor(state, active)) {
            return 0;
        }
        Integer printedCost = active.getCard().getRetreatCost();
        return printedCost == null ? 0 : printedCost;
    }

    private static boolean isFairyGardenActiveFor(GameState state, CardInPlay active) {
        StadiumInPlay stadium = state.getSharedField();
        if (stadium == null || !FAIRY_GARDEN_ID.equals(stadium.getCard().getId())) {
            return false;
        }
        return active.getCard().getElementType() == ElementType.FAIRY;
    }

    /**
     * Per-action layer of an attack: timing already passed in {@link
     * #validateAttackTiming(GameState)}. Here we only check the
     * special-condition block (RF-01e: DORMIDO and PARALIZADO disable attack).
     * Energy-cost match for the chosen attack is handled by the damage
     * pipeline (#60 AttackHandler) and is intentionally not duplicated here.
     */
    private ValidationResult validateAttackTarget(GameState state, AttackAction action) {
        PlayerState ps = playerStateOf(state, action.actor());
        CardInPlay active = ps.getActivePokemon();
        if (active == null) {
            return ValidationResult.invalid("No hay un Pokémon Activo para atacar.");
        }
        if (active.getConditions().contains(StatusCondition.DORMIDO)
                || active.getConditions().contains(StatusCondition.PARALIZADO)) {
            return ValidationResult.invalid(
                    "El Activo no puede atacar mientras esté DORMIDO o PARALIZADO.");
        }
        return ValidationResult.ok();
    }

    // ---------- helpers ----------

    /**
     * "First turn of the player" per RF-01b: the starter's turn 1 AND the
     * non-starter's turn 2 (their first time acting).
     */
    private boolean isFirstTurnOf(GameState state, Player actor) {
        return (state.getTurnNumber() == 1 && actor == state.getStartingPlayer())
                || (state.getTurnNumber() == 2 && actor != state.getStartingPlayer());
    }

    private PlayerState playerStateOf(GameState state, Player player) {
        return state.getPlayers().get(player);
    }

    private CardInPlay resolveTarget(PlayerState ps, BoardPosition pos) {
        if (pos == null) {
            return null;
        }
        return switch (pos.slot()) {
            case ACTIVE -> ps.getActivePokemon();
            case BENCH -> {
                int i = pos.benchIndex();
                if (i < 0 || i >= ps.getBench().size()) {
                    yield null;
                }
                yield ps.getBench().get(i);
            }
        };
    }
}
