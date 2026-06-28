package ar.edu.utn.frc.tup.piii.mappers;

import static org.assertj.core.api.Assertions.assertThat;

import ar.edu.utn.frc.tup.piii.dtos.matches.AbilityDto;
import ar.edu.utn.frc.tup.piii.dtos.matches.AttackDto;
import ar.edu.utn.frc.tup.piii.dtos.matches.CardDto;
import ar.edu.utn.frc.tup.piii.dtos.matches.LogEntryDto;
import ar.edu.utn.frc.tup.piii.dtos.matches.MatchStateDto;
import ar.edu.utn.frc.tup.piii.dtos.matches.PendingDeckSearchDto;
import ar.edu.utn.frc.tup.piii.engine.effect.CardFilter;
import ar.edu.utn.frc.tup.piii.engine.effect.DeckSearchSpec;
import ar.edu.utn.frc.tup.piii.engine.effect.SearchDestination;
import ar.edu.utn.frc.tup.piii.engine.model.board.CardInPlay;
import ar.edu.utn.frc.tup.piii.engine.model.card.Ability;
import ar.edu.utn.frc.tup.piii.engine.model.card.AbilityType;
import ar.edu.utn.frc.tup.piii.engine.model.card.Attack;
import ar.edu.utn.frc.tup.piii.engine.model.card.Card;
import ar.edu.utn.frc.tup.piii.engine.model.card.CardType;
import ar.edu.utn.frc.tup.piii.engine.model.card.ElementType;
import ar.edu.utn.frc.tup.piii.engine.model.state.GameState;
import ar.edu.utn.frc.tup.piii.engine.model.state.MatchState;
import ar.edu.utn.frc.tup.piii.engine.model.state.Player;
import ar.edu.utn.frc.tup.piii.engine.model.state.PlayerState;
import ar.edu.utn.frc.tup.piii.engine.model.state.StadiumInPlay;
import ar.edu.utn.frc.tup.piii.engine.model.state.TurnPhase;
import ar.edu.utn.frc.tup.piii.entities.match.MatchLogEntity;
import ar.edu.utn.frc.tup.piii.entities.match.MatchStatus;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.EnumSet;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;

/**
 * Unit tests for the perspective filtering of {@link MatchStateDtoMapper}. The
 * central rule: the opponent's hand is exposed only as a count (RF-05).
 */
class MatchStateDtoMapperTest {

    private final MatchStateDtoMapper mapper = new MatchStateDtoMapper();

    private Card card(String id) {
        return card(id, null);
    }

    private Card card(String id, List<Attack> attacks) {
        return Card.builder()
                .id(id)
                .name("Card " + id)
                .type(CardType.POKEMON_BASICO)
                .imageUrl("https://images.pokemontcg.io/xy1/" + id + ".png")
                .attacks(attacks)
                .build();
    }

    private Attack attack(String name, Integer baseDamage,
            List<ElementType> energyCost, String effectText) {
        return attack(name, null, baseDamage, energyCost, effectText);
    }

    private Attack attack(String name, String nameEs, Integer baseDamage,
            List<ElementType> energyCost, String effectText) {
        return Attack.builder()
                .name(name)
                .nameEs(nameEs)
                .baseDamage(baseDamage)
                .energyCost(energyCost)
                .effectText(effectText)
                .build();
    }

    private GameState activeState() {
        PlayerState one = PlayerState.builder()
                .activePokemon(CardInPlay.builder().card(card("xy1-active1")).damageCounters(3).build())
                .hand(new ArrayList<>(List.of(card("xy1-h1"), card("xy1-h2"))))
                .deckPile(new ArrayDeque<>(List.of(card("xy1-d1"), card("xy1-d2"), card("xy1-d3"))))
                .prizeCards(new ArrayList<>(List.of(card("xy1-p1"), card("xy1-p2"))))
                .build();
        PlayerState two = PlayerState.builder()
                .activePokemon(CardInPlay.builder().card(card("xy1-active2")).build())
                .hand(new ArrayList<>(List.of(card("xy1-o1"), card("xy1-o2"), card("xy1-o3"))))
                .deckPile(new ArrayDeque<>(List.of(card("xy1-od1"))))
                .build();
        Map<Player, PlayerState> players = new EnumMap<>(Player.class);
        players.put(Player.ONE, one);
        players.put(Player.TWO, two);
        return GameState.builder()
                .matchState(MatchState.ACTIVE)
                .currentPhase(TurnPhase.MAIN)
                .currentPlayer(Player.ONE)
                .startingPlayer(Player.ONE)
                .turnNumber(3)
                .players(players)
                .build();
    }

