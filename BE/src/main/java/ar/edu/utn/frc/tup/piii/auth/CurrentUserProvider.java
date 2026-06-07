package ar.edu.utn.frc.tup.piii.auth;

import ar.edu.utn.frc.tup.piii.entities.UserEntity;

/**
 * Resolves who the "current user" is for the in-flight request, abstracting
 * the controllers and services from how identity is actually obtained.
 *
 * <p>Today there is a single implementation ({@code HeaderCurrentUserProvider})
 * that reads the user id from a request header — useful for #68 while no auth
 * layer exists. When JWT lands (future issue), a second implementation will
 * read the user from Spring Security's {@code SecurityContextHolder}; switching
 * to it must require touching <strong>only</strong> this interface's bindings,
 * not a single controller or service. That is the whole reason this contract
 * exists.</p>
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
