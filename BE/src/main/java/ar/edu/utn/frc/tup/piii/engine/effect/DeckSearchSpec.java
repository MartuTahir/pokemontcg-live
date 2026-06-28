package ar.edu.utn.frc.tup.piii.engine.effect;

/**
 * Immutable description of a deck-search pause (#464 Cat. B). Set on
 * {@code AttackContext} by a {@link DeckSearchEffect}, propagated to
 * {@code GameState.pendingDeckSearch} by {@code DefaultAttackProcessor}, and
 * consumed by {@code DefaultGameEngine.resolveDeckSearch} when the player
 * submits a {@code DeckSearchResultAction}.
 *
 * @param maxCount    maximum number of cards the player may take (≥ 1)
 * @param filter      which cards are eligible to be chosen
 * @param destination where the selected cards go
 */
public record DeckSearchSpec(int maxCount, CardFilter filter, SearchDestination destination) {
}