    @Test
    void revealsOwnHandButOnlyOpponentHandCount() {
        MatchStateDto dto = mapper.toMatchStateDto(
                10L, MatchStatus.ACTIVE, activeState(), Player.ONE, "player", "opponent", null, null, List.of());

        assertThat(dto.getYou().getHand()).extracting(CardDto::getId)
                .containsExactly("xy1-h1", "xy1-h2");
        assertThat(dto.getYou().getHand()).extracting(CardDto::getImageUrl)
                .containsExactly(
                        "https://images.pokemontcg.io/xy1/xy1-h1.png",
                        "https://images.pokemontcg.io/xy1/xy1-h2.png");
        assertThat(dto.getOpponent().getHandCount()).isEqualTo(3);
        // OpponentViewDto has no hand field at all — leak is impossible by construction.
    }

    @Test
    void mapsCountsAndTurnFromTheRequesterPerspective() {
        MatchStateDto dto = mapper.toMatchStateDto(
                10L, MatchStatus.ACTIVE, activeState(), Player.ONE, "player", "opponent", null, null, List.of());

        assertThat(dto.getState()).isEqualTo("ACTIVE");
        // youSlot identifica al viewer: P1 ⇒ 1, y currentTurn.player coincide ⇒ es su turno.
        assertThat(dto.getYouSlot()).isEqualTo(1);
        assertThat(dto.getCurrentTurn().getPlayer()).isEqualTo(dto.getYouSlot());
        assertThat(dto.getYou().getDeckCount()).isEqualTo(3);
        assertThat(dto.getYou().getActive().getDamageCounters()).isEqualTo(3);
        assertThat(dto.getYou().getPrizes().getRemaining()).isEqualTo(2);
        assertThat(dto.getYou().getPrizes().getTaken()).isEqualTo(4);
        assertThat(dto.getOpponent().getDeckCount()).isEqualTo(1);
        assertThat(dto.getCurrentTurn().getPlayer()).isEqualTo(1);
        assertThat(dto.getCurrentTurn().getPhase()).isEqualTo("MAIN");
        assertThat(dto.getCurrentTurn().getTurnNumber()).isEqualTo(3);
    }

    @Test
    void swapsYouAndOpponentWhenViewedFromPlayerTwo() {
        MatchStateDto dto = mapper.toMatchStateDto(
                10L, MatchStatus.ACTIVE, activeState(), Player.TWO, "player", "opponent", null, null, List.of());

        // From P2's perspective "you" is the slot-TWO board (hand of 3).
        assertThat(dto.getYouSlot()).isEqualTo(2);
        assertThat(dto.getYou().getHand()).extracting(CardDto::getId)
                .containsExactly("xy1-o1", "xy1-o2", "xy1-o3");
        assertThat(dto.getOpponent().getHandCount()).isEqualTo(2);
    }

    @Test
    void mapsCardAttacksIntoTheMatchWire() {
        Card attacker = card("xy1-attack", List.of(
                attack("Razor Leaf", "Hoja Afilada", 30,
                        List.of(ElementType.GRASS, ElementType.COLORLESS), null),
                attack("Poison Powder", null, null, List.of(ElementType.GRASS),
                        "The Defending Pokemon is now Poisoned.")));
        PlayerState one = PlayerState.builder()
                .activePokemon(CardInPlay.builder().card(attacker).build())
                .hand(new ArrayList<>(List.of(attacker)))
                .build();
        PlayerState two = PlayerState.builder()
                .activePokemon(CardInPlay.builder().card(card("xy1-defender")).build())
                .build();
        Map<Player, PlayerState> players = new EnumMap<>(Player.class);
        players.put(Player.ONE, one);
        players.put(Player.TWO, two);
        GameState state = GameState.builder()
                .matchState(MatchState.ACTIVE)
                .currentPhase(TurnPhase.ATTACK)
                .currentPlayer(Player.ONE)
                .startingPlayer(Player.ONE)
                .turnNumber(1)
                .players(players)
                .build();

        MatchStateDto dto = mapper.toMatchStateDto(
                10L, MatchStatus.ACTIVE, state, Player.ONE, null, null, null, null, List.of());

        assertThat(dto.getYou().getActive().getCard().getAttacks())
                .extracting(AttackDto::getName)
                .containsExactly("Razor Leaf", "Poison Powder");
        assertThat(dto.getYou().getActive().getCard().getAttacks())
                .extracting(AttackDto::getNameEs)
                .containsExactly("Hoja Afilada", null); // ES name carried; null when absent
        assertThat(dto.getYou().getActive().getCard().getAttacks().get(0).getBaseDamage()).isEqualTo(30);
        assertThat(dto.getYou().getActive().getCard().getAttacks().get(0).getEnergyCost())
                .containsExactly("GRASS", "COLORLESS");
        assertThat(dto.getYou().getActive().getCard().getAttacks().get(0).getEffectText()).isNull();
        assertThat(dto.getYou().getActive().getCard().getAttacks().get(1).getBaseDamage()).isNull();
        assertThat(dto.getYou().getActive().getCard().getAttacks().get(1).getEnergyCost())
                .containsExactly("GRASS");
        assertThat(dto.getYou().getActive().getCard().getAttacks().get(1).getEffectText())
                .isEqualTo("The Defending Pokemon is now Poisoned.");
        assertThat(dto.getYou().getHand().get(0).getAttacks()).hasSize(2);
    }

