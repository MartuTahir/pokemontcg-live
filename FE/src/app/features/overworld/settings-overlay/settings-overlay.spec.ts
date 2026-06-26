import { ComponentFixture, TestBed } from '@angular/core/testing';
import { By } from '@angular/platform-browser';
import { provideRouter, Router } from '@angular/router';

import { AuthService } from '../../../core/services/auth.service';
import { GameBridge } from '../../../core/services/game-bridge';
import { SoundService } from '../../../core/services/sound.service';

import { SettingsOverlay } from './settings-overlay';

describe('SettingsOverlay', () => {
  let fixture: ComponentFixture<SettingsOverlay>;
  let component: SettingsOverlay;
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
    component = fixture.componentInstance;
    fixture.detectChanges();
  });

  afterEach(() => localStorage.clear());

  // ── Menú principal ──────────────────────────────────────────────────────────

  it('shows 3 menu items in the main view', () => {
    const items = fixture.debugElement.queryAll(By.css('[data-testid^="menu-item-"]'));
    expect(items.length).toBe(3);
    expect(fixture.debugElement.query(By.css('[data-testid="menu-item-sound"]'))).toBeTruthy();
    expect(fixture.debugElement.query(By.css('[data-testid="menu-item-controls"]'))).toBeTruthy();
    expect(fixture.debugElement.query(By.css('[data-testid="menu-item-account"]'))).toBeTruthy();
  });

  it('does not show sub-section content in main view', () => {
    expect(fixture.debugElement.query(By.css('[data-testid="sound-toggle"]'))).toBeNull();
    expect(fixture.debugElement.query(By.css('app-controls-panel'))).toBeNull();
    expect(fixture.debugElement.query(By.css('[data-testid="logout"]'))).toBeNull();
  });

  it('closes from the × button', () => {
    fixture.debugElement.query(By.css('[data-testid="close"]')).triggerEventHandler('pressed');
    expect(bridge.settingsOpen()).toBeFalse();
  });

  // ── Navegación a sub-secciones ──────────────────────────────────────────────

  it('navigates to Sonido section when clicking the menu item', () => {
    fixture.debugElement
      .query(By.css('[data-testid="menu-item-sound"]'))
      .triggerEventHandler('click');
    fixture.detectChanges();

    expect(fixture.debugElement.query(By.css('[data-testid="sound-toggle"]'))).toBeTruthy();
    expect(fixture.debugElement.query(By.css('[data-testid="back"]'))).toBeTruthy();
  });

  it('navigates to Controles section when clicking the menu item', () => {
    fixture.debugElement
      .query(By.css('[data-testid="menu-item-controls"]'))
      .triggerEventHandler('click');
    fixture.detectChanges();

    expect(fixture.debugElement.query(By.css('app-controls-panel'))).toBeTruthy();
  });

  it('navigates to Cuenta section when clicking the menu item', () => {
    fixture.debugElement
      .query(By.css('[data-testid="menu-item-account"]'))
      .triggerEventHandler('click');
    fixture.detectChanges();

    expect(fixture.debugElement.query(By.css('[data-testid="logout"]'))).toBeTruthy();
  });

  it('goes back to main menu when pressing Volver', () => {
    fixture.debugElement
      .query(By.css('[data-testid="menu-item-controls"]'))
      .triggerEventHandler('click');
    fixture.detectChanges();

    fixture.debugElement.query(By.css('[data-testid="back"]')).triggerEventHandler('pressed');
    fixture.detectChanges();

    expect(fixture.debugElement.query(By.css('[data-testid^="menu-item-"]'))).toBeTruthy();
    expect(fixture.debugElement.query(By.css('app-controls-panel'))).toBeNull();
  });

  // ── Navegación con teclado ──────────────────────────────────────────────────

  it('moves cursor down with ArrowDown', () => {
    expect(component['selectedIndex']()).toBe(0);
    fixture.nativeElement.dispatchEvent(new KeyboardEvent('keydown', { key: 'ArrowDown', bubbles: true }));
    fixture.detectChanges();
    expect(component['selectedIndex']()).toBe(1);
  });

  it('moves cursor up with ArrowUp and wraps around', () => {
    fixture.nativeElement.dispatchEvent(new KeyboardEvent('keydown', { key: 'ArrowUp', bubbles: true }));
    fixture.detectChanges();
    expect(component['selectedIndex']()).toBe(2);
  });

  it('navigates to selected section with Enter', () => {
    fixture.nativeElement.dispatchEvent(new KeyboardEvent('keydown', { key: 'Enter', bubbles: true }));
    fixture.detectChanges();
    expect(component['activeSection']()).toBe('sound');
  });

  it('does not move cursor when in a sub-section', () => {
    fixture.debugElement
      .query(By.css('[data-testid="menu-item-controls"]'))
      .triggerEventHandler('click');
    fixture.detectChanges();

    fixture.nativeElement.dispatchEvent(new KeyboardEvent('keydown', { key: 'ArrowDown', bubbles: true }));
    fixture.detectChanges();
    expect(component['activeSection']()).toBe('controls');
  });

  // ── Acciones en sub-secciones ───────────────────────────────────────────────

  it('toggles sound through the SoundService from the Sonido section', () => {
    fixture.debugElement
      .query(By.css('[data-testid="menu-item-sound"]'))
      .triggerEventHandler('click');
    fixture.detectChanges();

    const before = sound.enabled();
    fixture.debugElement
      .query(By.css('[data-testid="sound-toggle"]'))
      .triggerEventHandler('pressed');
    expect(sound.enabled()).toBe(!before);
  });

  it('logs out, closes the menu and routes to login from the Cuenta section', () => {
    fixture.debugElement
      .query(By.css('[data-testid="menu-item-account"]'))
      .triggerEventHandler('click');
    fixture.detectChanges();

    const logoutSpy = spyOn(auth, 'logout').and.callThrough();
    const navSpy = spyOn(router, 'navigateByUrl');

    fixture.debugElement.query(By.css('[data-testid="logout"]')).triggerEventHandler('pressed');

    expect(logoutSpy).toHaveBeenCalled();
    expect(navSpy).toHaveBeenCalledWith('/login');
    expect(bridge.settingsOpen()).toBeFalse();
  });

  it('closes from × button while in a sub-section', () => {
    fixture.debugElement
      .query(By.css('[data-testid="menu-item-account"]'))
      .triggerEventHandler('click');
    fixture.detectChanges();

    fixture.debugElement.query(By.css('[data-testid="close"]')).triggerEventHandler('pressed');
    expect(bridge.settingsOpen()).toBeFalse();
  });
});
