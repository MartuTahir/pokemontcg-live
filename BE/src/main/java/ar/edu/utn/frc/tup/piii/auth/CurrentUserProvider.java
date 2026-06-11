package ar.edu.utn.frc.tup.piii.auth;

import ar.edu.utn.frc.tup.piii.entities.UserEntity;

/**
 * Resolves who the "current user" is for the in-flight request, abstracting
 * the controllers and services from how identity is actually obtained.
 *
 * <p>The production implementation ({@code SecurityContextCurrentUserProvider})
 * reads the authenticated user from Spring Security's
 * {@code SecurityContextHolder}, populated by the JWT filter (#138). It replaced
 * an earlier {@code X-User-Id} header stub (#140) by swapping <strong>only</strong>
 * this interface's binding — not a single controller or service. That is the
 * whole reason this contract exists.</p>
 */
public interface CurrentUserProvider {

    /**
     * @return the database id of the user making the current request
     * @throws UnauthorizedException if no user is bound to the request
     */
    Long currentUserId();

    /**
     * @return the {@link UserEntity} owning the current request
     * @throws UnauthorizedException if no user is bound to the request, or the
     *         id does not match any persisted user
     */
    UserEntity currentUser();
}
