package ar.edu.utn.frc.tup.piii.mappers;

import ar.edu.utn.frc.tup.piii.dtos.matches.OpenMatchResponseDto;
import ar.edu.utn.frc.tup.piii.entities.match.MatchEntity;
import ar.edu.utn.frc.tup.piii.entities.match.MatchPlayerEntity;
import org.springframework.stereotype.Component;

/**
 * Translates match persistence entities into their transport DTOs. Standalone
 * {@code @Component} (SRP): services orchestrate rules + persistence, this class
 * only reshapes data.
 */
@Component
public class MatchMapper {

    /**
     * Maps the creator participation row (slot ONE) of a {@code WAITING} match to
     * its lobby projection. Assumes {@code match}, {@code user} and {@code deck}
     * are already loaded (see {@code MatchPlayerRepository.findByMatch_StatusAndSlot}).
     */
    public OpenMatchResponseDto toOpenMatchDto(MatchPlayerEntity creator) {
        MatchEntity match = creator.getMatch();
        return OpenMatchResponseDto.builder()
                .matchId(match.getId())
                .creatorUsername(creator.getUser().getUsername())
                .deckId(creator.getDeck().getId())
                .deckName(creator.getDeck().getName())
                .createdAt(match.getCreatedAt())
                .build();
    }
}
