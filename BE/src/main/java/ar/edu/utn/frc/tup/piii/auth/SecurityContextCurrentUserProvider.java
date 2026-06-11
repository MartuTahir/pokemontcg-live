package ar.edu.utn.frc.tup.piii.auth;

import ar.edu.utn.frc.tup.piii.entities.UserEntity;
import ar.edu.utn.frc.tup.piii.repositories.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;

/**
 * {@link CurrentUserProvider} backed by Spring Security's
 * {@link SecurityContextHolder}.
 *
 * <p>Reads the principal that {@code JwtAuthenticationFilter} (#138) installs in
 * the context — the authenticated user id carried in the JWT {@code sub} claim —
 * and resolves the owning {@link UserEntity}. This is the production binding
 * that replaced the {@code X-User-Id} stub (#140): every controller and service
 * keeps depending on {@link CurrentUserProvider} unchanged — only this bean
 * knows that identity now comes from a JWT.</p>
 */
@Component
@RequiredArgsConstructor
public class SecurityContextCurrentUserProvider implements CurrentUserProvider {

    private final UserRepository userRepository;

    @Override
    public Long currentUserId() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication == null || !authentication.isAuthenticated()
                || !(authentication.getPrincipal() instanceof Long userId)) {
            throw new UnauthorizedException("No hay un usuario autenticado en la petición.");
        }
        return userId;
    }

    @Override
    public UserEntity currentUser() {
        Long id = currentUserId();
        return userRepository.findById(id)
                .orElseThrow(() -> new UnauthorizedException(
                        "El usuario " + id + " no existe."));
    }
}
