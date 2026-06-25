package ar.edu.utn.frc.tup.piii.controllers;

import ar.edu.utn.frc.tup.piii.auth.CurrentUserProvider;
import ar.edu.utn.frc.tup.piii.dtos.common.ErrorApi;
import ar.edu.utn.frc.tup.piii.dtos.decks.DeckInvalidResponseDto;
import ar.edu.utn.frc.tup.piii.dtos.matches.CreateMatchRequestDto;
import ar.edu.utn.frc.tup.piii.dtos.matches.JoinMatchRequestDto;
import ar.edu.utn.frc.tup.piii.dtos.matches.JoinMatchResponseDto;
import ar.edu.utn.frc.tup.piii.dtos.matches.LogEntryDto;
import ar.edu.utn.frc.tup.piii.dtos.matches.MatchCreatedResponseDto;
import ar.edu.utn.frc.tup.piii.dtos.matches.ws.MatchChatMessageDto;
import ar.edu.utn.frc.tup.piii.dtos.matches.MatchStateDto;
import ar.edu.utn.frc.tup.piii.dtos.matches.OpenMatchResponseDto;
import ar.edu.utn.frc.tup.piii.dtos.matches.SurrenderResponseDto;
import ar.edu.utn.frc.tup.piii.mappers.DeckMapper;
import ar.edu.utn.frc.tup.piii.services.MatchChatService;
import ar.edu.utn.frc.tup.piii.services.MatchService;
import ar.edu.utn.frc.tup.piii.services.MatchStateService;
import ar.edu.utn.frc.tup.piii.services.exceptions.CannotJoinOwnMatchException;
import ar.edu.utn.frc.tup.piii.services.exceptions.DeckInvalidException;
import ar.edu.utn.frc.tup.piii.services.exceptions.DeckNotFoundException;
import ar.edu.utn.frc.tup.piii.services.exceptions.MatchFullException;
import ar.edu.utn.frc.tup.piii.services.exceptions.MatchNotFoundException;
import ar.edu.utn.frc.tup.piii.services.exceptions.MatchNotInProgressException;
import jakarta.validation.Valid;
import java.time.Instant;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.dao.OptimisticLockingFailureException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/**
 * REST endpoints for match creation and lobby listing (Fase 4, #124).
 *
 * <p>Identity is resolved through {@link CurrentUserProvider}. The deck checks
 * reuse the deck flow's exceptions ({@link DeckNotFoundException} → 404,
 * {@link DeckInvalidException} → 422); they are mapped locally here — same as
 * {@code DeckController} — so unrelated controller slices stay decoupled from
 * the deck advice.</p>
 */
@RestController
@RequestMapping("/api/v1/matches")
@RequiredArgsConstructor
public class MatchController implements MatchApi {

    private final MatchService matchService;
    private final MatchStateService matchStateService;
    private final MatchChatService matchChatService;
    private final CurrentUserProvider currentUserProvider;
    private final DeckMapper deckMapper;

    @Override
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public MatchCreatedResponseDto createMatch(@RequestBody @Valid CreateMatchRequestDto request) {
        return matchService.createMatch(request.getDeckId(), currentUserProvider.currentUser());
    }

    @Override
    @GetMapping("/open")
    public List<OpenMatchResponseDto> listOpenMatches() {
        return matchService.listOpenMatches(currentUserProvider.currentUserId());
    }

    @Override
    @PostMapping("/{id}/join")
    public JoinMatchResponseDto joinMatch(
            @PathVariable Long id, @RequestBody @Valid JoinMatchRequestDto request) {
        return matchService.joinMatch(id, request.getDeckId(), currentUserProvider.currentUser());
    }

    @Override
    @GetMapping("/{id}")
    public MatchStateDto getMatchState(@PathVariable Long id) {
        return matchStateService.getMatchState(id, currentUserProvider.currentUserId());
    }

    @Override
    @GetMapping("/{id}/log")
    public List<LogEntryDto> getMatchLog(
            @PathVariable Long id, @RequestParam(required = false) Integer fromTurn) {
        return matchStateService.getLog(id, currentUserProvider.currentUserId(), fromTurn);
    }

    @Override
    @GetMapping("/{id}/chat")
    public List<MatchChatMessageDto> getMatchChat(@PathVariable Long id) {
        return matchChatService.getHistory(id, currentUserProvider.currentUserId());
    }

    @Override
    @PostMapping("/{id}/surrender")
    public SurrenderResponseDto surrender(@PathVariable Long id) {
        return matchStateService.surrender(id, currentUserProvider.currentUserId());
    }

    // -----------------------------------------------------------------
    // Local exception handlers — the deck check reuses the deck flow's
    // exceptions; mapping them here (instead of globally) keeps slices that
    // never touch decks free of the DeckMapper dependency, mirroring
    // DeckController's decision.
    // -----------------------------------------------------------------

    @ExceptionHandler({DeckNotFoundException.class, MatchNotFoundException.class})
    public ResponseEntity<ErrorApi> handleNotFound(RuntimeException ex) {
        return error(HttpStatus.NOT_FOUND, ex.getMessage());
    }

    @ExceptionHandler({
            MatchFullException.class,
            CannotJoinOwnMatchException.class,
            MatchNotInProgressException.class})
    public ResponseEntity<ErrorApi> handleConflict(RuntimeException ex) {
        return error(HttpStatus.CONFLICT, ex.getMessage());
    }

    /**
     * Two players raced for the empty slot: the optimistic {@code @Version} check
     * on the {@code WAITING -> SETUP} transition lost. The match is no longer
     * joinable, so this is the same 409 the slow joiner would have seen.
     */
    @ExceptionHandler(OptimisticLockingFailureException.class)
    public ResponseEntity<ErrorApi> handleConcurrentJoin(OptimisticLockingFailureException ex) {
        return error(HttpStatus.CONFLICT, "Otro jugador se unió primero a la partida.");
    }

    private ResponseEntity<ErrorApi> error(HttpStatus status, String message) {
        return ResponseEntity.status(status).body(ErrorApi.builder()
                .timestamp(Instant.now().toString())
                .status(status.value())
                .error(status.getReasonPhrase())
                .message(message)
                .build());
    }

    @ExceptionHandler(DeckInvalidException.class)
    public ResponseEntity<DeckInvalidResponseDto> handleDeckInvalid(DeckInvalidException ex) {
        return ResponseEntity.status(HttpStatus.UNPROCESSABLE_ENTITY)
                .body(DeckInvalidResponseDto.builder()
                        .timestamp(Instant.now().toString())
                        .status(HttpStatus.UNPROCESSABLE_ENTITY.value())
                        .error(HttpStatus.UNPROCESSABLE_ENTITY.getReasonPhrase())
                        .message("El mazo no cumple las reglas de construcción.")
                        .violations(ex.getViolations().stream()
                                .map(deckMapper::toViolationDto)
                                .toList())
                        .build());
    }
}
