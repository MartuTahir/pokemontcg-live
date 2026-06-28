package ar.edu.utn.frc.tup.piii.mappers;

import static org.assertj.core.api.Assertions.assertThat;

import ar.edu.utn.frc.tup.piii.dtos.matches.OpponentViewDto;
import ar.edu.utn.frc.tup.piii.dtos.matches.PrizesDto;
import ar.edu.utn.frc.tup.piii.engine.model.board.CardInPlay;
import ar.edu.utn.frc.tup.piii.engine.model.state.GameState;
import ar.edu.utn.frc.tup.piii.engine.model.state.PlayerState;
import java.lang.reflect.Field;
import java.util.Arrays;
import java.util.Collection;
import java.util.Set;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/**
 * Data-leak guard for the perspective filtering (#219). The opponent must never
 * see private zones — hand cards, deck contents, or face-down prize cards.
 *
 * <p>Today that is enforced <strong>structurally</strong>: {@link OpponentViewDto}
 * simply has no field that could carry those cards. These tests make that
 * guarantee explicit and fail loudly the day someone:</p>
 * <ul>
 *   <li>adds a field to {@link PlayerState}/{@link GameState}/{@link CardInPlay}
 *       without classifying it (and teaching {@code MatchStateDtoMapper} how to
 *       surface it), or</li>
 *   <li>adds a field to {@link OpponentViewDto}/{@link PrizesDto} that could leak
 *       the opponent's private cards.</li>
 * </ul>
 *
 * <p>The classification sets below are the single source of truth for the
 * contract — keep them in sync with {@code MatchStateDtoMapper}.</p>
 */
class MatchStatePerspectiveWhitelistTest {

    /** Zones both players always see in full (board + discard). */
    private static final Set<String> PLAYER_STATE_PUBLIC = Set.of(
            "activePokemon", "bench", "discardPile");

    /** Private zones — surfaced only as a count (own hand is the single exception). */
    private static final Set<String> PLAYER_STATE_PRIVATE = Set.of(
            "hand", "deckPile", "prizeCards");

    /** Engine rule-enforcement flags — never observable to any player. */
    private static final Set<String> PLAYER_STATE_INTERNAL = Set.of(
            "energyAttachedThisTurn", "retreatedThisTurn",
            "supporterPlayedThisTurn", "stadiumPlayedThisTurn",
            "setupConfirmed");

    private static final Set<String> GAME_STATE_PUBLIC = Set.of(
            "matchState", "currentPhase", "currentPlayer", "turnNumber", "players", "sharedField",
            // RF-01a interactive setup fields (#349) — surfaced in MatchStateDto
            "setupPhase", "coinFlipChooser", "coinFlipWinner", "setupMulligans",
            "setupMulliganBonusChoices",
            // #407 — set de jugadores que deben promover tras un KO; el mapper lo
            // surface por jugador como needsActiveReplacement en MatchPlayerViewDto.
            "pendingPromotions",
            // #409 — contador de premios pendientes de elegir tras un KO; el mapper
            // lo surface como needsPrizeSelection en MatchPlayerViewDto.
            "pendingPrizeSelections",
            // #464 — jugador defensor que debe hacer el cambio forzado (Whirlwind / Fling Away);
            // el mapper lo surface como needsForcedSwitch en MatchPlayerViewDto.
            "pendingForcedSwitch",
            // #464 — spec de búsqueda de mazo pendiente; el mapper lo surface como
            // pendingDeckSearch en MatchStateDto para que el atacante sepa qué filtros aplicar.
            "pendingDeckSearch");

    /**
     * Engine-internal fields the mapper consumes but never serialises raw:
     * {@code startingPlayer} (turn-1 DRAW exception), the mulligan-bonus
     * setup counters (#349), and the #505 pending-trigger discriminators
     * ({@code pendingTriggerKind}, {@code pendingTriggerSource}) used by
     * {@code DefaultGameEngine.resolveDeckSearch()} to route ability-triggered
     * deck searches — never observable to either player.
     */
    private static final Set<String> GAME_STATE_INTERNAL = Set.of(
            "startingPlayer", "setupMulligans", "setupMulliganBonusChoices",
            // #505 — ability-vs-attack discriminator; engine-internal routing only.
            "pendingTriggerKind", "pendingTriggerSource",
            // #501 PR3 — nombre del ataque que disparó la búsqueda de mazo pendiente.
            // Solo se usa para enriquecer el DeckSearchResolvedEvent; nunca va al DTO.
            "pendingDeckSearchAttackName");

