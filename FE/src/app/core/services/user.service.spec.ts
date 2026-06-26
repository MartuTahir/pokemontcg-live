import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { TestBed } from '@angular/core/testing';

import { UserService } from './user.service';

describe('UserService', () => {
  let service: UserService;
  let httpMock: HttpTestingController;

  beforeEach(() => {
    TestBed.configureTestingModule({
      providers: [provideHttpClient(), provideHttpClientTesting()],
    });
    service = TestBed.inject(UserService);
    httpMock = TestBed.inject(HttpTestingController);
  });

  afterEach(() => httpMock.verify());

  it('sends PATCH /api/v1/users/me with the new username', () => {
    service.changeUsername('misty').subscribe();

    const req = httpMock.expectOne('http://localhost:8080/api/v1/users/me');
    expect(req.request.method).toBe('PATCH');
    expect(req.request.body).toEqual({ username: 'misty' });
    req.flush({ id: 1, username: 'misty' });
  });

  it('returns the UserResponse from the server', () => {
    let result: { id: number; username: string } | undefined;

    service.changeUsername('brock').subscribe((res) => (result = res));

    const req = httpMock.expectOne('http://localhost:8080/api/v1/users/me');
    req.flush({ id: 2, username: 'brock' });

    expect(result).toEqual({ id: 2, username: 'brock' });
  });
});
