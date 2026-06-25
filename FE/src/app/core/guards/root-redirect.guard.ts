import { inject } from '@angular/core';
import { CanActivateFn, Router } from '@angular/router';

import { AuthService } from '../services/auth.service';

/**
 * Decide a dónde aterriza el usuario cuando navega a la ruta raíz `/`.
 *
 * Reemplaza al stub histórico (`PokedexPage` "Feature de ejemplo") por una
 * decisión basada en la sesión:
 * - Con token activo → `/overworld` (entra directo al juego).
 * - Sin sesión → `/login` (formulario de auth).
 *
 * Devuelve siempre un `UrlTree` para que Angular haga el redirect sin
 * activar el target. Esto evita renderizar un componente intermedio.
 */
export const rootRedirectGuard: CanActivateFn = () => {
  const auth = inject(AuthService);
  const router = inject(Router);

  return auth.isAuthenticated()
    ? router.createUrlTree(['/overworld'])
    : router.createUrlTree(['/login']);
};
