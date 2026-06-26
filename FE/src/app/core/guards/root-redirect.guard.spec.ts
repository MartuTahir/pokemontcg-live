import { TestBed } from '@angular/core/testing';
import {
  ActivatedRouteSnapshot,
  CanActivateFn,
  Router,
  RouterStateSnapshot,
  UrlTree,
} from '@angular/router';

import { AuthService } from '../services/auth.service';
import { rootRedirectGuard } from './root-redirect.guard';

describe('rootRedirectGuard', () => {
  const route = {} as ActivatedRouteSnapshot;
  const state = { url: '/' } as RouterStateSnapshot;

  function runGuard(authenticated: boolean): UrlTree {
    TestBed.configureTestingModule({
      providers: [
        {
          provide: AuthService,
          useValue: { isAuthenticated: () => authenticated },
        },
      ],
    });
    return TestBed.runInInjectionContext(() =>
      (rootRedirectGuard as CanActivateFn)(route, state),
    ) as UrlTree;
  }

  it('redirige a /overworld cuando hay sesión activa', () => {
    const result = runGuard(true);
    const router = TestBed.inject(Router);
    expect(result).toBeInstanceOf(UrlTree);
    expect(result.toString()).toBe(router.createUrlTree(['/overworld']).toString());
  });

  it('redirige a /login cuando NO hay sesión activa', () => {
    const result = runGuard(false);
    const router = TestBed.inject(Router);
    expect(result).toBeInstanceOf(UrlTree);
    expect(result.toString()).toBe(router.createUrlTree(['/login']).toString());
  });
});
