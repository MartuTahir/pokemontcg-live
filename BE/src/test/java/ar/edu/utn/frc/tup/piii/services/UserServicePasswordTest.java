package ar.edu.utn.frc.tup.piii.services;

import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import ar.edu.utn.frc.tup.piii.dtos.users.UpdatePasswordRequest;
import ar.edu.utn.frc.tup.piii.entities.UserEntity;
import ar.edu.utn.frc.tup.piii.repositories.UserRepository;
import ar.edu.utn.frc.tup.piii.services.exceptions.InvalidCurrentPasswordException;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.password.PasswordEncoder;

@ExtendWith(MockitoExtension.class)
class UserServicePasswordTest {

    private static final String CURRENT_HASH = "$2a$10$currentHash";
    private static final String NEW_HASH = "$2a$10$newHash";
    private static final String CURRENT_RAW = "contrasenaActual";
    private static final String NEW_RAW = "nuevaContrasena123";

    @Mock UserRepository userRepository;
    @Mock PasswordEncoder passwordEncoder;

    @InjectMocks UserService userService;

    @Test
    void updatePassword_savesNewHashedPassword_whenCurrentPasswordMatches() {
        UserEntity user = UserEntity.builder()
                .id(1L).username("ash").passwordHash(CURRENT_HASH).build();
        when(passwordEncoder.matches(CURRENT_RAW, CURRENT_HASH)).thenReturn(true);
        when(passwordEncoder.encode(NEW_RAW)).thenReturn(NEW_HASH);
        when(userRepository.save(any(UserEntity.class))).thenAnswer(inv -> inv.getArgument(0));

        assertThatCode(() -> userService.updatePassword(user,
                new UpdatePasswordRequest(CURRENT_RAW, NEW_RAW)))
                .doesNotThrowAnyException();

        ArgumentCaptor<UserEntity> captor = ArgumentCaptor.forClass(UserEntity.class);
        verify(userRepository).save(captor.capture());
        assert captor.getValue().getPasswordHash().equals(NEW_HASH);
    }

    @Test
    void updatePassword_throwsInvalidCurrentPassword_whenCurrentPasswordWrong() {
        UserEntity user = UserEntity.builder()
                .id(1L).username("ash").passwordHash(CURRENT_HASH).build();
        when(passwordEncoder.matches(CURRENT_RAW, CURRENT_HASH)).thenReturn(false);

        assertThatThrownBy(() -> userService.updatePassword(user,
                new UpdatePasswordRequest(CURRENT_RAW, NEW_RAW)))
                .isInstanceOf(InvalidCurrentPasswordException.class);

        verify(userRepository, never()).save(any());
    }
}
