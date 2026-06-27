package ar.edu.utn.frc.tup.piii.services;

import ar.edu.utn.frc.tup.piii.dtos.matches.CardDto;
import ar.edu.utn.frc.tup.piii.dtos.matches.LogEntryDto;
import ar.edu.utn.frc.tup.piii.dtos.matches.MatchStateDto;
import ar.edu.utn.frc.tup.piii.dtos.matches.SurrenderResponseDto;
import ar.edu.utn.frc.tup.piii.engine.model.state.GameState;
import java.util.List;

/**
 * Persistence and read side of an in-flight match (#126): snapshotting the
 * engine state after each action, the append-only event log, reconstruction
 * after a restart, the perspective-filtered state read, and surrender.
 *
 * <p>The in-game rule execution (validating and applying a {@code PlayerAction})
 * is out of scope here — it belongs to the engine/transport layer of later
 * phases. This service is what that flow calls to persist and expose state.</p>
 */
public interface MatchStateService {

    /**
     * Serializes {@code state} and appends it as a new snapshot for the match,
     * assigning the next {@code seqInTurn} within {@code state.turnNumber}, and
     * refreshes the in-memory copy. Call after every relevant action (RF-05).
     *
     * @throws ar.edu.utn.frc.tup.piii.services.exceptions.MatchNotFoundException
     *         if the match does not exist (404)
     */
    void persistSnapshot(Long matchId, GameState state);

    /**
     * Rehydrates the match's latest snapshot into a {@code GameState} and caches
     * it. Forces a read from persistence (used on reconnect / explicit reload).
     *
     * @throws ar.edu.utn.frc.tup.piii.services.exceptions.MatchNotFoundException
     *         if the match does not exist or has no snapshot to reconstruct (404)
     */
    GameState reconstruct(Long matchId);

    /**
     * Returns the live in-memory {@code GameState} for the match, reconstructing
     * it from the latest persisted snapshot if the registry has nothing (e.g.
     * after a server restart). Returns {@code null} if no snapshot exists yet
     * (the match has not started any in-engine turn). Callers that mutate the
     * returned state are responsible for triggering the snapshot persistence
     * through the engine event flow — this method only reads.
     *
     * @throws ar.edu.utn.frc.tup.piii.services.exceptions.MatchNotFoundException
     *         if the match itself does not exist (404)
     */
    GameState getLiveState(Long matchId);

    /**
     * Returns the match state filtered to {@code userId}'s perspective: their
     * own hand is revealed, the opponent's only as a count (RF-05). If the match
     * has no snapshot yet, a lifecycle-only view is returned.
     *
     * @throws ar.edu.utn.frc.tup.piii.services.exceptions.MatchNotFoundException
     *         if the match does not exist or the user is not one of its players (404)
     */
    MatchStateDto getMatchState(Long matchId, Long userId);

    /**
     * Returns the match's chronological event log, optionally skipping turns
     * before {@code fromTurn} (inclusive) when it is non-null. Restricted to the
     * match's own players — the log is not public.
     *
     * @throws ar.edu.utn.frc.tup.piii.services.exceptions.MatchNotFoundException
     *         if the match does not exist or the user is not one of its players (404)
     */
    List<LogEntryDto> getLog(Long matchId, Long userId, Integer fromTurn);

    /**
     * Appends an immutable event to the match log with the next monotonic
     * {@code seq}, returning the assigned sequence number.
     *
     * @throws ar.edu.utn.frc.tup.piii.services.exceptions.MatchNotFoundException
     *         if the match does not exist (404)
     */
    long appendLog(Long matchId, int turnNumber, String eventType, String payload);

    /**
     * Marks the match {@code FINISHED} with the opponent as winner and
     * {@code SURRENDER} as the end reason, and logs the event.
     *
     * @throws ar.edu.utn.frc.tup.piii.services.exceptions.MatchNotFoundException
     *         if the match does not exist or the user is not one of its players (404)
     * @throws ar.edu.utn.frc.tup.piii.services.exceptions.MatchNotInProgressException
     *         if the match already finished or has no opponent to award (409)
     */
    SurrenderResponseDto surrender(Long matchId, Long userId);

    /**
     * Devuelve las cartas del mazo del jugador {@code userId} que son elegibles
     * para la carta Entrenador {@code trainerCardId} (#445: Great Ball, Professor's Letter).
     *
     * @throws ar.edu.utn.frc.tup.piii.services.exceptions.MatchNotFoundException
     *         si la partida no existe o el usuario no es participante (404)
     * @throws InvalidTrainerCardIdException  si la carta no es de modo 'deck' (400)
     * @throws CardNotInHandException         si la carta no está en la mano del jugador (403)
     */
    List<CardDto> getEligibleDeckCards(Long matchId, Long userId, String trainerCardId);
}
