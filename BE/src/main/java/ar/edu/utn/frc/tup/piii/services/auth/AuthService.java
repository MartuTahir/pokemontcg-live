package ar.edu.utn.frc.tup.piii.services.auth;

import ar.edu.utn.frc.tup.piii.auth.JwtService;
import ar.edu.utn.frc.tup.piii.dtos.auth.AuthResponse;
import ar.edu.utn.frc.tup.piii.dtos.auth.LoginRequest;
import ar.edu.utn.frc.tup.piii.dtos.auth.RegisterRequest;
import ar.edu.utn.frc.tup.piii.entities.AvatarType;
import ar.edu.utn.frc.tup.piii.entities.UserEntity;
import ar.edu.utn.frc.tup.piii.repositories.UserRepository;
import ar.edu.utn.frc.tup.piii.services.exceptions.InvalidCredentialsException;
import ar.edu.utn.frc.tup.piii.services.exceptions.UsernameAlreadyTakenException;
import java.util.Optional;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Use cases for the {@code /api/v1/auth/**} endpoints (#139).
 *
 * <p>Register and login share the same return shape — a freshly issued JWT —
 * so the frontend has a single source of token (auto-login on register).</p>
 *
 * <p>Both failure modes of login throw {@link InvalidCredentialsException} with
 * the same message: distinguishing "user not found" from "wrong password" would
 * let an attacker enumerate valid usernames.</p>
 */
@Service
@RequiredArgsConstructor
public class AuthService {

    private static final String BEARER = "Bearer";

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;

    @Value("${security.jwt.expiration-minutes}")
    private long expirationMinutes;

    @Transactional
    public AuthResponse register(RegisterRequest request) {
        String username = request.getUsername();
        if (userRepository.existsByUsername(username)) {
            throw new UsernameAlreadyTakenException(username);
        }
        AvatarType avatar = request.getAvatar() != null ? request.getAvatar() : AvatarType.MALE;
        UserEntity user = UserEntity.builder()
                .username(username)
                .passwordHash(passwordEncoder.encode(request.getPassword()))
                .avatar(avatar)
                .build();
        UserEntity saved = userRepository.save(user);
        return buildResponse(saved);
    }

    @Transactional(readOnly = true)
    public AuthResponse login(LoginRequest request) {
        Optional<UserEntity> maybeUser = userRepository.findByUsername(request.getUsername());
        if (maybeUser.isEmpty()) {
            throw new InvalidCredentialsException();
        }
        UserEntity user = maybeUser.get();
        if (!passwordEncoder.matches(request.getPassword(), user.getPasswordHash())) {
            throw new InvalidCredentialsException();
        }
        return buildResponse(user);
    }

    // The JWT sub claim carries the user id (see JwtService), not the username,
    // so we surface the username in the auth response too. The FE persists it
    // alongside the token to render trainer-card screens without an extra /me
    // round-trip (#364).
    private AuthResponse buildResponse(UserEntity user) {
        return AuthResponse.builder()
                .token(jwtService.generateToken(user.getId()))
                .tokenType(BEARER)
                .expiresInMinutes(expirationMinutes)
                .username(user.getUsername())
                .avatar(user.getAvatar())
                .build();
    }
}
