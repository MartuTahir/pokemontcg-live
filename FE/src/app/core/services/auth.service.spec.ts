import { TestBed } from '@angular/core/testing';
import { provideHttpClient } from '@angular/common/http';
import {
  HttpTestingController,
  provideHttpClientTesting,
} from '@angular/common/http/testing';

import { environment } from '../../../environments/environment';
import { AuthService } from './auth.service';
import { GameBridge } from './game-bridge';
import { TokenStorageService } from './token-storage.service';

const LOGIN_URL = `${environment.apiBaseUrl}/api/v1/auth/login`;
const REGISTER_URL = `${environment.apiBaseUrl}/api/v1/auth/register`;

describe('AuthService', () => {
  let http: HttpTestingController;

  function setup(): AuthService {
    TestBed.configureTestingModule({
      providers: [
        provideHttpClient(),
        provideHttpClientTesting(),
        AuthService,
        TokenStorageService,
      ],
    });
    http = TestBed.inject(HttpTestingController);
    return TestBed.inject(AuthService);
  }

  beforeEach(() => localStorage.clear());
  afterEach(() => {
    http.verify();
    localStorage.clear();
  });

  it('starts unauthenticated when nothing is stored', () => {
    const service = setup();
    expect(service.isAuthenticated()).toBeFalse();
    expect(service.token()).toBeNull();
    expect(service.username()).toBeNull();
  });

  it('hydrates the session from storage on construction', () => {
    localStorage.setItem('pkm_auth_token', 'persisted-jwt');
    localStorage.setItem('pkm_auth_username', 'ash');
    const service = setup();
    expect(service.isAuthenticated()).toBeTrue();
    expect(service.token()).toBe('persisted-jwt');
    expect(service.username()).toBe('ash');
  });

  it('login POSTs credentials and opens the session with the BE username', () => {
    const service = setup();
    service.login({ username: 'ash', password: 'pikachu123' }).subscribe();

    const req = http.expectOne(LOGIN_URL);
    expect(req.request.method).toBe('POST');
    expect(req.request.body).toEqual({ username: 'ash', password: 'pikachu123' });
    req.flush({ token: 'jwt-abc', tokenType: 'Bearer', expiresInMinutes: 1440, username: 'ash' });

    expect(service.token()).toBe('jwt-abc');
    expect(service.username()).toBe('ash');
    expect(service.isAuthenticated()).toBeTrue();
    expect(localStorage.getItem('pkm_auth_token')).toBe('jwt-abc');
    expect(localStorage.getItem('pkm_auth_username')).toBe('ash');
  });

  it('register POSTs credentials and opens the session (auto-login)', () => {
    const service = setup();
    service.register({ username: 'misty', password: 'staryu123' }).subscribe();

    const req = http.expectOne(REGISTER_URL);
    expect(req.request.method).toBe('POST');
    req.flush({ token: 'jwt-xyz', tokenType: 'Bearer', expiresInMinutes: 1440, username: 'misty' });

    expect(service.token()).toBe('jwt-xyz');
    expect(service.username()).toBe('misty');
    expect(service.isAuthenticated()).toBeTrue();
  });

  it('does not open a session when the response carries no token', () => {
    const service = setup();
    service.login({ username: 'ash', password: 'bad' }).subscribe();
    http.expectOne(LOGIN_URL).flush({ tokenType: 'Bearer' });

    expect(service.isAuthenticated()).toBeFalse();
    expect(localStorage.getItem('pkm_auth_token')).toBeNull();
    expect(localStorage.getItem('pkm_auth_username')).toBeNull();
  });

  it('logout clears the session and storage', () => {
    const service = setup();
    service.login({ username: 'ash', password: 'pikachu123' }).subscribe();
    http.expectOne(LOGIN_URL).flush({ token: 'jwt-abc', username: 'ash' });

    service.logout();

    expect(service.isAuthenticated()).toBeFalse();
    expect(service.token()).toBeNull();
    expect(service.username()).toBeNull();
    expect(localStorage.getItem('pkm_auth_token')).toBeNull();
    expect(localStorage.getItem('pkm_auth_username')).toBeNull();
  });

  describe('refreshes per-user onboarding on every session change', () => {
    it('after login', () => {
      const service = setup();
      const sync = spyOn(
        TestBed.inject(GameBridge),
        'syncOnboardingForCurrentUser',
      );

      service.login({ username: 'ash', password: 'pikachu123' }).subscribe();
      http.expectOne(LOGIN_URL).flush({ token: 'jwt-abc' });

      expect(sync).toHaveBeenCalledTimes(1);
    });

    it('after register (auto-login)', () => {
      const service = setup();
      const sync = spyOn(
        TestBed.inject(GameBridge),
        'syncOnboardingForCurrentUser',
      );

      service.register({ username: 'misty', password: 'staryu123' }).subscribe();
      http.expectOne(REGISTER_URL).flush({ token: 'jwt-xyz' });

      expect(sync).toHaveBeenCalledTimes(1);
    });

    it('after logout', () => {
      const service = setup();
      const sync = spyOn(
        TestBed.inject(GameBridge),
        'syncOnboardingForCurrentUser',
      );

      service.logout();

      expect(sync).toHaveBeenCalledTimes(1);
    });

    it('not when the response carries no token (session never opened)', () => {
      const service = setup();
      const sync = spyOn(
        TestBed.inject(GameBridge),
        'syncOnboardingForCurrentUser',
      );

      service.login({ username: 'ash', password: 'bad' }).subscribe();
      http.expectOne(LOGIN_URL).flush({ tokenType: 'Bearer' });

      expect(sync).not.toHaveBeenCalled();
    });
  });
});
