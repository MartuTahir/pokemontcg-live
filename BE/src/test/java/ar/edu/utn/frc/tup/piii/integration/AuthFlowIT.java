package ar.edu.utn.frc.tup.piii.integration;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import ar.edu.utn.frc.tup.piii.auth.JwtService;
import ar.edu.utn.frc.tup.piii.dtos.auth.LoginRequest;
import ar.edu.utn.frc.tup.piii.dtos.auth.RegisterRequest;
import ar.edu.utn.frc.tup.piii.entities.UserEntity;
import ar.edu.utn.frc.tup.piii.repositories.UserRepository;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

/**
 * End-to-end auth flow against a real Postgres + Flyway stack (#139).
 *
 * <p>Register → login → JWT carries the persisted user id. Verifies the entire
 * pipeline including {@link JwtService} signing and {@link UserRepository}
 * persistence with the BCrypt-hashed password.</p>
 */
@AutoConfigureMockMvc
class AuthFlowIT extends AbstractIntegrationTest {

    @Autowired private MockMvc mockMvc;
    @Autowired private ObjectMapper objectMapper;
    @Autowired private JwtService jwtService;
    @Autowired private UserRepository userRepository;

    @Test
    void registerThenLogin_emitsJwtThatResolvesToPersistedUserId() throws Exception {
        String username = "trainer_red_" + System.nanoTime();
        String password = "charizard-burn";

        String registerBody = objectMapper.writeValueAsString(
                RegisterRequest.builder().username(username).password(password).build());

        MvcResult registerResult = mockMvc.perform(post("/api/v1/auth/register")
                        .contentType(MediaType.APPLICATION_JSON).content(registerBody))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.token").isNotEmpty())
                .andReturn();

        String registerToken = readToken(registerResult);
        assertThat(jwtService.isValid(registerToken)).isTrue();

        Optional<UserEntity> persisted = userRepository.findByUsername(username);
        assertThat(persisted).isPresent();
        assertThat(persisted.get().getPasswordHash())
                .as("password must be hashed, never stored in plain text")
                .isNotEqualTo(password);
        Long persistedId = persisted.get().getId();
        assertThat(jwtService.extractUserId(registerToken)).isEqualTo(persistedId);

        String loginBody = objectMapper.writeValueAsString(
                LoginRequest.builder().username(username).password(password).build());

        MvcResult loginResult = mockMvc.perform(post("/api/v1/auth/login")
                        .contentType(MediaType.APPLICATION_JSON).content(loginBody))
                .andExpect(status().isOk())
                .andReturn();

        String loginToken = readToken(loginResult);
        assertThat(jwtService.isValid(loginToken)).isTrue();
        assertThat(jwtService.extractUserId(loginToken)).isEqualTo(persistedId);
    }

    @Test
    void register_returns409_whenUsernameIsAlreadyTaken() throws Exception {
        String username = "dup_" + System.nanoTime();
        String body = objectMapper.writeValueAsString(
                RegisterRequest.builder().username(username).password("password-1").build());

        mockMvc.perform(post("/api/v1/auth/register")
                        .contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isCreated());

        mockMvc.perform(post("/api/v1/auth/register")
                        .contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isConflict());
    }

    @Test
    void login_returns401_whenPasswordIsWrong() throws Exception {
        String username = "wrongpass_" + System.nanoTime();
        String registerBody = objectMapper.writeValueAsString(
                RegisterRequest.builder().username(username).password("correct-1").build());

        mockMvc.perform(post("/api/v1/auth/register")
                        .contentType(MediaType.APPLICATION_JSON).content(registerBody))
                .andExpect(status().isCreated());

        String loginBody = objectMapper.writeValueAsString(
                LoginRequest.builder().username(username).password("incorrect-1").build());

        mockMvc.perform(post("/api/v1/auth/login")
                        .contentType(MediaType.APPLICATION_JSON).content(loginBody))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.message").value("Credenciales inválidas."));
    }

    private String readToken(MvcResult result) throws Exception {
        JsonNode node = objectMapper.readTree(result.getResponse().getContentAsString());
        return node.get("token").asText();
    }
}
