import { TestBed } from '@angular/core/testing';
import {
  ActivatedRouteSnapshot,
  CanActivateFn,
  Router,
  RouterStateSnapshot,
  UrlTree,
} from '@angular/router';

import { AuthService } from '../services/auth.service';
import { authGuard } from './auth.guard';

describe('authGuard', () => {
  const route = {} as ActivatedRouteSnapshot;
  const state = { url: '/decks' } as RouterStateSnapshot;

  function runGuard(authenticated: boolean): boolean | UrlTree {
    TestBed.configureTestingModule({
      providers: [
        {
          provide: AuthService,
          useValue: { isAuthenticated: () => authenticated },
        },
      ],
    });
    return TestBed.runInInjectionContext(() =>
      (authGuard as CanActivateFn)(route, state),
    ) as boolean | UrlTree;
  }

  it('allows activation when authenticated', () => {
    expect(runGuard(true)).toBeTrue();
  });

  it('redirects to /login when not authenticated', () => {
    const result = runGuard(false);
    expect(result).toBeInstanceOf(UrlTree);
    const router = TestBed.inject(Router);
    expect((result as UrlTree).toString()).toBe(
      router.createUrlTree(['/login']).toString(),
    );
  });
});