    @Test
    void mapsCardsWithoutAttacksAsEmptyLists() {
        MatchStateDto dto = mapper.toMatchStateDto(
                10L, MatchStatus.ACTIVE, activeState(), Player.ONE, null, null, null, null, List.of());

        assertThat(dto.getYou().getActive().getCard().getAttacks()).isEmpty();
        assertThat(dto.getYou().getHand()).extracting(CardDto::getAttacks)
                .allSatisfy(attacks -> assertThat(attacks).isEmpty());
        assertThat(dto.getOpponent().getActive().getCard().getAttacks()).isEmpty();
    }

    @Test
    void buildsLifecycleOnlyViewWhenNoEngineStateYet() {
        MatchStateDto dto = mapper.toMatchStateDto(
                10L, MatchStatus.WAITING, null, Player.ONE, "player", "opponent", null, null, List.of());

        assertThat(dto.getState()).isEqualTo("WAITING");
        // youSlot está presente aun sin snapshot del engine (se deriva de la perspectiva).
        assertThat(dto.getYouSlot()).isEqualTo(1);
        assertThat(dto.getYou().getHand()).isEmpty();
        assertThat(dto.getOpponent().getHandCount()).isZero();
        assertThat(dto.getCurrentTurn()).isNull();
        assertThat(dto.getWinner()).isNull();
    }

    @Test
    void passesWinnerThrough() {
        MatchStateDto dto = mapper.toMatchStateDto(
                10L, MatchStatus.FINISHED, activeState(), Player.ONE, "player", "opponent", 2, null, List.of());

        assertThat(dto.getWinner()).isEqualTo(2);
    }

    @Test
    void passesEndReasonThrough() {
        MatchStateDto dto = mapper.toMatchStateDto(
                10L, MatchStatus.FINISHED, activeState(), Player.ONE, "player", "opponent", 2, "SURRENDER", List.of());

        assertThat(dto.getEndReason()).isEqualTo("SURRENDER");
    }

    @Test
    void discardBenchAndStadiumArePublicForBothSides() {
        CardInPlay myBench = CardInPlay.builder()
                .card(card("xy1-bench1"))
                .attachedEnergies(new ArrayList<>(List.of(card("xy1-energy1"))))
                .build();
        PlayerState one = PlayerState.builder()
                .activePokemon(CardInPlay.builder().card(card("xy1-a1")).build())
                .bench(new ArrayList<>(List.of(myBench)))
                .discardPile(new ArrayList<>(List.of(card("xy1-disc1"))))
                .build();
        PlayerState two = PlayerState.builder()
                .activePokemon(CardInPlay.builder().card(card("xy1-a2")).build())
                .bench(new ArrayList<>(List.of(CardInPlay.builder().card(card("xy1-bench2")).build())))
                .discardPile(new ArrayList<>(List.of(card("xy1-disc2"), card("xy1-disc3"))))
                .build();
        Map<Player, PlayerState> players = new EnumMap<>(Player.class);
        players.put(Player.ONE, one);
        players.put(Player.TWO, two);
        GameState state = GameState.builder()
                .matchState(MatchState.ACTIVE)
                .currentPhase(TurnPhase.MAIN)
                .currentPlayer(Player.ONE)
                .startingPlayer(Player.ONE)
                .turnNumber(3)
                .players(players)
                .sharedField(StadiumInPlay.builder().card(card("xy1-stadium")).owner(Player.ONE).build())
                .build();

        MatchStateDto dto = mapper.toMatchStateDto(10L, MatchStatus.ACTIVE, state, Player.ONE, "player", "opponent", null, null, List.of());

        // Descarte: público y completo en ambos lados.
        assertThat(dto.getYou().getDiscardPile()).extracting(CardDto::getId).containsExactly("xy1-disc1");
        assertThat(dto.getOpponent().getDiscardPile()).extracting(CardDto::getId)
                .containsExactly("xy1-disc2", "xy1-disc3");
        // Banca: pública en ambos lados; las energías del rival se ven.
        assertThat(dto.getYou().getBench().get(0).getAttachedEnergies()).extracting(CardDto::getId)
                .containsExactly("xy1-energy1");
        assertThat(dto.getOpponent().getBench()).extracting(b -> b.getCard().getId())
                .containsExactly("xy1-bench2");
        // Estadio compartido: público.
        assertThat(dto.getSharedStadium().getCard().getId()).isEqualTo("xy1-stadium");
    }

