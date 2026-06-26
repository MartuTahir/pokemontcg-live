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
import ar.edu.utn.frc.tup.piii.services.exceptions.UsernameAlreadyTakenException;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class UserServiceTest {

    private static final Long USER_ID = 1L;
    private static final String OLD_USERNAME = "misty";
    private static final String NEW_USERNAME = "ash_ketchum";

    @Mock
    UserRepository userRepository;

    @InjectMocks
    UserService userService;

    @Test
    void updateUsername_savesNewUsernameAndReturnsResponse_whenUsernameFree() {
        UserEntity user = UserEntity.builder()
                .id(USER_ID)
                .username(OLD_USERNAME)
                .passwordHash("hash")
                .build();
        when(userRepository.existsByUsername(NEW_USERNAME)).thenReturn(false);
        when(userRepository.save(any(UserEntity.class))).thenAnswer(inv -> inv.getArgument(0));

        UserResponse response = userService.updateUsername(user, new UpdateUsernameRequest(NEW_USERNAME));

        assertThat(response.getId()).isEqualTo(USER_ID);
        assertThat(response.getUsername()).isEqualTo(NEW_USERNAME);

        ArgumentCaptor<UserEntity> captor = ArgumentCaptor.forClass(UserEntity.class);
        verify(userRepository).save(captor.capture());
        assertThat(captor.getValue().getUsername()).isEqualTo(NEW_USERNAME);
    }

    @Test
    void updateUsername_throwsUsernameAlreadyTaken_whenUsernameInUse() {
        UserEntity user = UserEntity.builder()
                .id(USER_ID)
                .username(OLD_USERNAME)
                .passwordHash("hash")
                .build();
        when(userRepository.existsByUsername(NEW_USERNAME)).thenReturn(true);

        assertThatThrownBy(() -> userService.updateUsername(user, new UpdateUsernameRequest(NEW_USERNAME)))
                .isInstanceOf(UsernameAlreadyTakenException.class)
                .hasMessageContaining(NEW_USERNAME);

        verify(userRepository, never()).save(any());
    }
}
