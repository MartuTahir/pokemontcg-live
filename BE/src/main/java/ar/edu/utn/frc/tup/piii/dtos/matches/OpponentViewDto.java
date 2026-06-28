package ar.edu.utn.frc.tup.piii.dtos.matches;

import java.util.List;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * The opponent's board as the requesting player is allowed to see it. The
 * opponent's hand is exposed <strong>only as a count</strong> ({@code handCount})
 * — never its content (RF-05 / RNF-05). Deck is likewise count-only; active,
 * bench and discard are public.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class OpponentViewDto {

    private CardInPlayDto active;
    private List<CardInPlayDto> bench;
    private int handCount;
    private int deckCount;
    private List<CardDto> discardPile;
    private PrizesDto prizes;
    private boolean needsActiveReplacement;

    /**
     * #409 — {@code true} when the opponent has just caused a KO and is choosing
     * a Prize card. The defender's FE uses this to gate its own actions while
     * the attacker resolves the prize selection. Never exposes the card content.
     */
    private boolean needsPrizeSelection;

    /**
     * #464 — {@code true} when the opponent is the defender who must swap their
     * Active Pokémon with a Benched one (Whirlwind / Fling Away family).
     */
    private boolean needsForcedSwitch;
}