    @Test
    void needsActiveReplacementTrueForPerspectiveWithPendingPromotion() {
        GameState state = activeState();
        state.setPendingPromotions(EnumSet.of(Player.ONE));
        // #409 — el flag se activa solo cuando estamos efectivamente en
        // AWAIT_REPLACEMENT (no durante el AWAIT_PRIZE_SELECTION previo).
        state.setCurrentPhase(TurnPhase.AWAIT_REPLACEMENT);

        MatchStateDto dto = mapper.toMatchStateDto(
                10L, MatchStatus.ACTIVE, state, Player.ONE, "player", "opponent", null, null, List.of());

        assertThat(dto.getYou().isNeedsActiveReplacement()).isTrue();
        assertThat(dto.getOpponent().isNeedsActiveReplacement()).isFalse();
    }

    @Test
    void needsActiveReplacementFalseDuringAwaitPrizeSelection() {
        // #409 — durante AWAIT_PRIZE_SELECTION pendingPromotions ya está poblado
        // (lo seteó el AttackProcessor), pero el FE NO debe activar la UI de
        // promoción hasta que la pila de premios se drene y la fase pase a
        // AWAIT_REPLACEMENT. Si el flag se activa antes, el defensor clickea
        // bench y el validator rechaza (solo TAKE_PRIZE durante AWAIT_PRIZE).
        GameState state = activeState();
        state.setPendingPromotions(EnumSet.of(Player.ONE));
        state.setPendingPrizeSelections(1);
        state.setCurrentPhase(TurnPhase.AWAIT_PRIZE_SELECTION);

        MatchStateDto dto = mapper.toMatchStateDto(
                10L, MatchStatus.ACTIVE, state, Player.ONE, "player", "opponent", null, null, List.of());

        assertThat(dto.getYou().isNeedsActiveReplacement())
                .as("Aún durante AWAIT_PRIZE_SELECTION, needsActiveReplacement debe ser false")
                .isFalse();
    }

    @Test
    void needsActiveReplacementFalseWhenNoPendingPromotions() {
        MatchStateDto dto = mapper.toMatchStateDto(
                10L, MatchStatus.ACTIVE, activeState(), Player.ONE, "player", "opponent", null, null, List.of());

        assertThat(dto.getYou().isNeedsActiveReplacement()).isFalse();
        assertThat(dto.getOpponent().isNeedsActiveReplacement()).isFalse();
    }

    @Test
    void needsPrizeSelectionTrueForCurrentPlayerWithPendingPrizes() {
        GameState state = activeState();
        state.setPendingPrizeSelections(1);
        state.setCurrentPlayer(Player.ONE);

        MatchStateDto dto = mapper.toMatchStateDto(
                10L, MatchStatus.ACTIVE, state, Player.ONE, "player", "opponent", null, null, List.of());

        assertThat(dto.getYou().isNeedsPrizeSelection())
                .as("#409: el atacante (currentPlayer) ve needsPrizeSelection=true")
                .isTrue();
        assertThat(dto.getOpponent().isNeedsPrizeSelection())
                .as("#409: el rival informa que el atacante está eligiendo premio")
                .isFalse();
    }

