import { HttpErrorResponse, HttpInterceptorFn } from '@angular/common/http';
import { inject } from '@angular/core';
import { Router } from '@angular/router';
import { catchError, throwError } from 'rxjs';

import { environment } from '../../../environments/environment';
import { AuthService } from '../services/auth.service';

const AUTH_ENDPOINT = `${environment.apiBaseUrl}/api/v1/auth`;

/**
 * Attaches the `Authorization: Bearer <token>` header to API requests and
 * reacts to a global session expiry.
 *
 * - The header is added only to requests targeting our own API (`apiBaseUrl`)
 *   and only when a token exists, so third-party calls never leak the JWT.
 * - A `401` on a non-auth API request means the token is gone or expired:
 *   close the session and bounce to `/login`. A `401` on the auth endpoints
 *   themselves (e.g. wrong password on login) is left untouched so the
 *   login/register screens can surface the error.
 */
export const authInterceptor: HttpInterceptorFn = (req, next) => {
  const auth = inject(AuthService);
  const router = inject(Router);

  const isApiRequest = req.url.startsWith(environment.apiBaseUrl);
  const isAuthRequest = req.url.startsWith(AUTH_ENDPOINT);
  const token = auth.token();

  const authReq =
    token && isApiRequest
      ? req.clone({ setHeaders: { Authorization: `Bearer ${token}` } })
      : req;

  return next(authReq).pipe(
    catchError((err: HttpErrorResponse) => {
      if (err.status === 401 && isApiRequest && !isAuthRequest) {
        auth.logout();
        void router.navigate(['/login']);
      }
      return throwError(() => err);
    }),
  );
};
