package ar.edu.utn.frc.tup.piii.services;

import ar.edu.utn.frc.tup.piii.dtos.matches.ws.ErrorCode;

/**
 * Outcome of attempting to execute a {@code PlayerActionMessage} against a
 * match (#216). Sealed so the transport layer can pattern-match exhaustively
 * over the two states the service exposes to its callers.
 *
 * <p>{@code Accepted} carries no payload — the engine already mutated its
 * state in memory and published its events; broadcasting and persistence are
 * the listeners' responsibilities (#218, #221).</p>
 *
 * <p>{@code Rejected} carries everything the transport needs to build an
 * {@code ActionRejectedMessage}: a stable {@link ErrorCode}, a sanitised
 * Spanish {@code reason} and the {@code actionType} that was attempted
 * (nullable when the payload could not be deserialised into a known action).</p>
 */
public sealed interface ActionExecutionResult {

    /** The engine accepted and applied the action. */
    record Accepted() implements ActionExecutionResult { }

    /** The action was rejected at one of the controller-relevant gates. */
    record Rejected(ErrorCode errorCode, String reason, String actionType)
            implements ActionExecutionResult { }
}
