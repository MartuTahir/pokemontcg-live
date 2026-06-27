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

  it('returns null when nothing is stored', () => {
    expect(service.token).toBeNull();
    expect(service.username).toBeNull();
  });

  it('persists and reads back a token and username', () => {
    service.save('jwt-123', 'ash_ketchum');
    expect(service.token).toBe('jwt-123');
    expect(service.username).toBe('ash_ketchum');
  });

  it('clears any stored username when saving without one', () => {
    service.save('jwt-123', 'ash_ketchum');
    service.save('jwt-456', null);
    expect(service.token).toBe('jwt-456');
    expect(service.username).toBeNull();
  });

  it('clear() removes both token and username', () => {
    service.save('jwt-123', 'ash_ketchum');
    service.clear();
    expect(service.token).toBeNull();
    expect(service.username).toBeNull();
  });
});
