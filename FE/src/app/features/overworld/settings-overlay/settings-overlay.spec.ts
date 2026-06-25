import { ComponentFixture, TestBed } from '@angular/core/testing';
import { By } from '@angular/platform-browser';
import { provideRouter, Router } from '@angular/router';

import { AuthService } from '../../../core/services/auth.service';
import { GameBridge } from '../../../core/services/game-bridge';
import { SoundService } from '../../../core/services/sound.service';

import { SettingsOverlay } from './settings-overlay';

describe('SettingsOverlay', () => {
  let fixture: ComponentFixture<SettingsOverlay>;
  let bridge: GameBridge;
  let sound: SoundService;
  let auth: AuthService;
  let router: Router;

  beforeEach(async () => {
    localStorage.clear();
    await TestBed.configureTestingModule({
      imports: [SettingsOverlay],
      providers: [provideRouter([])],
    }).compileComponents();

    bridge = TestBed.inject(GameBridge);
    sound = TestBed.inject(SoundService);
    auth = TestBed.inject(AuthService);
    router = TestBed.inject(Router);
    bridge.openSettings();

    fixture = TestBed.createComponent(SettingsOverlay);
    fixture.detectChanges();
  });

  afterEach(() => localStorage.clear());

  it('shows the controls cheat-sheet, sound toggle and logout', () => {
    expect(fixture.debugElement.query(By.css('app-controls-panel'))).toBeTruthy();
    expect(fixture.debugElement.query(By.css('[data-testid="sound-toggle"]'))).toBeTruthy();
    expect(fixture.debugElement.query(By.css('[data-testid="logout"]'))).toBeTruthy();
  });

  it('toggles sound through the SoundService', () => {
    const before = sound.enabled();
    fixture.debugElement
      .query(By.css('[data-testid="sound-toggle"]'))
      .triggerEventHandler('pressed');
    expect(sound.enabled()).toBe(!before);
  });

  it('logs out, closes the menu and routes to login', () => {
    const logoutSpy = spyOn(auth, 'logout').and.callThrough();
    const navSpy = spyOn(router, 'navigateByUrl');

    fixture.debugElement.query(By.css('[data-testid="logout"]')).triggerEventHandler('pressed');

    expect(logoutSpy).toHaveBeenCalled();
    expect(navSpy).toHaveBeenCalledWith('/login');
    expect(bridge.settingsOpen()).toBeFalse();
  });

  it('closes from the × button', () => {
    fixture.debugElement.query(By.css('[data-testid="close"]')).triggerEventHandler('pressed');
    expect(bridge.settingsOpen()).toBeFalse();
  });
});
