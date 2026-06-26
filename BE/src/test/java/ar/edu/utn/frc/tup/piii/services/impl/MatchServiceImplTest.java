package ar.edu.utn.frc.tup.piii.services.impl;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import ar.edu.utn.frc.tup.piii.decks.validation.DeckComposition;
import ar.edu.utn.frc.tup.piii.decks.validation.DeckRule;
import ar.edu.utn.frc.tup.piii.decks.validation.DeckRuleViolation;
import ar.edu.utn.frc.tup.piii.decks.validation.DeckValidationResult;
import ar.edu.utn.frc.tup.piii.decks.validation.DeckValidator;
import ar.edu.utn.frc.tup.piii.dtos.matches.JoinMatchResponseDto;
import ar.edu.utn.frc.tup.piii.dtos.matches.MatchCreatedResponseDto;
import ar.edu.utn.frc.tup.piii.dtos.matches.OpenMatchResponseDto;
import ar.edu.utn.frc.tup.piii.entities.DeckEntity;
import ar.edu.utn.frc.tup.piii.entities.UserEntity;
import ar.edu.utn.frc.tup.piii.entities.match.MatchEntity;
import ar.edu.utn.frc.tup.piii.entities.match.MatchPlayerEntity;
import ar.edu.utn.frc.tup.piii.entities.match.MatchStatus;
import ar.edu.utn.frc.tup.piii.entities.match.PlayerSlot;
import ar.edu.utn.frc.tup.piii.mappers.DeckMapper;
import ar.edu.utn.frc.tup.piii.mappers.MatchMapper;
import ar.edu.utn.frc.tup.piii.repositories.DeckRepository;
import ar.edu.utn.frc.tup.piii.repositories.match.MatchPlayerRepository;
import ar.edu.utn.frc.tup.piii.repositories.match.MatchRepository;
import ar.edu.utn.frc.tup.piii.services.MatchSetupService;
import ar.edu.utn.frc.tup.piii.services.exceptions.CannotJoinOwnMatchException;
import ar.edu.utn.frc.tup.piii.services.exceptions.DeckInvalidException;
import ar.edu.utn.frc.tup.piii.services.exceptions.DeckNotFoundException;
import ar.edu.utn.frc.tup.piii.services.exceptions.MatchFullException;
import ar.edu.utn.frc.tup.piii.services.exceptions.MatchNotFoundException;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.Spy;
import org.mockito.junit.jupiter.MockitoExtension;

/**
 * Unit tests for {@link MatchServiceImpl}: the deck check (ownership 404 +
 * validity 422) is mocked at the {@link DeckValidator}/{@link DeckRepository}
 * boundary so the tests focus on the match-creation and lobby-filtering logic.
 */
@ExtendWith(MockitoExtension.class)
class MatchServiceImplTest {

    private static final Long CREATOR_ID = 42L;
    private static final Long DECK_ID = 7L;
    private static final Long JOINER_ID = 99L;
    private static final Long MATCH_ID = 100L;

    @Mock
    private MatchRepository matchRepository;
    @Mock
    private MatchPlayerRepository matchPlayerRepository;
    @Mock
    private DeckRepository deckRepository;
    @Mock
    private DeckValidator deckValidator;
    @Mock
    private DeckMapper deckMapper;
    @Spy
    private MatchMapper matchMapper = new MatchMapper();
    @Mock
    private MatchSetupService setupService;

    @InjectMocks
    private MatchServiceImpl service;

    private UserEntity creator() {
        return UserEntity.builder().id(CREATOR_ID).username("juli").build();
    }

    @Test
    void createMatch_validDeck_savesWaitingMatchWithCreatorAsPlayerOne() {
        DeckEntity deck = DeckEntity.builder().id(DECK_ID).name("Fuego").build();
        when(deckRepository.findByIdAndUserIdAndDeletedFalse(DECK_ID, CREATOR_ID)).thenReturn(Optional.of(deck));
        when(deckMapper.toComposition(deck)).thenReturn(new DeckComposition(List.of()));
        when(deckValidator.validate(any())).thenReturn(DeckValidationResult.passed());
        when(matchRepository.save(any(MatchEntity.class))).thenAnswer(inv -> {
            MatchEntity m = inv.getArgument(0);
            m.setId(100L);
            return m;
        });

        MatchCreatedResponseDto result = service.createMatch(DECK_ID, creator());

        assertThat(result.getMatchId()).isEqualTo(100L);

        ArgumentCaptor<MatchEntity> matchCaptor = ArgumentCaptor.forClass(MatchEntity.class);
        verify(matchRepository).save(matchCaptor.capture());
        assertThat(matchCaptor.getValue().getStatus()).isEqualTo(MatchStatus.WAITING);

        ArgumentCaptor<MatchPlayerEntity> playerCaptor =
                ArgumentCaptor.forClass(MatchPlayerEntity.class);
        verify(matchPlayerRepository).save(playerCaptor.capture());
        MatchPlayerEntity player = playerCaptor.getValue();
        assertThat(player.getSlot()).isEqualTo(PlayerSlot.ONE);
        assertThat(player.getUser().getId()).isEqualTo(CREATOR_ID);
        assertThat(player.getDeck()).isSameAs(deck);
    }

