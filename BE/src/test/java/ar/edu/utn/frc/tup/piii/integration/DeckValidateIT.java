package ar.edu.utn.frc.tup.piii.integration;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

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
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.http.HttpHeaders;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

/**
 * End-to-end test for {@code POST /api/v1/decks/{id}/validate} (#69).
 *
 * <p>Drives every scenario through the real Spring MVC pipeline against a real
 * PostgreSQL instance ({@link AbstractIntegrationTest}). The endpoint is a
 * dry-run: it never mutates the deck, only re-runs the RF-04 DeckValidator
 * against the persisted composition.</p>
 */
@AutoConfigureMockMvc
class DeckValidateIT extends AbstractIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private JwtService jwtService;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private CardRepository cardRepository;

    @Autowired
    private DeckRepository deckRepository;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @Autowired
    private PlatformTransactionManager txManager;

    private TransactionTemplate tx() {
        return new TransactionTemplate(txManager);
    }

    @BeforeEach
    void cleanState() {
        // Order matters: FK chain decks -> deck_cards -> cards / users.
        jdbcTemplate.update("DELETE FROM deck_cards");
        jdbcTemplate.update("DELETE FROM decks");
        jdbcTemplate.update("DELETE FROM cards");
        jdbcTemplate.update("DELETE FROM users");
    }

    @Test
    @DisplayName("Valid persisted deck → 200 with valid=true and no violations")
    void validatesPersistedValidDeck() throws Exception {
        UserEntity owner = persistUser("ash");
        DeckEntity deck = persistValidDeck(owner);

        mockMvc.perform(post("/api/v1/decks/{id}/validate", deck.getId())
                        .header(HttpHeaders.AUTHORIZATION, bearer(owner.getId())))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.valid").value(true))
                .andExpect(jsonPath("$.violations").isArray())
                .andExpect(jsonPath("$.violations.length()").value(0));
    }

    @Test
    @DisplayName("Deck under 60 cards → 200 with valid=false and a SIZE_60 violation")
    void reportsSizeViolation() throws Exception {
        UserEntity owner = persistUser("misty");
        // 10 basics × 3 copies = 30 — passes basic & copies, breaks size.
        DeckEntity deck = persistDeck(owner, "Undersized", 10, 3);

        mockMvc.perform(post("/api/v1/decks/{id}/validate", deck.getId())
                        .header(HttpHeaders.AUTHORIZATION, bearer(owner.getId())))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.valid").value(false))
                .andExpect(jsonPath("$.violations[?(@.rule == 'SIZE_60')]").exists());
    }

    @Test
    @DisplayName("Card with > 4 copies → 200 with a MAX_COPIES_PER_NAME violation")
    void reportsCopiesViolation() throws Exception {
        UserEntity owner = persistUser("brock");
        // 12 basics × 5 copies = 60 — passes size & basic, breaks copies.
        DeckEntity deck = persistDeck(owner, "Too many copies", 12, 5);

        mockMvc.perform(post("/api/v1/decks/{id}/validate", deck.getId())
                        .header(HttpHeaders.AUTHORIZATION, bearer(owner.getId())))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.valid").value(false))
                .andExpect(jsonPath("$.violations[?(@.rule == 'MAX_COPIES_PER_NAME')]").exists());
    }

    @Test
    @DisplayName("Deck without basic Pokémon → 200 with a MIN_ONE_BASIC violation")
    void reportsMissingBasicViolation() throws Exception {
        UserEntity owner = persistUser("erika");
        DeckEntity deck = persistAllEnergyDeck(owner);

        mockMvc.perform(post("/api/v1/decks/{id}/validate", deck.getId())
                        .header(HttpHeaders.AUTHORIZATION, bearer(owner.getId())))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.valid").value(false))
                .andExpect(jsonPath("$.violations[?(@.rule == 'MIN_ONE_BASIC')]").exists());
    }

    @Test
    @DisplayName("Unknown deck id → 404 Not Found")
    void unknownDeckReturns404() throws Exception {
        UserEntity owner = persistUser("sabrina");

        mockMvc.perform(post("/api/v1/decks/{id}/validate", 999_999L)
                        .header(HttpHeaders.AUTHORIZATION, bearer(owner.getId())))
                .andExpect(status().isNotFound());
    }

    @Test
    @DisplayName("Deck owned by another user → 404 Not Found (no ownership leak)")
    void otherUsersDeckReturns404() throws Exception {
        UserEntity owner = persistUser("giovanni");
        UserEntity intruder = persistUser("james");
        DeckEntity deck = persistValidDeck(owner);

        mockMvc.perform(post("/api/v1/decks/{id}/validate", deck.getId())
                        .header(HttpHeaders.AUTHORIZATION, bearer(intruder.getId())))
                .andExpect(status().isNotFound());
    }

    @Test
    @DisplayName("Missing bearer token → 401 Unauthorized")
    void missingAuthHeaderReturns401() throws Exception {
        UserEntity owner = persistUser("blaine");
        DeckEntity deck = persistValidDeck(owner);

        mockMvc.perform(post("/api/v1/decks/{id}/validate", deck.getId()))
                .andExpect(status().isUnauthorized());
    }

    // ---- fixtures ----------------------------------------------------------

    /** Signs a real JWT for {@code userId} to drive requests through the JWT filter. */
    private String bearer(Long userId) {
        return "Bearer " + jwtService.generateToken(userId);
    }

    private UserEntity persistUser(String username) {
        return userRepository.save(UserEntity.builder()
                .username(username)
                .passwordHash("hash")
                .build());
    }

    /**
     * Persists a legal 60-card deck: 20 distinct Basic Pokémon × 3 copies = 60.
     * Satisfies every RF-04 rule (size, ≤4 copies, ≥1 Basic).
     */
    private DeckEntity persistValidDeck(UserEntity owner) {
        return persistDeck(owner, "Valid Deck", 20, 3);
    }

    /**
     * Persists a deck of {@code distinctBasics} distinct Basic Pokémon, each
     * with {@code copies} copies. Total cards = distinctBasics × copies.
     * Used to craft fixtures that break one rule at a time (size, copies).
     */
    private DeckEntity persistDeck(UserEntity owner, String name,
                                   int distinctBasics, int copies) {
        return tx().execute(status -> {
            DeckEntity deck = DeckEntity.builder()
                    .user(owner)
                    .name(name)
                    .build();
            for (int i = 1; i <= distinctBasics; i++) {
                String id = "xy1-basic-" + i;
                CardEntity card = cardRepository.save(CardEntity.builder()
                        .id(id)
                        .name("Basic " + i)
                        .type(CardType.POKEMON_BASICO)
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

    /**
     * Persists a 60-card deck made of a single basic Energy × 60 copies.
     * Basic Energy is exempt from MAX_COPIES_PER_NAME, so this fixture breaks
     * only MIN_ONE_BASIC.
     */
    private DeckEntity persistAllEnergyDeck(UserEntity owner) {
        return tx().execute(status -> {
            CardEntity energy = cardRepository.save(CardEntity.builder()
                    .id("xy1-energy-fire")
                    .name("Fire Energy")
                    .type(CardType.ENERGIA_BASICA)
                    .setCode("xy1")
                    .build());
            DeckEntity deck = DeckEntity.builder()
                    .user(owner)
                    .name("All Energy")
                    .build();
            deck.addCard(DeckCardEntity.builder()
                    .id(new DeckCardId())
                    .card(energy)
                    .quantity(60)
                    .build());
            return deckRepository.save(deck);
        });
    }
}
