package ar.edu.utn.frc.tup.piii.dtos.matches.ws;

import com.fasterxml.jackson.annotation.JsonSubTypes;
import com.fasterxml.jackson.annotation.JsonTypeInfo;
import java.util.List;

/**
 * Payload the FE sends on {@code SEND /app/match/{id}/action}. The variant is
 * picked from a {@code "type"} discriminator in the JSON so the controller can
 * dispatch without resorting to a flat DTO with every field optional.
 *
 * <p>This hierarchy is deliberately separate from the engine's {@code
 * PlayerAction} (which the {@code engine} module owns and ArchUnit isolates):
 * the transport contract changes when the FE needs it to, the engine changes
 * when the rules do.</p>
 *
 * <p>The {@code actor} field is NOT part of the contract — the controller
 * always derives it from the authenticated {@code Principal}, never from the
 * payload, so a client cannot ghost-write a move as their opponent.</p>
 */
@JsonTypeInfo(use = JsonTypeInfo.Id.NAME, property = "type")
@JsonSubTypes({
        // Setup actions (RF-01a interactive, #349)
        @JsonSubTypes.Type(value = PlayerActionMessage.ChooseSide.class, name = "CHOOSE_SIDE"),
        @JsonSubTypes.Type(value = PlayerActionMessage.ChooseStarter.class, name = "CHOOSE_STARTER"),
        @JsonSubTypes.Type(value = PlayerActionMessage.PlaceActiveSetup.class, name = "PLACE_ACTIVE_SETUP"),
        @JsonSubTypes.Type(value = PlayerActionMessage.PlaceBenchSetup.class, name = "PLACE_BENCH_SETUP"),
        @JsonSubTypes.Type(value = PlayerActionMessage.ConfirmPlacement.class, name = "CONFIRM_PLACEMENT"),
        @JsonSubTypes.Type(value = PlayerActionMessage.MulliganBonus.class, name = "MULLIGAN_BONUS"),
        // In-game actions
        @JsonSubTypes.Type(value = PlayerActionMessage.PlaceBasic.class, name = "PLACE_BASIC"),
        @JsonSubTypes.Type(value = PlayerActionMessage.Evolve.class, name = "EVOLVE"),
        @JsonSubTypes.Type(value = PlayerActionMessage.AttachEnergy.class, name = "ATTACH_ENERGY"),
        @JsonSubTypes.Type(value = PlayerActionMessage.PlayTrainer.class, name = "PLAY_TRAINER"),
        @JsonSubTypes.Type(value = PlayerActionMessage.UseAbility.class, name = "USE_ABILITY"),
        @JsonSubTypes.Type(value = PlayerActionMessage.Retreat.class, name = "RETREAT"),
        @JsonSubTypes.Type(value = PlayerActionMessage.Attack.class, name = "ATTACK"),
        @JsonSubTypes.Type(value = PlayerActionMessage.EndTurn.class, name = "END_TURN"),
        @JsonSubTypes.Type(value = PlayerActionMessage.Promote.class, name = "PROMOTE"),
        @JsonSubTypes.Type(value = PlayerActionMessage.TakePrize.class, name = "TAKE_PRIZE"),
        @JsonSubTypes.Type(value = PlayerActionMessage.DeckSearchResult.class, name = "DECK_SEARCH_RESULT")
})
public sealed interface PlayerActionMessage
        permits PlayerActionMessage.ChooseSide,
                PlayerActionMessage.ChooseStarter,
                PlayerActionMessage.PlaceActiveSetup,
                PlayerActionMessage.PlaceBenchSetup,
                PlayerActionMessage.ConfirmPlacement,
                PlayerActionMessage.MulliganBonus,
                PlayerActionMessage.PlaceBasic,
                PlayerActionMessage.Evolve,
                PlayerActionMessage.AttachEnergy,
                PlayerActionMessage.PlayTrainer,
                PlayerActionMessage.UseAbility,
                PlayerActionMessage.Retreat,
                PlayerActionMessage.Attack,
                PlayerActionMessage.EndTurn,
                PlayerActionMessage.Promote,
                PlayerActionMessage.TakePrize,
                PlayerActionMessage.DeckSearchResult {

    /** Stable short name of the variant — handy for logging and the rejected payload. */
    String typeName();

    // ---- variants ----------------------------------------------------------

    /** {@code {"type":"PLACE_BASIC","cardId":"xy1-1","benchIndex":2}}. */
    record PlaceBasic(String cardId, int benchIndex) implements PlayerActionMessage {
        @Override public String typeName() { return "PLACE_BASIC"; }
    }

    /** {@code {"type":"EVOLVE","evolutionCardId":"xy1-2","target":{...}}}. */
    record Evolve(String evolutionCardId, BoardPositionDto target) implements PlayerActionMessage {
        @Override public String typeName() { return "EVOLVE"; }
    }

    /** {@code {"type":"ATTACH_ENERGY","energyCardId":"xy1-en","target":{...}}}. */
    record AttachEnergy(String energyCardId, BoardPositionDto target) implements PlayerActionMessage {
        @Override public String typeName() { return "ATTACH_ENERGY"; }
    }

    /**
     * {@code {"type":"PLAY_TRAINER","trainerCardId":"xy1-tr","targets":[...],"discardTargetCardId":"xy1-1","deckTargetCardIds":["xy1-5"]}}.
     * {@code discardTargetCardId} solo para cartas que apuntan al descarte (#402).
     * {@code deckTargetCardIds} solo para cartas que apuntan al mazo (#445).
     */
    record PlayTrainer(String trainerCardId, List<TargetRefDto> targets,
                       String discardTargetCardId, List<String> deckTargetCardIds)
            implements PlayerActionMessage {
        public PlayTrainer(String trainerCardId, List<TargetRefDto> targets) {
            this(trainerCardId, targets, null, null);
        }
        public PlayTrainer(String trainerCardId, List<TargetRefDto> targets, String discardTargetCardId) {
            this(trainerCardId, targets, discardTargetCardId, null);
        }
        @Override public String typeName() { return "PLAY_TRAINER"; }
    }

    /**
     * {@code {"type":"USE_ABILITY","source":{...},"abilityId":"...",
     * "targets":[...],"handDiscardCardId":"..."}}.
     * {@code targets} and {@code handDiscardCardId} are optional (#505 picker fields);
     * null when the ability requires no picker selection.
     */
    record UseAbility(BoardPositionDto source, String abilityId,
                      List<TargetRefDto> targets, String handDiscardCardId)
            implements PlayerActionMessage {
        /** Backward-compatible constructor for zero-picker abilities (#504). */
        public UseAbility(BoardPositionDto source, String abilityId) {
            this(source, abilityId, null, null);
        }
        @Override public String typeName() { return "USE_ABILITY"; }
    }

    /** {@code {"type":"RETREAT","replacement":{...},"energiesToDiscardIds":[...]}}. */
    record Retreat(BoardPositionDto replacement, List<String> energiesToDiscardIds)
            implements PlayerActionMessage {
        @Override public String typeName() { return "RETREAT"; }
    }

    /** {@code {"type":"ATTACK","attackName":"fire-spin","selectedTargets":[...]}}. */
    record Attack(String attackName, List<TargetRefDto> selectedTargets) implements PlayerActionMessage {
        @Override public String typeName() { return "ATTACK"; }
    }

    /** {@code {"type":"END_TURN"}} — the only payload-less action. */
    record EndTurn() implements PlayerActionMessage {
        @Override public String typeName() { return "END_TURN"; }
    }

    /**
     * {@code {"type":"PROMOTE","benchIndex":n}} — promueve un Pokémon de la banca
     * al puesto activo tras un KO (fase AWAIT_REPLACEMENT, #407).
     */
    record Promote(int benchIndex) implements PlayerActionMessage {
        @Override public String typeName() { return "PROMOTE"; }
    }

    /**
     * {@code {"type":"TAKE_PRIZE","prizeIndex":n}} — el atacante elige cuál
     * carta de su pila de premios reclamar tras un KO (fase
     * AWAIT_PRIZE_SELECTION, #409). El BE valida y mueve la carta a la mano.
     */
    record TakePrize(int prizeIndex) implements PlayerActionMessage {
        @Override public String typeName() { return "TAKE_PRIZE"; }
    }

    /**
     * {@code {"type":"DECK_SEARCH_RESULT","selectedCardIds":["xy1-1","xy1-2"],
     * "attachTargets":[{"ownerSlot":1,"position":{"slot":"ACTIVE"}}]}} —
     * el atacante devuelve las cartas elegidas de la búsqueda de mazo (fase
     * AWAIT_DECK_SEARCH, #464 Cat. B). {@code attachTargets} solo es relevante
     * cuando {@code destination == ATTACH_TO_ANY}; puede estar vacío o null
     * para HAND / BENCH.
     */
    record DeckSearchResult(List<String> selectedCardIds, List<TargetRefDto> attachTargets)
            implements PlayerActionMessage {
        public DeckSearchResult(List<String> selectedCardIds) {
            this(selectedCardIds, List.of());
        }
        @Override public String typeName() { return "DECK_SEARCH_RESULT"; }
    }

    // ---- Setup actions (RF-01a interactive, #349) ------------------------------

    /**
     * {@code {"type":"CHOOSE_SIDE","side":"HEADS"}} or {@code "TAILS"}.
     * Sent by the player chosen for the coin flip.
     */
    record ChooseSide(String side) implements PlayerActionMessage {
        @Override public String typeName() { return "CHOOSE_SIDE"; }
    }

    /**
     * {@code {"type":"CHOOSE_STARTER","choice":"SELF"}} or {@code "OPPONENT"}.
     * Sent by the coin-flip winner to decide who takes the first turn.
     */
    record ChooseStarter(String choice) implements PlayerActionMessage {
        @Override public String typeName() { return "CHOOSE_STARTER"; }
    }

    /**
     * {@code {"type":"PLACE_ACTIVE_SETUP","cardId":"xy1-1"}}.
     * Places a Basic Pokémon from hand into the Active slot during setup.
     */
    record PlaceActiveSetup(String cardId) implements PlayerActionMessage {
        @Override public String typeName() { return "PLACE_ACTIVE_SETUP"; }
    }

    /**
     * {@code {"type":"PLACE_BENCH_SETUP","cardId":"xy1-2","benchIndex":0}}.
     * Optionally places a Basic Pokémon from hand onto a Bench slot during setup.
     */
    record PlaceBenchSetup(String cardId, int benchIndex) implements PlayerActionMessage {
        @Override public String typeName() { return "PLACE_BENCH_SETUP"; }
    }

    /**
     * {@code {"type":"CONFIRM_PLACEMENT"}}.
     * Signals the player is ready (active placed). The match activates when both
     * players confirm or the placement timeout fires.
     */
    record ConfirmPlacement() implements PlayerActionMessage {
        @Override public String typeName() { return "CONFIRM_PLACEMENT"; }
    }

    /**
     * {@code {"type":"MULLIGAN_BONUS","cardsToDraw":1}}.
     * Chooses how many optional bonus cards to draw after an opponent mulligan.
     */
    record MulliganBonus(int cardsToDraw) implements PlayerActionMessage {
        @Override public String typeName() { return "MULLIGAN_BONUS"; }
    }
}
