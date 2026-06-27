package ar.edu.utn.frc.tup.piii.services;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import ar.edu.utn.frc.tup.piii.dtos.users.UpdateUsernameRequest;
import ar.edu.utn.frc.tup.piii.dtos.users.UserResponse;
import ar.edu.utn.frc.tup.piii.entities.UserEntity;
import ar.edu.utn.frc.tup.piii.repositories.UserRepository;
import ar.edu.utn.frc.tup.piii.services.exceptions.InvalidCurrentPasswordException;
import ar.edu.utn.frc.tup.piii.services.exceptions.UsernameAlreadyTakenException;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.password.PasswordEncoder;

@ExtendWith(MockitoExtension.class)
class UserServiceTest {

    private static final Long USER_ID = 1L;
    private static final String OLD_USERNAME = "misty";
    private static final String NEW_USERNAME = "ash_ketchum";
    private static final String CURRENT_PASSWORD = "miContrasena123";
    private static final String PASSWORD_HASH = "$2a$10$hash";

    @Mock
    UserRepository userRepository;

    @Mock
    PasswordEncoder passwordEncoder;

    @InjectMocks
    UserService userService;

    private static UserEntity userWithHash() {
        return UserEntity.builder()
                .id(USER_ID)
                .username(OLD_USERNAME)
                .passwordHash(PASSWORD_HASH)
                .build();
    }

    private static UpdateUsernameRequest request() {
        return UpdateUsernameRequest.builder()
                .username(NEW_USERNAME)
                .currentPassword(CURRENT_PASSWORD)
                .build();
    }

    @Test
    void updateUsername_savesNewUsernameAndReturnsResponse_whenUsernameFreeAndPasswordMatches() {
        UserEntity user = userWithHash();
        when(passwordEncoder.matches(CURRENT_PASSWORD, PASSWORD_HASH)).thenReturn(true);
        when(userRepository.existsByUsername(NEW_USERNAME)).thenReturn(false);
        when(userRepository.save(any(UserEntity.class))).thenAnswer(inv -> inv.getArgument(0));

        UserResponse response = userService.updateUsername(user, request());

        assertThat(response.getId()).isEqualTo(USER_ID);
        assertThat(response.getUsername()).isEqualTo(NEW_USERNAME);

        ArgumentCaptor<UserEntity> captor = ArgumentCaptor.forClass(UserEntity.class);
        verify(userRepository).save(captor.capture());
        assertThat(captor.getValue().getUsername()).isEqualTo(NEW_USERNAME);
    }

    @Test
    void updateUsername_throwsInvalidCurrentPassword_whenPasswordDoesNotMatch() {
        UserEntity user = userWithHash();
        when(passwordEncoder.matches(CURRENT_PASSWORD, PASSWORD_HASH)).thenReturn(false);

        assertThatThrownBy(() -> userService.updateUsername(user, request()))
                .isInstanceOf(InvalidCurrentPasswordException.class);

        verify(userRepository, never()).existsByUsername(any());
        verify(userRepository, never()).save(any());
    }

    @Test
    void updateUsername_throwsUsernameAlreadyTaken_whenUsernameInUse() {
        UserEntity user = userWithHash();
        when(passwordEncoder.matches(CURRENT_PASSWORD, PASSWORD_HASH)).thenReturn(true);
        when(userRepository.existsByUsername(NEW_USERNAME)).thenReturn(true);

        assertThatThrownBy(() -> userService.updateUsername(user, request()))
                .isInstanceOf(UsernameAlreadyTakenException.class)
                .hasMessageContaining(NEW_USERNAME);

        verify(userRepository, never()).save(any());
    }
}
