package ar.edu.utn.frc.tup.piii.services;

import ar.edu.utn.frc.tup.piii.dtos.cards.ImportCardsResponseDto;

/**
 * Imports a full pokemontcg.io set into the local card cache (#15).
 *
 * <p>The contract is idempotent: running {@link #importSet(String)} twice with
 * the same {@code setId} must not duplicate rows. New cards count as
 * {@code imported}; cards already present count as {@code skipped}.</p>
 */
@FunctionalInterface
public interface CardImportService {

    /**
     * Pulls every card of the given set from pokemontcg.io and upserts them.
     *
     * @param setId pokemontcg.io set id, e.g. {@code "xy1"}.
     * @return a counters payload — see {@link ImportCardsResponseDto}.
     * @throws ar.edu.utn.frc.tup.piii.clients.pokemontcg.PokemonTcgClientException
     *     when the upstream API cannot be reached.
     */
    ImportCardsResponseDto importSet(String setId);
}
