package ar.edu.utn.frc.tup.piii.services.auth;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import ar.edu.utn.frc.tup.piii.auth.JwtService;
import ar.edu.utn.frc.tup.piii.dtos.auth.AuthResponse;
import ar.edu.utn.frc.tup.piii.dtos.auth.LoginRequest;
import ar.edu.utn.frc.tup.piii.dtos.auth.RegisterRequest;
import ar.edu.utn.frc.tup.piii.entities.UserEntity;
import ar.edu.utn.frc.tup.piii.repositories.UserRepository;
import ar.edu.utn.frc.tup.piii.services.exceptions.InvalidCredentialsException;
import ar.edu.utn.frc.tup.piii.services.exceptions.UsernameAlreadyTakenException;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.util.ReflectionTestUtils;

@ExtendWith(MockitoExtension.class)
class AuthServiceTest {

    private static final String USERNAME = "ash_ketchum";
    private static final String RAW_PASSWORD = "pikachu123";
    private static final String HASHED = "$2a$10$hashed";
    private static final String TOKEN = "signed.jwt.token";
    private static final Long USER_ID = 42L;
    private static final long EXP_MIN = 1440L;

    @Mock UserRepository userRepository;
    @Mock PasswordEncoder passwordEncoder;
    @Mock JwtService jwtService;

    @InjectMocks AuthService authService;

    @BeforeEach
    void wireExpiration() {
        ReflectionTestUtils.setField(authService, "expirationMinutes", EXP_MIN);
    }

    @Test
    void register_persistsHashedUserAndReturnsToken_whenUsernameFree() {
        when(userRepository.existsByUsername(USERNAME)).thenReturn(false);
        when(passwordEncoder.encode(RAW_PASSWORD)).thenReturn(HASHED);
        when(userRepository.save(any(UserEntity.class))).thenAnswer(inv -> {
            UserEntity u = inv.getArgument(0);
            u.setId(USER_ID);
            return u;
        });
        when(jwtService.generateToken(USER_ID)).thenReturn(TOKEN);

        AuthResponse response = authService.register(
                RegisterRequest.builder().username(USERNAME).password(RAW_PASSWORD).build());

        assertThat(response.getToken()).isEqualTo(TOKEN);
        assertThat(response.getTokenType()).isEqualTo("Bearer");
        assertThat(response.getExpiresInMinutes()).isEqualTo(EXP_MIN);
        assertThat(response.getUsername()).isEqualTo(USERNAME);

        ArgumentCaptor<UserEntity> captor = ArgumentCaptor.forClass(UserEntity.class);
        verify(userRepository).save(captor.capture());
        UserEntity persisted = captor.getValue();
        assertThat(persisted.getUsername()).isEqualTo(USERNAME);
        assertThat(persisted.getPasswordHash()).isEqualTo(HASHED);
    }

    @Test
    void register_throwsUsernameAlreadyTaken_whenUsernameExists() {
        when(userRepository.existsByUsername(USERNAME)).thenReturn(true);

        assertThatThrownBy(() -> authService.register(
                RegisterRequest.builder().username(USERNAME).password(RAW_PASSWORD).build()))
                .isInstanceOf(UsernameAlreadyTakenException.class)
                .hasMessageContaining(USERNAME);

        verify(userRepository, never()).save(any());
        verify(jwtService, never()).generateToken(any());
    }

    @Test
    void login_returnsAuthResponseWithToken_whenCredentialsMatch() {
        UserEntity user = UserEntity.builder()
                .id(USER_ID).username(USERNAME).passwordHash(HASHED).build();
        when(userRepository.findByUsername(USERNAME)).thenReturn(Optional.of(user));
        when(passwordEncoder.matches(RAW_PASSWORD, HASHED)).thenReturn(true);
        when(jwtService.generateToken(USER_ID)).thenReturn(TOKEN);

        AuthResponse response = authService.login(
                LoginRequest.builder().username(USERNAME).password(RAW_PASSWORD).build());

        assertThat(response.getToken()).isEqualTo(TOKEN);
        assertThat(response.getTokenType()).isEqualTo("Bearer");
        assertThat(response.getExpiresInMinutes()).isEqualTo(EXP_MIN);
        assertThat(response.getUsername()).isEqualTo(USERNAME);
    }

    @Test
    void login_throwsInvalidCredentials_whenUserNotFound() {
        when(userRepository.findByUsername(USERNAME)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> authService.login(
                LoginRequest.builder().username(USERNAME).password(RAW_PASSWORD).build()))
                .isInstanceOf(InvalidCredentialsException.class)
                .hasMessage("Credenciales inválidas.");

        verify(passwordEncoder, never()).matches(anyString(), anyString());
        verify(jwtService, never()).generateToken(any());
    }

    @Test
    void login_throwsInvalidCredentials_whenPasswordMismatch() {
        UserEntity user = UserEntity.builder()
                .id(USER_ID).username(USERNAME).passwordHash(HASHED).build();
        when(userRepository.findByUsername(USERNAME)).thenReturn(Optional.of(user));
        when(passwordEncoder.matches(RAW_PASSWORD, HASHED)).thenReturn(false);

        assertThatThrownBy(() -> authService.login(
                LoginRequest.builder().username(USERNAME).password(RAW_PASSWORD).build()))
                .isInstanceOf(InvalidCredentialsException.class)
                .hasMessage("Credenciales inválidas.");

        verify(jwtService, never()).generateToken(any());
    }

    @Test
    void login_doesNotLeakWhichFieldFailed() {
        when(userRepository.findByUsername(eq("ghost"))).thenReturn(Optional.empty());
        UserEntity existing = UserEntity.builder()
                .id(USER_ID).username(USERNAME).passwordHash(HASHED).build();
        when(userRepository.findByUsername(eq(USERNAME))).thenReturn(Optional.of(existing));
        when(passwordEncoder.matches("wrong", HASHED)).thenReturn(false);

        Throwable userMissing = catchThrowable(() -> authService.login(
                LoginRequest.builder().username("ghost").password("whatever").build()));
        Throwable passwordWrong = catchThrowable(() -> authService.login(
                LoginRequest.builder().username(USERNAME).password("wrong").build()));

        assertThat(userMissing).isInstanceOf(InvalidCredentialsException.class);
        assertThat(passwordWrong).isInstanceOf(InvalidCredentialsException.class);
        assertThat(userMissing.getMessage()).isEqualTo(passwordWrong.getMessage());
    }

    private static Throwable catchThrowable(Runnable action) {
        try {
            action.run();
            return null;
        } catch (Throwable t) {
            return t;
        }
    }
}
