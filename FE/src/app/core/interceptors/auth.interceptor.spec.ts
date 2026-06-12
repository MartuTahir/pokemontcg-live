import { TestBed } from '@angular/core/testing';
import {
  HttpClient,
  provideHttpClient,
  withInterceptors,
} from '@angular/common/http';
import {
  HttpTestingController,
  provideHttpClientTesting,
} from '@angular/common/http/testing';
import { Router } from '@angular/router';

import { environment } from '../../../environments/environment';
import { AuthService } from '../services/auth.service';
import { authInterceptor } from './auth.interceptor';

const API_URL = `${environment.apiBaseUrl}/api/v1/cards`;
const LOGIN_URL = `${environment.apiBaseUrl}/api/v1/auth/login`;
const EXTERNAL_URL = 'https://images.pokemontcg.io/xy1/1.png';

describe('authInterceptor', () => {
  let http: HttpClient;
  let httpMock: HttpTestingController;
  let auth: jasmine.SpyObj<Pick<AuthService, 'token' | 'logout'>>;
  let router: jasmine.SpyObj<Pick<Router, 'navigate'>>;

  function setup(token: string | null): void {
    auth = jasmine.createSpyObj('AuthService', ['logout']);
    (auth as { token: () => string | null }).token = () => token;
    router = jasmine.createSpyObj('Router', ['navigate']);

    TestBed.configureTestingModule({
      providers: [
        provideHttpClient(withInterceptors([authInterceptor])),
        provideHttpClientTesting(),
        { provide: AuthService, useValue: auth },
        { provide: Router, useValue: router },
      ],
    });
    http = TestBed.inject(HttpClient);
    httpMock = TestBed.inject(HttpTestingController);
  }

  afterEach(() => httpMock.verify());

  it('adds the Bearer header to API requests when a token exists', () => {
    setup('jwt-abc');
    http.get(API_URL).subscribe();
    const req = httpMock.expectOne(API_URL);
    expect(req.request.headers.get('Authorization')).toBe('Bearer jwt-abc');
    req.flush({});
  });

  it('does not add the header when there is no token', () => {
    setup(null);
    http.get(API_URL).subscribe();
    const req = httpMock.expectOne(API_URL);
    expect(req.request.headers.has('Authorization')).toBeFalse();
    req.flush({});
  });

  it('never leaks the token to non-API (external) requests', () => {
    setup('jwt-abc');
    http.get(EXTERNAL_URL).subscribe();
    const req = httpMock.expectOne(EXTERNAL_URL);
    expect(req.request.headers.has('Authorization')).toBeFalse();
    req.flush({});
  });

  it('on 401 from the API: logs out and redirects to /login', () => {
    setup('jwt-abc');
    http.get(API_URL).subscribe({ error: () => undefined });
    httpMock
      .expectOne(API_URL)
      .flush('expired', { status: 401, statusText: 'Unauthorized' });

    expect(auth.logout).toHaveBeenCalledTimes(1);
    expect(router.navigate).toHaveBeenCalledWith(['/login']);
  });

  it('ignores a 401 from the auth endpoints (wrong credentials)', () => {
    setup(null);
    http.post(LOGIN_URL, {}).subscribe({ error: () => undefined });
    httpMock
      .expectOne(LOGIN_URL)
      .flush('bad creds', { status: 401, statusText: 'Unauthorized' });

    expect(auth.logout).not.toHaveBeenCalled();
    expect(router.navigate).not.toHaveBeenCalled();
  });
});
