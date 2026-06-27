package ar.edu.utn.frc.tup.piii.controllers;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import ar.edu.utn.frc.tup.piii.auth.CurrentUserProvider;
import ar.edu.utn.frc.tup.piii.dtos.users.UpdateUsernameRequest;
import ar.edu.utn.frc.tup.piii.dtos.users.UserResponse;
import ar.edu.utn.frc.tup.piii.entities.UserEntity;
import ar.edu.utn.frc.tup.piii.services.UserService;
import ar.edu.utn.frc.tup.piii.services.exceptions.InvalidCurrentPasswordException;
import ar.edu.utn.frc.tup.piii.services.exceptions.UsernameAlreadyTakenException;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

@WebMvcTest(UserController.class)
@AutoConfigureMockMvc(addFilters = false)
class UserControllerTest {

    @Autowired private MockMvc mockMvc;
    @Autowired private ObjectMapper objectMapper;

    @MockBean private UserService userService;
    @MockBean private CurrentUserProvider currentUserProvider;

    private static final String VALID_PASSWORD = "miContrasena123";

    private static final UserEntity USER = UserEntity.builder()
            .id(1L).username("misty").passwordHash("hash").build();

    private static final UserResponse OK_RESPONSE = UserResponse.builder()
            .id(1L).username("ash_ketchum").build();

    private static UpdateUsernameRequest usernameRequest(String username, String currentPassword) {
        return UpdateUsernameRequest.builder()
                .username(username)
                .currentPassword(currentPassword)
                .build();
    }

    @Test
    void patchMe_returns200WithUpdatedUser_whenUsernameIsFree() throws Exception {
        when(currentUserProvider.currentUser()).thenReturn(USER);
        when(userService.updateUsername(any(UserEntity.class), any(UpdateUsernameRequest.class)))
                .thenReturn(OK_RESPONSE);

        String body = objectMapper.writeValueAsString(
                usernameRequest("ash_ketchum", VALID_PASSWORD));

        mockMvc.perform(patch("/api/v1/users/me")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(1))
                .andExpect(jsonPath("$.username").value("ash_ketchum"));
    }

    @Test
    void patchMe_returns409_whenUsernameAlreadyTaken() throws Exception {
        when(currentUserProvider.currentUser()).thenReturn(USER);
        when(userService.updateUsername(any(UserEntity.class), any(UpdateUsernameRequest.class)))
                .thenThrow(new UsernameAlreadyTakenException("ash_ketchum"));

        String body = objectMapper.writeValueAsString(
                usernameRequest("ash_ketchum", VALID_PASSWORD));

        mockMvc.perform(patch("/api/v1/users/me")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.status").value(409))
                .andExpect(jsonPath("$.message").value(
                        org.hamcrest.Matchers.containsString("ash_ketchum")));
    }

    @Test
    void patchMe_returns400_whenCurrentPasswordIsWrong() throws Exception {
        when(currentUserProvider.currentUser()).thenReturn(USER);
        when(userService.updateUsername(any(UserEntity.class), any(UpdateUsernameRequest.class)))
                .thenThrow(new InvalidCurrentPasswordException());

        String body = objectMapper.writeValueAsString(
                usernameRequest("ash_ketchum", "wrongPassword"));

        mockMvc.perform(patch("/api/v1/users/me")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400));
    }

    @Test
    void patchMe_returns400_whenCurrentPasswordIsBlank() throws Exception {
        String body = objectMapper.writeValueAsString(
                usernameRequest("ash_ketchum", ""));

        mockMvc.perform(patch("/api/v1/users/me")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400));
    }

    @Test
    void patchMe_returns400_whenUsernameIsBlank() throws Exception {
        String body = objectMapper.writeValueAsString(
                usernameRequest("", VALID_PASSWORD));

        mockMvc.perform(patch("/api/v1/users/me")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400));
    }

    @Test
    void patchMe_returns400_whenUsernameTooShort() throws Exception {
        String body = objectMapper.writeValueAsString(
                usernameRequest("ab", VALID_PASSWORD));

        mockMvc.perform(patch("/api/v1/users/me")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400));
    }
}
