package ar.edu.utn.frc.tup.piii.services.impl;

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
import ar.edu.utn.frc.tup.piii.services.MatchService;
import ar.edu.utn.frc.tup.piii.services.MatchSetupService;
import ar.edu.utn.frc.tup.piii.services.exceptions.CannotJoinOwnMatchException;
import ar.edu.utn.frc.tup.piii.services.exceptions.DeckInvalidException;
import ar.edu.utn.frc.tup.piii.services.exceptions.DeckNotFoundException;
import ar.edu.utn.frc.tup.piii.services.exceptions.MatchFullException;
import ar.edu.utn.frc.tup.piii.services.exceptions.MatchNotFoundException;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Default {@link MatchService}. Reuses the existing {@link DeckValidator} for the
 * RF-04 deck check (no rule is re-implemented here) and the deck ownership lookup
 * for the 404, so an invalid or foreign deck is rejected before any match row is
 * written.
 */
@Service
@RequiredArgsConstructor
@Transactional
public class MatchServiceImpl implements MatchService {

    private final MatchRepository matchRepository;
    private final MatchPlayerRepository matchPlayerRepository;
    private final DeckRepository deckRepository;
    private final DeckValidator deckValidator;
    private final DeckMapper deckMapper;
    private final MatchMapper matchMapper;
    private final MatchSetupService setupService;

    @Override
    public MatchCreatedResponseDto createMatch(Long deckId, UserEntity creator) {
        DeckEntity deck = requireValidOwnedDeck(deckId, creator.getId());

        MatchEntity match = matchRepository.save(MatchEntity.builder()
                .status(MatchStatus.WAITING)
                .suddenDeathRounds(0)
                .build());
        matchPlayerRepository.save(MatchPlayerEntity.builder()
                .match(match)
                .user(creator)
                .deck(deck)
                .slot(PlayerSlot.ONE)
                .build());

        return MatchCreatedResponseDto.builder().matchId(match.getId()).build();
    }

    @Override
    public JoinMatchResponseDto joinMatch(Long matchId, Long deckId, UserEntity joiner) {
        MatchEntity match = matchRepository.findById(matchId)
                .orElseThrow(() -> new MatchNotFoundException(
                        "Partida " + matchId + " no encontrada."));

        // Only a WAITING match has a free second slot — any other status means it
        // is already full or in progress.
        if (match.getStatus() != MatchStatus.WAITING) {
            throw new MatchFullException(
                    "La partida " + matchId + " ya no acepta jugadores.");
        }

        // You cannot play against yourself (RNF-06). The creator (slot ONE) is the
        // only player in a WAITING match, so finding the joiner among its players
        // means they are that creator.
        boolean alreadyInMatch = matchPlayerRepository.findByMatchId(matchId).stream()
                .anyMatch(player -> player.getUser().getId().equals(joiner.getId()));
        if (alreadyInMatch) {
            throw new CannotJoinOwnMatchException(
                    "No podés unirte a tu propia partida. Esperá a que otro jugador se una.");
        }

        DeckEntity deck = requireValidOwnedDeck(deckId, joiner.getId());

        matchPlayerRepository.save(MatchPlayerEntity.builder()
                .match(match)
                .user(joiner)
                .deck(deck)
                .slot(PlayerSlot.TWO)
                .build());

        // Transition WAITING -> SETUP. Saving the modified match bumps its
        // optimistic @Version: if a second player raced into the same slot, one of
        // the two commits fails with an optimistic-lock error instead of both
        // joining.
        // startedAt is set here per the contract documented on MatchEntity.startedAt
        // (#129): the match leaves WAITING and both players are committed, so the
        // history list can render duration without parsing the snapshot log.
        match.setStatus(MatchStatus.SETUP);
        match.setStartedAt(java.time.LocalDateTime.now());
        matchRepository.save(match);

        // RF-01a (#303): shuffle, mulligan, auto-placement, prizes and coin flip,
        // leaving the engine GameState ACTIVE on turn 1. Runs in this same
        // transaction; the brief SETUP status is never observed by other requests.
        setupService.run(match.getId());

        // Setup done → the match lifecycle is ACTIVE (source of truth for the DTO).
        match.setStatus(MatchStatus.ACTIVE);
        matchRepository.save(match);

        return JoinMatchResponseDto.builder().matchId(match.getId()).build();
    }

    /**
     * Resolves a deck the user owns and that passes RF-04 validation, or throws:
     * {@link DeckNotFoundException} (404) when missing/foreign,
     * {@link DeckInvalidException} (422) when it breaks a construction rule.
     */
    private DeckEntity requireValidOwnedDeck(Long deckId, Long userId) {
        DeckEntity deck = deckRepository.findByIdAndUserId(deckId, userId)
                .orElseThrow(() -> new DeckNotFoundException(
                        "Mazo " + deckId + " no encontrado para este usuario."));

        DeckValidationResult validation = deckValidator.validate(deckMapper.toComposition(deck));
        if (!validation.valid()) {
            throw new DeckInvalidException(validation.violations());
        }
        return deck;
    }

    @Override
    @Transactional(readOnly = true)
    public List<OpenMatchResponseDto> listOpenMatches(Long currentUserId) {
        return matchPlayerRepository
                .findByMatch_StatusAndSlot(MatchStatus.WAITING, PlayerSlot.ONE)
                .stream()
                .filter(creator -> !creator.getUser().getId().equals(currentUserId))
                .map(matchMapper::toOpenMatchDto)
                .toList();
    }
}
