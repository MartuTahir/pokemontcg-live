import { TestBed } from '@angular/core/testing';

import { TokenStorageService } from './token-storage.service';

describe('TokenStorageService', () => {
  let service: TokenStorageService;

  beforeEach(() => {
    localStorage.clear();
    TestBed.configureTestingModule({ providers: [TokenStorageService] });
    service = TestBed.inject(TokenStorageService);
  });

  afterEach(() => localStorage.clear());

  it('returns null when no token is stored', () => {
    expect(service.token).toBeNull();
  });

  it('persists and reads back a token', () => {
    service.save('jwt-123');
    expect(service.token).toBe('jwt-123');
  });

  it('clear() removes the persisted token', () => {
    service.save('jwt-123');
    service.clear();
    expect(service.token).toBeNull();
  });
});
