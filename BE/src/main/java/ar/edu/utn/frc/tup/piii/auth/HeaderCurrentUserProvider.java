package ar.edu.utn.frc.tup.piii.auth;

import ar.edu.utn.frc.tup.piii.entities.UserEntity;
import ar.edu.utn.frc.tup.piii.repositories.UserRepository;
import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

/**
 * Stub {@link CurrentUserProvider} that reads the user id from the
 * {@code X-User-Id} request header. Intended as the development-time bridge
 * until a real authentication layer (JWT) is wired in.
 *
 * <p>Replacing this implementation with a JWT-backed one is the only change
 * required to enable proper authentication — every controller and service
 * keeps depending on {@link CurrentUserProvider}.</p>
 */
@Component
@RequiredArgsConstructor
public class HeaderCurrentUserProvider implements CurrentUserProvider {

    static final String USER_ID_HEADER = "X-User-Id";

    private final HttpServletRequest request;
    private final UserRepository userRepository;

    @Override
    public Long currentUserId() {
        String raw = request.getHeader(USER_ID_HEADER);
        if (raw == null || raw.isBlank()) {
            throw new UnauthorizedException(
                    "Falta el header " + USER_ID_HEADER + " que identifica al usuario.");
        }
        try {
            return Long.valueOf(raw);
        } catch (NumberFormatException ex) {
            throw new UnauthorizedException(
                    "El header " + USER_ID_HEADER + " debe ser numérico.");
        }
    }

    @Override
    public UserEntity currentUser() {
        Long id = currentUserId();
        return userRepository.findById(id)
                .orElseThrow(() -> new UnauthorizedException(
                        "El usuario " + id + " no existe."));
    }
}