    /** Everything on an in-play Pokémon is public (both boards are visible). */
    private static final Set<String> CARD_IN_PLAY_PUBLIC = Set.of(
            "card", "damageCounters", "attachedEnergies", "attachedTool", "conditions", "enteredPlayThisTurn", "activeModifiers", "abilitiesUsedThisTurn");

    @Test
    @DisplayName("todo campo de PlayerState está clasificado (público/privado/interno)")
    void everyPlayerStateFieldIsClassified() {
        assertEveryFieldClassified(PlayerState.class,
                union(PLAYER_STATE_PUBLIC, PLAYER_STATE_PRIVATE, PLAYER_STATE_INTERNAL),
                "Nuevo campo en PlayerState. Clasificalo en MatchStatePerspectiveWhitelistTest "
                        + "(PUBLIC/PRIVATE/INTERNAL) y asegurate de que MatchStateDtoMapper lo trate según "
                        + "su categoría: los PRIVATE nunca van al oponente salvo como conteo.");
    }

    @Test
    @DisplayName("todo campo de GameState está clasificado")
    void everyGameStateFieldIsClassified() {
        assertEveryFieldClassified(GameState.class,
                union(GAME_STATE_PUBLIC, GAME_STATE_INTERNAL),
                "Nuevo campo en GameState. Clasificalo y revisá cómo lo expone MatchStateDtoMapper.");
    }

    @Test
    @DisplayName("todo campo de CardInPlay es público (las cartas en juego se ven)")
    void everyCardInPlayFieldIsPublic() {
        assertEveryFieldClassified(CardInPlay.class, CARD_IN_PLAY_PUBLIC,
                "Nuevo campo en CardInPlay. Agregalo a CARD_IN_PLAY_PUBLIC y mapealo en CardInPlayDto.");
    }

    @Test
    @DisplayName("OpponentViewDto no tiene ningún campo capaz de filtrar cartas privadas del rival")
    void opponentViewExposesNoPrivateCards() {
        Set<String> fields = declaredFieldNames(OpponentViewDto.class);

        assertThat(fields)
                .as("OpponentViewDto no debe exponer mano/mazo/premios del rival como cartas")
                .doesNotContain("hand", "deck", "deckPile", "prizeCards");
        // El único campo de cartas hacia el rival permitido es discardPile (público).
        assertThat(fields)
                .as("Campo nuevo en OpponentViewDto: confirmá que no filtra info privada del rival")
                .containsExactlyInAnyOrder("active", "bench", "handCount", "deckCount", "discardPile", "prizes",
                        // #407 — needsActiveReplacement es un boolean derivado de
                        // pendingPromotions; no expone cartas privadas del rival.
                        "needsActiveReplacement",
                        // #409 — needsPrizeSelection es un boolean derivado de
                        // pendingPrizeSelections; las cartas siguen face-down.
                        "needsPrizeSelection",
                        // #464 — needsForcedSwitch es un boolean derivado de
                        // pendingForcedSwitch; no expone cartas privadas del rival.
                        "needsForcedSwitch");
    }

    @Test
    @DisplayName("PrizesDto solo lleva conteos, nunca las cartas de premio (boca abajo)")
    void prizesDtoCarriesOnlyCounts() {
        boolean hasCollection = Arrays.stream(PrizesDto.class.getDeclaredFields())
                .filter(field -> !field.isSynthetic())
                .anyMatch(field -> Collection.class.isAssignableFrom(field.getType()));

        assertThat(hasCollection)
                .as("PrizesDto no debe tener colecciones: las cartas de premio están boca abajo")
                .isFalse();
    }

    // ---- helpers -----------------------------------------------------------

    private static void assertEveryFieldClassified(Class<?> type, Set<String> classified, String hint) {
        Set<String> unclassified = declaredFieldNames(type).stream()
                .filter(name -> !classified.contains(name))
                .collect(Collectors.toSet());

        assertThat(unclassified).as(hint).isEmpty();
    }

    private static Set<String> declaredFieldNames(Class<?> type) {
        // Skip synthetic fields — notably JaCoCo's `$jacocoData`, injected during
        // coverage runs, which would otherwise look like an unclassified field.
        return Arrays.stream(type.getDeclaredFields())
                .filter(field -> !field.isSynthetic())
                .map(Field::getName)
                .filter(name -> !name.startsWith("$"))
                .collect(Collectors.toSet());
    }

    @SafeVarargs
    private static Set<String> union(Set<String>... sets) {
        return Stream.of(sets).flatMap(Set::stream).collect(Collectors.toSet());
    }
}