    @Test
    void createMatch_deckNotOwnedOrMissing_throwsNotFound_andWritesNothing() {
        when(deckRepository.findByIdAndUserIdAndDeletedFalse(DECK_ID, CREATOR_ID)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.createMatch(DECK_ID, creator()))
                .isInstanceOf(DeckNotFoundException.class);

        verify(matchRepository, never()).save(any());
        verify(matchPlayerRepository, never()).save(any());
    }

    @Test
    void createMatch_invalidDeck_throwsInvalid_andWritesNothing() {
        DeckEntity deck = DeckEntity.builder().id(DECK_ID).name("Inválido").build();
        when(deckRepository.findByIdAndUserIdAndDeletedFalse(DECK_ID, CREATOR_ID)).thenReturn(Optional.of(deck));
        when(deckMapper.toComposition(deck)).thenReturn(new DeckComposition(List.of()));
        when(deckValidator.validate(any())).thenReturn(DeckValidationResult.failed(
                List.of(new DeckRuleViolation(DeckRule.SIZE_60, "tiene 1 carta"))));

        assertThatThrownBy(() -> service.createMatch(DECK_ID, creator()))
                .isInstanceOf(DeckInvalidException.class);

        verify(matchRepository, never()).save(any());
        verify(matchPlayerRepository, never()).save(any());
    }

    @Test
    void listOpenMatches_returnsOnlyWaitingMatchesNotOwnedByTheUser() {
        MatchPlayerEntity mine = creatorRow(1L, CREATOR_ID, "juli", 7L, "Mío");
        MatchPlayerEntity others = creatorRow(2L, 99L, "juan", 8L, "Ajeno");
        when(matchPlayerRepository.findByMatch_StatusAndSlot(MatchStatus.WAITING, PlayerSlot.ONE))
                .thenReturn(List.of(mine, others));

        List<OpenMatchResponseDto> open = service.listOpenMatches(CREATOR_ID);

        assertThat(open).hasSize(1);
        OpenMatchResponseDto dto = open.get(0);
        assertThat(dto.getMatchId()).isEqualTo(2L);
        assertThat(dto.getCreatorUsername()).isEqualTo("juan");
        assertThat(dto.getDeckId()).isEqualTo(8L);
        assertThat(dto.getDeckName()).isEqualTo("Ajeno");
    }

    @Test
    void listOpenMatches_currentUserIdNotPassedToMapper_whenNoOpenMatches() {
        when(matchPlayerRepository.findByMatch_StatusAndSlot(MatchStatus.WAITING, PlayerSlot.ONE))
                .thenReturn(List.of());

        assertThat(service.listOpenMatches(CREATOR_ID)).isEmpty();
        verify(matchMapper, never()).toOpenMatchDto(any());
    }

    // -----------------------------------------------------------------
    // joinMatch (#125)
    // -----------------------------------------------------------------

    private UserEntity joiner() {
        return UserEntity.builder().id(JOINER_ID).username("juan").build();
    }

    private MatchEntity waitingMatch() {
        return MatchEntity.builder().id(MATCH_ID).status(MatchStatus.WAITING).build();
    }

