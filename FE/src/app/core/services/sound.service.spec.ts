import { TestBed } from '@angular/core/testing';

import { SoundService } from './sound.service';

describe('SoundService', () => {
  beforeEach(() => localStorage.clear());
  afterEach(() => localStorage.clear());

  function service(): SoundService {
    return TestBed.inject(SoundService);
  }

  it('defaults to enabled when there is no stored preference', () => {
    expect(service().enabled()).toBeTrue();
  });

  it('toggle flips the preference and persists it', () => {
    const svc = service();
    svc.toggle();
    expect(svc.enabled()).toBeFalse();
    expect(localStorage.getItem('pkm_sound_enabled')).toBe('false');

    svc.toggle();
    expect(svc.enabled()).toBeTrue();
    expect(localStorage.getItem('pkm_sound_enabled')).toBe('true');
  });

  it('setEnabled(false) persists the disabled preference', () => {
    const svc = service();
    svc.setEnabled(false);
    expect(svc.enabled()).toBeFalse();
    expect(localStorage.getItem('pkm_sound_enabled')).toBe('false');
  });
});
