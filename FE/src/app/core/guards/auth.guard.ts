import { inject } from '@angular/core';
import { CanActivateFn, Router } from '@angular/router';

import { AuthService } from '../services/auth.service';

/**
 * Protects private routes. Lets the navigation through when there is an open
 * session; otherwise redirects to `/login` by returning a `UrlTree`.
 *
 * Not wired to any route yet — the `/login` screen lands with #142. Attach it
 * to private routes via `canActivate: [authGuard]` once that screen exists.
 */
export const authGuard: CanActivateFn = () => {
  const auth = inject(AuthService);
  const router = inject(Router);

  return auth.isAuthenticated() ? true : router.createUrlTree(['/login']);
};
