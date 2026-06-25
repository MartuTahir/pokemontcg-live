package ar.edu.utn.frc.tup.piii.integration.match;

import ar.edu.utn.frc.tup.piii.auth.JwtService;
import ar.edu.utn.frc.tup.piii.engine.model.card.CardType;
import ar.edu.utn.frc.tup.piii.entities.CardEntity;
import ar.edu.utn.frc.tup.piii.entities.DeckCardEntity;
import ar.edu.utn.frc.tup.piii.entities.DeckCardId;
import ar.edu.utn.frc.tup.piii.entities.DeckEntity;
import ar.edu.utn.frc.tup.piii.entities.UserEntity;
import ar.edu.utn.frc.tup.piii.repositories.CardRepository;
import ar.edu.utn.frc.tup.piii.repositories.DeckRepository;
import ar.edu.utn.frc.tup.piii.repositories.UserRepository;
import java.util.concurrent.atomic.AtomicInteger;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

/**
 * Shared fixtures for the Fase 4 QA integration suite (#129): registers users,
 * builds RF-04-legal decks against the xy1-shaped catalog, signs real JWTs and
 * wipes the FK chain between tests.
 *
 * <p>The same pattern as {@code DeckValidateIT} (#69) — JWT real + {@code
 * Authorization: Bearer} — keeps the matchmaking ITs running through the same
 * security pipeline as production while letting any test alternate between
 * P1's and P2's identity for the same request flow. Lives under
 * {@code src/test/java}, so the {@code @Component} only joins the test
 * application context.</p>
 */
@Component
@RequiredArgsConstructor
public class MatchITSupport {

    /** Distinct ids per persisted card across the whole JVM run. */
    private static final AtomicInteger CARD_ID_SEQ = new AtomicInteger(1);

    private final UserRepository userRepository;
    private final DeckRepository deckRepository;
    private final CardRepository cardRepository;
    private final JwtService jwtService;
    private final JdbcTemplate jdbcTemplate;

    @Autowired
    private PlatformTransactionManager txManager;

    private TransactionTemplate tx() {
        return new TransactionTemplate(txManager);
    }

    /**
     * Wipes every match-flow row in dependency order so each test starts on a
     * blank database without interfering with the singleton Testcontainer.
     */
    public void resetAll() {
        // Matches first (their snapshots, logs and players reference users + decks).
        jdbcTemplate.update("DELETE FROM match_log");
        jdbcTemplate.update("DELETE FROM match_snapshots");
        jdbcTemplate.update("DELETE FROM match_players");
        jdbcTemplate.update("DELETE FROM matches");
        // Decks before cards (deck_cards FKs both).
        jdbcTemplate.update("DELETE FROM deck_cards");
        jdbcTemplate.update("DELETE FROM decks");
        jdbcTemplate.update("DELETE FROM cards");
        jdbcTemplate.update("DELETE FROM users");
    }

    /** Persists a user; the password hash is a placeholder, login is never exercised. */
    public UserEntity registerUser(String username) {
        return userRepository.save(UserEntity.builder()
                .username(username)
                .passwordHash("hash-not-used-in-IT")
                .build());
    }

    /**
     * Persists a legal 60-card deck (20 distinct Basics × 3 copies) owned by
     * {@code owner}. Satisfies size, max-copies and min-one-basic of RF-04.
     */
    public DeckEntity persistValidDeck(UserEntity owner, String name) {
        return persistDeck(owner, name, 20, 3, CardType.POKEMON_BASICO);
    }

    /**
     * Persists an RF-04-invalid deck (10 distinct Basics × 3 copies = 30 cards)
     * — passes max-copies and min-basic, breaks size. Useful to drive the
     * matchmaking flow into a 422 on join.
     */
    public DeckEntity persistUndersizedDeck(UserEntity owner, String name) {
        return persistDeck(owner, name, 10, 3, CardType.POKEMON_BASICO);
    }

    private DeckEntity persistDeck(UserEntity owner, String name,
                                   int distinctCards, int copies, CardType type) {
        return tx().execute(status -> {
            DeckEntity deck = DeckEntity.builder()
                    .user(owner)
                    .name(name)
                    .build();
            for (int i = 0; i < distinctCards; i++) {
                int seq = CARD_ID_SEQ.getAndIncrement();
                CardEntity card = cardRepository.save(CardEntity.builder()
                        .id("xy1-test-" + seq)
                        .name("Test Card " + seq)
                        .type(type)
                        .setCode("xy1")
                        .build());
                deck.addCard(DeckCardEntity.builder()
                        .id(new DeckCardId())
                        .card(card)
                        .quantity(copies)
                        .build());
            }
            return deckRepository.save(deck);
        });
    }

    /** Signs a real JWT for {@code user} so the JWT filter routes them through. */
    public String bearerFor(UserEntity user) {
        return "Bearer " + jwtService.generateToken(user.getId());
    }
}
