package ar.edu.utn.frc.tup.piii.engine.effect;

import ar.edu.utn.frc.tup.piii.engine.damage.AttackContext;

/**
 * Post-damage effect for deck-search attacks (#464 Cat. B): Frogadier Water
 * Duplicates, Sylveon Magical Ribbon, Xerneas Geomancy, Diancie Sparkling Wish.
 *
 * <p>Signals that the attacking player must search their deck for cards matching
 * the given {@link DeckSearchSpec} before the turn ends. The actual search is
 * deferred: this effect only sets the spec in the {@link AttackContext};
 * {@code DefaultAttackProcessor} reads it and stores it on {@code GameState},
 * which then drives the
 * {@link ar.edu.utn.frc.tup.piii.engine.model.state.TurnPhase#AWAIT_DECK_SEARCH}
 * pause. The player resolves the pause by submitting a
 * {@code DeckSearchResultAction}.</p>
 *
 * <p>This class is stateless: a single instance may be shared if the same spec
 * applies to multiple attacks.</p>
 */
public final class DeckSearchEffect implements AttackEffectStrategy {

    private final DeckSearchSpec spec;

    public DeckSearchEffect(DeckSearchSpec spec) {
        this.spec = spec;
    }

    @Override
    public void applyPostDamage(AttackContext ctx) {
        ctx.setPendingDeckSearch(spec);
    }
}