    @Test
    void needsPrizeSelectionFalseForDefenderEvenWithPendingPrizes() {
        // #409: el premio lo gana el atacante (currentPlayer), no el KO'd.
        GameState state = activeState();
        state.setPendingPrizeSelections(1);
        state.setCurrentPlayer(Player.ONE);

        MatchStateDto dto = mapper.toMatchStateDto(
                10L, MatchStatus.ACTIVE, state, Player.TWO, "player", "opponent", null, null, List.of());

        assertThat(dto.getYou().isNeedsPrizeSelection())
                .as("#409: el defensor nunca debe needsPrizeSelection")
                .isFalse();
        assertThat(dto.getOpponent().isNeedsPrizeSelection())
                .as("#409: el defensor SÍ ve que el rival está eligiendo")
                .isTrue();
    }

    @Test
    void needsPrizeSelectionFalseWhenNoPendingPrizes() {
        MatchStateDto dto = mapper.toMatchStateDto(
                10L, MatchStatus.ACTIVE, activeState(), Player.ONE, "player", "opponent", null, null, List.of());

        assertThat(dto.getYou().isNeedsPrizeSelection()).isFalse();
        assertThat(dto.getOpponent().isNeedsPrizeSelection()).isFalse();
    }

    // ---- #464 needsForcedSwitch -------------------------------------------------

    @Test
    void needsForcedSwitchTrueForDefender() {
        GameState state = activeState();
        state.setPendingForcedSwitch(Player.TWO);
        state.setCurrentPhase(TurnPhase.AWAIT_FORCED_SWITCH);

        MatchStateDto dto = mapper.toMatchStateDto(
                10L, MatchStatus.ACTIVE, state, Player.TWO, "p", "opp", null, null, List.of());

        assertThat(dto.getYou().isNeedsForcedSwitch())
                .as("el defensor ve needsForcedSwitch=true")
                .isTrue();
        assertThat(dto.getOpponent().isNeedsForcedSwitch())
                .as("el atacante ve que el rival necesita hacer el switch")
                .isFalse();
    }

    @Test
    void needsForcedSwitchFalseWhenNoPendingSwitch() {
        MatchStateDto dto = mapper.toMatchStateDto(
                10L, MatchStatus.ACTIVE, activeState(), Player.ONE, "p", "opp", null, null, List.of());

        assertThat(dto.getYou().isNeedsForcedSwitch()).isFalse();
        assertThat(dto.getOpponent().isNeedsForcedSwitch()).isFalse();
    }

    // ---- #464 pendingDeckSearch -------------------------------------------------

    @Test
    void pendingDeckSearchSurfacedOnlyToAttacker() {
        GameState state = activeState();
        state.setCurrentPhase(TurnPhase.AWAIT_DECK_SEARCH);
        state.setCurrentPlayer(Player.ONE);
        state.setPendingDeckSearch(new DeckSearchSpec(3, CardFilter.any(), SearchDestination.HAND));

        MatchStateDto attackerDto = mapper.toMatchStateDto(
                10L, MatchStatus.ACTIVE, state, Player.ONE, "p", "opp", null, null, List.of());
        MatchStateDto defenderDto = mapper.toMatchStateDto(
                10L, MatchStatus.ACTIVE, state, Player.TWO, "p", "opp", null, null, List.of());

        assertThat(attackerDto.getPendingDeckSearch())
                .as("el atacante recibe el spec")
                .isNotNull();
        assertThat(defenderDto.getPendingDeckSearch())
                .as("el defensor no recibe el spec")
                .isNull();
    }

    @Test
    void pendingDeckSearchContainsCorrectFieldsAndEligibleIds() {
        GameState state = activeState();
        // Player ONE has deck: xy1-d1, xy1-d2, xy1-d3 (all type POKEMON_BASICO)
        // Filter by name "Card xy1-d1" — only one card qualifies.
        state.setCurrentPhase(TurnPhase.AWAIT_DECK_SEARCH);
        state.setCurrentPlayer(Player.ONE);
        state.setPendingDeckSearch(
                new DeckSearchSpec(2, CardFilter.byName("Card xy1-d1"), SearchDestination.BENCH));

        MatchStateDto dto = mapper.toMatchStateDto(
                10L, MatchStatus.ACTIVE, state, Player.ONE, "p", "opp", null, null, List.of());

        PendingDeckSearchDto spec = dto.getPendingDeckSearch();
        assertThat(spec.maxCount()).isEqualTo(2);
        assertThat(spec.filterDescription()).isEqualTo("byName:Card xy1-d1");
        assertThat(spec.destination()).isEqualTo("BENCH");
        assertThat(spec.eligibleCardIds()).containsExactly("xy1-d1");
    }