    @Test
    void joinMatch_validDeck_registersPlayerTwo_andTransitionsToSetup() {
        MatchEntity match = waitingMatch();
        DeckEntity deck = DeckEntity.builder().id(DECK_ID).name("Agua").build();
        when(matchRepository.findById(MATCH_ID)).thenReturn(Optional.of(match));
        when(matchPlayerRepository.findByMatchId(MATCH_ID))
                .thenReturn(List.of(creatorRow(MATCH_ID, CREATOR_ID, "juli", 8L, "Fuego")));
        when(deckRepository.findByIdAndUserIdAndDeletedFalse(DECK_ID, JOINER_ID)).thenReturn(Optional.of(deck));
        when(deckMapper.toComposition(deck)).thenReturn(new DeckComposition(List.of()));
        when(deckValidator.validate(any())).thenReturn(DeckValidationResult.passed());

        JoinMatchResponseDto result = service.joinMatch(MATCH_ID, DECK_ID, joiner());

        assertThat(result.getMatchId()).isEqualTo(MATCH_ID);

        ArgumentCaptor<MatchPlayerEntity> playerCaptor =
                ArgumentCaptor.forClass(MatchPlayerEntity.class);
        verify(matchPlayerRepository).save(playerCaptor.capture());
        MatchPlayerEntity p2 = playerCaptor.getValue();
        assertThat(p2.getSlot()).isEqualTo(PlayerSlot.TWO);
        assertThat(p2.getUser().getId()).isEqualTo(JOINER_ID);
        assertThat(p2.getDeck()).isSameAs(deck);

        // Persisted once: WAITING→SETUP. The SETUP→ACTIVE transition happens later,
        // when both players place their Active Pokémon (RF-01a interactive flow, #349).
        verify(matchRepository, times(1)).save(match);
        assertThat(match.getStatus()).isEqualTo(MatchStatus.SETUP);

        // RF-01a interactive setup: kicks off the coin-flip flow, match stays SETUP (#349)
        verify(setupService).startCoinFlip(MATCH_ID);
    }

    @Test
    void joinMatch_matchNotFound_throwsNotFound_andWritesNothing() {
        when(matchRepository.findById(MATCH_ID)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.joinMatch(MATCH_ID, DECK_ID, joiner()))
                .isInstanceOf(MatchNotFoundException.class);

        verify(matchPlayerRepository, never()).save(any());
        verify(matchRepository, never()).save(any());
    }

    @Test
    void joinMatch_matchNotWaiting_throwsMatchFull_andWritesNothing() {
        MatchEntity setup = MatchEntity.builder().id(MATCH_ID).status(MatchStatus.SETUP).build();
        when(matchRepository.findById(MATCH_ID)).thenReturn(Optional.of(setup));

        assertThatThrownBy(() -> service.joinMatch(MATCH_ID, DECK_ID, joiner()))
                .isInstanceOf(MatchFullException.class);

        verify(matchPlayerRepository, never()).save(any());
        verify(matchRepository, never()).save(any());
    }

    @Test
    void joinMatch_ownMatch_throwsCannotJoinOwn_andDoesNotValidateDeck() {
        when(matchRepository.findById(MATCH_ID)).thenReturn(Optional.of(waitingMatch()));
        when(matchPlayerRepository.findByMatchId(MATCH_ID))
                .thenReturn(List.of(creatorRow(MATCH_ID, JOINER_ID, "juan", 8L, "Fuego")));

        assertThatThrownBy(() -> service.joinMatch(MATCH_ID, DECK_ID, joiner()))
                .isInstanceOf(CannotJoinOwnMatchException.class);

        verify(deckValidator, never()).validate(any());
        verify(matchPlayerRepository, never()).save(any());
        verify(matchRepository, never()).save(any());
    }

    @Test
    void joinMatch_foreignOrMissingDeck_throwsNotFound_andDoesNotTransition() {
        when(matchRepository.findById(MATCH_ID)).thenReturn(Optional.of(waitingMatch()));
        when(matchPlayerRepository.findByMatchId(MATCH_ID))
                .thenReturn(List.of(creatorRow(MATCH_ID, CREATOR_ID, "juli", 8L, "Fuego")));
        when(deckRepository.findByIdAndUserIdAndDeletedFalse(DECK_ID, JOINER_ID)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.joinMatch(MATCH_ID, DECK_ID, joiner()))
                .isInstanceOf(DeckNotFoundException.class);

        verify(matchPlayerRepository, never()).save(any());
        verify(matchRepository, never()).save(any());
    }

    private MatchPlayerEntity creatorRow(
            Long matchId, Long userId, String username, Long deckId, String deckName) {
        MatchEntity match = MatchEntity.builder()
                .id(matchId)
                .status(MatchStatus.WAITING)
                .createdAt(LocalDateTime.now())
                .build();
        return MatchPlayerEntity.builder()
                .id(matchId)
                .match(match)
                .user(UserEntity.builder().id(userId).username(username).build())
                .deck(DeckEntity.builder().id(deckId).name(deckName).build())
                .slot(PlayerSlot.ONE)
                .build();
    }
}
