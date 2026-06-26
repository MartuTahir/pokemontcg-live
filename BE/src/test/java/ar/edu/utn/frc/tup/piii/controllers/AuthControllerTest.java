package ar.edu.utn.frc.tup.piii.controllers;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import ar.edu.utn.frc.tup.piii.dtos.auth.AuthResponse;
import ar.edu.utn.frc.tup.piii.dtos.auth.LoginRequest;
import ar.edu.utn.frc.tup.piii.dtos.auth.RegisterRequest;
import ar.edu.utn.frc.tup.piii.services.auth.AuthService;
import ar.edu.utn.frc.tup.piii.services.exceptions.InvalidCredentialsException;
import ar.edu.utn.frc.tup.piii.services.exceptions.UsernameAlreadyTakenException;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

@WebMvcTest(AuthController.class)
@AutoConfigureMockMvc(addFilters = false)
class AuthControllerTest {

    @Autowired private MockMvc mockMvc;
    @Autowired private ObjectMapper objectMapper;

    @MockBean private AuthService authService;

    private static final AuthResponse OK =
            AuthResponse.builder()
                    .token("jwt.token.value")
                    .tokenType("Bearer")
                    .expiresInMinutes(60L)
                    .username("ash_ketchum")
                    .build();

    @Test
    void register_returns201WithTokenBody_whenServiceSucceeds() throws Exception {
        when(authService.register(any(RegisterRequest.class))).thenReturn(OK);

        String body = objectMapper.writeValueAsString(
                RegisterRequest.builder().username("ash_ketchum").password("pikachu123").build());

        mockMvc.perform(post("/api/v1/auth/register")
                        .contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.token").value("jwt.token.value"))
                .andExpect(jsonPath("$.tokenType").value("Bearer"))
                .andExpect(jsonPath("$.expiresInMinutes").value(60))
                .andExpect(jsonPath("$.username").value("ash_ketchum"));
    }

    @Test
    void register_returns409_whenUsernameTaken() throws Exception {
        when(authService.register(any(RegisterRequest.class)))
                .thenThrow(new UsernameAlreadyTakenException("ash_ketchum"));

        String body = objectMapper.writeValueAsString(
                RegisterRequest.builder().username("ash_ketchum").password("pikachu123").build());

        mockMvc.perform(post("/api/v1/auth/register")
                        .contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.status").value(409))
                .andExpect(jsonPath("$.message").value(
                        org.hamcrest.Matchers.containsString("ash_ketchum")));
    }

    @Test
    void register_returns400_whenPasswordTooShort() throws Exception {
        String body = objectMapper.writeValueAsString(
                RegisterRequest.builder().username("ash_ketchum").password("short").build());

        mockMvc.perform(post("/api/v1/auth/register")
                        .contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400));
    }

    @Test
    void register_returns400_whenUsernameBlank() throws Exception {
        String body = objectMapper.writeValueAsString(
                RegisterRequest.builder().username(" ").password("pikachu123").build());

        mockMvc.perform(post("/api/v1/auth/register")
                        .contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isBadRequest());
    }

    @Test
    void login_returns200WithToken_whenCredentialsMatch() throws Exception {
        when(authService.login(any(LoginRequest.class))).thenReturn(OK);

        String body = objectMapper.writeValueAsString(
                LoginRequest.builder().username("ash_ketchum").password("pikachu123").build());

        mockMvc.perform(post("/api/v1/auth/login")
                        .contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.token").value("jwt.token.value"))
                .andExpect(jsonPath("$.tokenType").value("Bearer"))
                .andExpect(jsonPath("$.username").value("ash_ketchum"));
    }

    @Test
    void login_returns401_whenServiceRejectsCredentials() throws Exception {
        when(authService.login(any(LoginRequest.class)))
                .thenThrow(new InvalidCredentialsException());

        String body = objectMapper.writeValueAsString(
                LoginRequest.builder().username("ash_ketchum").password("wrong").build());

        mockMvc.perform(post("/api/v1/auth/login")
                        .contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.status").value(401))
                .andExpect(jsonPath("$.message").value("Credenciales inválidas."));
    }
}