    @Test
    void pendingDeckSearchNullWhenPhaseIsNotAwaitDeckSearch() {
        GameState state = activeState();
        state.setCurrentPhase(TurnPhase.MAIN);
        state.setCurrentPlayer(Player.ONE);
        state.setPendingDeckSearch(new DeckSearchSpec(1, CardFilter.any(), SearchDestination.HAND));

        MatchStateDto dto = mapper.toMatchStateDto(
                10L, MatchStatus.ACTIVE, state, Player.ONE, "p", "opp", null, null, List.of());

        assertThat(dto.getPendingDeckSearch()).isNull();
    }

    @Test
    void mapsLogEntryFromEntity() {
        MatchLogEntity entity = MatchLogEntity.builder()
                .seq(5L).turnNumber(2).eventType("ATTACK_RESOLVED").payload("{\"dmg\":30}")
                .build();

        LogEntryDto dto = mapper.toLogEntryDto(entity);

        assertThat(dto.getSeq()).isEqualTo(5L);
        assertThat(dto.getTurnNumber()).isEqualTo(2);
        assertThat(dto.getEventType()).isEqualTo("ATTACK_RESOLVED");
        assertThat(dto.getPayload()).isEqualTo("{\"dmg\":30}");
    }

    // ---- T8 / abilities in CardDto -------------------------------------------------

    @Test
    void toCardDtoIncludesAbilities() {
        // T8: toCardDto() must include AbilityDtos with abilityType as String.
        Ability mysticalFire = Ability.builder()
                .name("Mystical Fire")
                .text("Discard a [R] Energy.")
                .abilityType(AbilityType.ACTIVATED)
                .build();
        Card delphox = Card.builder()
                .id("xy1-26")
                .name("Delphox")
                .type(ar.edu.utn.frc.tup.piii.engine.model.card.CardType.POKEMON_FASE_2)
                .abilities(List.of(mysticalFire))
                .build();

        PlayerState one = PlayerState.builder()
                .activePokemon(CardInPlay.builder().card(delphox).build())
                .hand(new ArrayList<>(List.of(delphox)))
                .build();
        Map<Player, PlayerState> players = new EnumMap<>(Player.class);
        players.put(Player.ONE, one);
        players.put(Player.TWO, PlayerState.builder()
                .activePokemon(CardInPlay.builder().card(card("xy1-opp")).build())
                .build());
        GameState state = GameState.builder()
                .matchState(ar.edu.utn.frc.tup.piii.engine.model.state.MatchState.ACTIVE)
                .currentPhase(TurnPhase.MAIN)
                .currentPlayer(Player.ONE)
                .startingPlayer(Player.ONE)
                .turnNumber(1)
                .players(players)
                .build();

        MatchStateDto dto = mapper.toMatchStateDto(
                10L, MatchStatus.ACTIVE, state, Player.ONE, null, null, null, null, List.of());

        assertThat(dto.getYou().getActive().getCard().getAbilities()).hasSize(1);
        AbilityDto mapped = dto.getYou().getActive().getCard().getAbilities().get(0);
        assertThat(mapped.getName()).isEqualTo("Mystical Fire");
        assertThat(mapped.getText()).isEqualTo("Discard a [R] Energy.");
        assertThat(mapped.getAbilityType()).isEqualTo("ACTIVATED"); // enum → String
    }

    @Test
    void toCardDtoReturnsEmptyAbilitiesListWhenCardHasNone() {
        // Cards without abilities must yield an empty list, never null.
        MatchStateDto dto = mapper.toMatchStateDto(
                10L, MatchStatus.ACTIVE, activeState(), Player.ONE, null, null, null, null, List.of());

        assertThat(dto.getYou().getActive().getCard().getAbilities())
                .isNotNull().isEmpty();
    }

    @Test
    void toCardInPlayDtoMapsAbilitiesUsedThisTurn() {
        GameState state = activeState();
        state.getPlayers().get(Player.ONE).getActivePokemon()
                .getAbilitiesUsedThisTurn().add("Mystical Fire");

        MatchStateDto dto = mapper.toMatchStateDto(
                10L, MatchStatus.ACTIVE, state, Player.ONE, null, null, null, null, List.of());

        assertThat(dto.getYou().getActive().getAbilitiesUsedThisTurn())
                .containsExactly("Mystical Fire");
    }
}
