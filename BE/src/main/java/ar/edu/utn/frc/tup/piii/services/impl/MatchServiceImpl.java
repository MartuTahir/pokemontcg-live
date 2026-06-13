package ar.edu.utn.frc.tup.piii.services.impl;

import ar.edu.utn.frc.tup.piii.decks.validation.DeckValidationResult;
import ar.edu.utn.frc.tup.piii.decks.validation.DeckValidator;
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
import ar.edu.utn.frc.tup.piii.services.exceptions.DeckInvalidException;
import ar.edu.utn.frc.tup.piii.services.exceptions.DeckNotFoundException;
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

    @Override
    public MatchCreatedResponseDto createMatch(Long deckId, UserEntity creator) {
        DeckEntity deck = deckRepository.findByIdAndUserId(deckId, creator.getId())
                .orElseThrow(() -> new DeckNotFoundException(
                        "Mazo " + deckId + " no encontrado para este usuario."));

        DeckValidationResult validation = deckValidator.validate(deckMapper.toComposition(deck));
        if (!validation.valid()) {
            throw new DeckInvalidException(validation.violations());
        }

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
