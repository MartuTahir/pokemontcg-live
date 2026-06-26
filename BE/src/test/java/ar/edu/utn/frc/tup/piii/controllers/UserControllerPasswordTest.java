package ar.edu.utn.frc.tup.piii.controllers;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doNothing;
import static org.mockito.Mockito.doThrow;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import ar.edu.utn.frc.tup.piii.auth.CurrentUserProvider;
import ar.edu.utn.frc.tup.piii.dtos.users.UpdatePasswordRequest;
import ar.edu.utn.frc.tup.piii.entities.UserEntity;
import ar.edu.utn.frc.tup.piii.services.UserService;
import ar.edu.utn.frc.tup.piii.services.exceptions.InvalidCurrentPasswordException;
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
class UserControllerPasswordTest {

    @Autowired private MockMvc mockMvc;
    @Autowired private ObjectMapper objectMapper;

    @MockBean private UserService userService;
    @MockBean private CurrentUserProvider currentUserProvider;

    private static final UserEntity CURRENT_USER =
            UserEntity.builder().id(1L).username("ash").passwordHash("$2a$10$hash").build();

    @Test
    void updatePassword_returns204_whenPasswordChangedSuccessfully() throws Exception {
        org.mockito.Mockito.when(currentUserProvider.currentUser()).thenReturn(CURRENT_USER);
        doNothing().when(userService).updatePassword(any(UserEntity.class), any(UpdatePasswordRequest.class));

        String body = objectMapper.writeValueAsString(
                UpdatePasswordRequest.builder().currentPassword("oldPass1").newPassword("newPass123").build());

        mockMvc.perform(patch("/api/v1/users/me/password")
                        .contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isNoContent());
    }

    @Test
    void updatePassword_returns400_whenCurrentPasswordIsWrong() throws Exception {
        org.mockito.Mockito.when(currentUserProvider.currentUser()).thenReturn(CURRENT_USER);
        doThrow(new InvalidCurrentPasswordException())
                .when(userService).updatePassword(any(UserEntity.class), any(UpdatePasswordRequest.class));

        String body = objectMapper.writeValueAsString(
                UpdatePasswordRequest.builder().currentPassword("wrongPass").newPassword("newPass123").build());

        mockMvc.perform(patch("/api/v1/users/me/password")
                        .contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400));
    }

    @Test
    void updatePassword_returns400_whenNewPasswordTooShort() throws Exception {
        String body = objectMapper.writeValueAsString(
                UpdatePasswordRequest.builder().currentPassword("oldPass1").newPassword("short").build());

        mockMvc.perform(patch("/api/v1/users/me/password")
                        .contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400));
    }

    @Test
    void updatePassword_returns400_whenCurrentPasswordBlank() throws Exception {
        String body = objectMapper.writeValueAsString(
                UpdatePasswordRequest.builder().currentPassword("").newPassword("newPass123").build());

        mockMvc.perform(patch("/api/v1/users/me/password")
                        .contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400));
    }
}
