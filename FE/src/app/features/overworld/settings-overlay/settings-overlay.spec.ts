import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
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
  let httpMock: HttpTestingController;

  beforeEach(async () => {
    localStorage.clear();
    await TestBed.configureTestingModule({
      imports: [SettingsOverlay],
      providers: [
        provideRouter([]),
        provideHttpClient(),
        provideHttpClientTesting(),
      ],
    }).compileComponents();

    bridge = TestBed.inject(GameBridge);
    sound = TestBed.inject(SoundService);
    auth = TestBed.inject(AuthService);
    router = TestBed.inject(Router);
    httpMock = TestBed.inject(HttpTestingController);
    bridge.openSettings();

    fixture = TestBed.createComponent(SettingsOverlay);
    component = fixture.componentInstance;
    fixture.detectChanges();
  });

  afterEach(() => {
    httpMock.verify();
    localStorage.clear();
  });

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

    expect(fixture.debugElement.query(By.css('[data-testid="accordion-username"]'))).toBeTruthy();
    expect(fixture.debugElement.query(By.css('[data-testid="accordion-password"]'))).toBeTruthy();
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

  // ── Accordion en sección Cuenta ────────────────────────────────────────────

  const goToAccount = (f: ComponentFixture<SettingsOverlay>) => {
    f.debugElement
      .query(By.css('[data-testid="menu-item-account"]'))
      .triggerEventHandler('click');
    f.detectChanges();
  };

  const openUsernameAccordion = (f: ComponentFixture<SettingsOverlay>) => {
    goToAccount(f);
    f.debugElement
      .query(By.css('[data-testid="accordion-username"]'))
      .triggerEventHandler('click');
    f.detectChanges();
  };

  const fillUsernameForm = (
    f: ComponentFixture<SettingsOverlay>,
    username: string,
    currentPassword: string,
  ) => {
    const get = (testid: string): HTMLInputElement =>
      f.debugElement.query(By.css(`[data-testid="${testid}"]`)).nativeElement;

    get('username-input').value = username;
    get('username-input').dispatchEvent(new Event('input'));
    get('username-current-password-input').value = currentPassword;
    get('username-current-password-input').dispatchEvent(new Event('input'));
    f.detectChanges();
  };

  it('shows accordion headers but no form when entering Cuenta', () => {
    goToAccount(fixture);
    expect(fixture.debugElement.query(By.css('[data-testid="accordion-username"]'))).toBeTruthy();
    expect(fixture.debugElement.query(By.css('[data-testid="accordion-password"]'))).toBeTruthy();
    expect(fixture.debugElement.query(By.css('[data-testid="username-form"]'))).toBeNull();
  });

  it('expands username form when clicking the username accordion header', () => {
    openUsernameAccordion(fixture);
    expect(fixture.debugElement.query(By.css('[data-testid="username-form"]'))).toBeTruthy();
    expect(fixture.debugElement.query(By.css('[data-testid="accordion-username-body"]'))).toBeTruthy();
  });

  it('collapses username form when clicking the header a second time', () => {
    openUsernameAccordion(fixture);
    fixture.debugElement
      .query(By.css('[data-testid="accordion-username"]'))
      .triggerEventHandler('click');
    fixture.detectChanges();
    expect(fixture.debugElement.query(By.css('[data-testid="username-form"]'))).toBeNull();
  });

  it('expands password note when clicking the password accordion header', () => {
    goToAccount(fixture);
    fixture.debugElement
      .query(By.css('[data-testid="accordion-password"]'))
      .triggerEventHandler('click');
    fixture.detectChanges();
    expect(fixture.debugElement.query(By.css('[data-testid="accordion-password-body"]'))).toBeTruthy();
  });

  // ── Formulario cambiar username ─────────────────────────────────────────────

  it('disables the submit button when the input is empty', () => {
    openUsernameAccordion(fixture);
    const btn = fixture.debugElement.query(By.css('[data-testid="username-submit"]'));
    expect(btn.componentInstance.disabled()).toBeTrue();
  });

  it('disables the submit button when the username is too short', () => {
    openUsernameAccordion(fixture);
    const input: HTMLInputElement = fixture.debugElement.query(
      By.css('[data-testid="username-input"]'),
    ).nativeElement;
    input.value = 'ab';
    input.dispatchEvent(new Event('input'));
    fixture.detectChanges();
    const btn = fixture.debugElement.query(By.css('[data-testid="username-submit"]'));
    expect(btn.componentInstance.disabled()).toBeTrue();
  });

  it('shows an inline error when the username has spaces and field is dirty', () => {
    openUsernameAccordion(fixture);
    const input: HTMLInputElement = fixture.debugElement.query(
      By.css('[data-testid="username-input"]'),
    ).nativeElement;
    input.value = 'ash ketchum';
    input.dispatchEvent(new Event('input'));
    input.dispatchEvent(new Event('blur'));
    component['newUsernameCtrl'].markAsDirty();
    fixture.detectChanges();
    expect(fixture.debugElement.query(By.css('.settings-overlay__field-error'))).toBeTruthy();
  });

  it('keeps submit disabled when the password confirmation is missing', () => {
    openUsernameAccordion(fixture);
    const input: HTMLInputElement = fixture.debugElement.query(
      By.css('[data-testid="username-input"]'),
    ).nativeElement;
    input.value = 'misty';
    input.dispatchEvent(new Event('input'));
    fixture.detectChanges();

    const btn = fixture.debugElement.query(By.css('[data-testid="username-submit"]'));
    expect(btn.componentInstance.disabled()).toBeTrue();
  });

  it('toggles the username password confirmation visibility', () => {
    openUsernameAccordion(fixture);
    const input: HTMLInputElement = fixture.debugElement.query(
      By.css('[data-testid="username-current-password-input"]'),
    ).nativeElement;
    expect(input.type).toBe('password');
    fixture.debugElement
      .query(By.css('[data-testid="toggle-username-password"]'))
      .triggerEventHandler('click');
    fixture.detectChanges();
    expect(input.type).toBe('text');
  });

  it('calls PATCH /api/v1/users/me with username and password, then shows success', () => {
    openUsernameAccordion(fixture);
    fillUsernameForm(fixture, 'misty', 'secret123');
    submitUsernameForm(fixture);
    confirmUsernameChange(fixture);

    const req = httpMock.expectOne('http://localhost:8080/api/v1/users/me');
    expect(req.request.method).toBe('PATCH');
    expect(req.request.body).toEqual({ username: 'misty', currentPassword: 'secret123' });
    req.flush({ id: 1, username: 'misty' });
    fixture.detectChanges();

    expect(fixture.debugElement.query(By.css('[data-testid="username-success"]'))).toBeTruthy();
    expect(auth.username()).toBe('misty');
  });

  it('shows conflict message on 409 response', () => {
    openUsernameAccordion(fixture);
    fillUsernameForm(fixture, 'brock', 'secret123');
    submitUsernameForm(fixture);
    confirmUsernameChange(fixture);

    const req = httpMock.expectOne('http://localhost:8080/api/v1/users/me');
    req.flush({ message: 'Username taken' }, { status: 409, statusText: 'Conflict' });
    fixture.detectChanges();

    expect(fixture.debugElement.query(By.css('[data-testid="username-error409"]'))).toBeTruthy();
  });

  it('shows wrong-password message on 400 response', () => {
    openUsernameAccordion(fixture);
    fillUsernameForm(fixture, 'gary', 'wrongPass');
    submitUsernameForm(fixture);
    confirmUsernameChange(fixture);

    const req = httpMock.expectOne('http://localhost:8080/api/v1/users/me');
    req.flush({ message: 'Invalid current password' }, { status: 400, statusText: 'Bad Request' });
    fixture.detectChanges();

    expect(fixture.debugElement.query(By.css('[data-testid="username-error400"]'))).toBeTruthy();
  });

  it('shows generic error message on non-400/409 failure', () => {
    openUsernameAccordion(fixture);
    fillUsernameForm(fixture, 'gary', 'secret123');
    submitUsernameForm(fixture);
    confirmUsernameChange(fixture);

    const req = httpMock.expectOne('http://localhost:8080/api/v1/users/me');
    req.flush({ message: 'Server error' }, { status: 500, statusText: 'Internal Server Error' });
    fixture.detectChanges();

    expect(fixture.debugElement.query(By.css('[data-testid="username-error"]'))).toBeTruthy();
  });

  // ── Formulario cambiar contraseña ───────────────────────────────────────────

  const openPasswordAccordion = (f: ComponentFixture<SettingsOverlay>) => {
    goToAccount(f);
    f.debugElement
      .query(By.css('[data-testid="accordion-password"]'))
      .triggerEventHandler('click');
    f.detectChanges();
  };

  const fillPasswordForm = (
    f: ComponentFixture<SettingsOverlay>,
    current: string,
    newPwd: string,
    confirm: string,
  ) => {
    const get = (testid: string): HTMLInputElement =>
      f.debugElement.query(By.css(`[data-testid="${testid}"]`)).nativeElement;

    get('current-password-input').value = current;
    get('current-password-input').dispatchEvent(new Event('input'));
    get('new-password-input').value = newPwd;
    get('new-password-input').dispatchEvent(new Event('input'));
    get('confirm-password-input').value = confirm;
    get('confirm-password-input').dispatchEvent(new Event('input'));
    f.detectChanges();
  };

  it('shows the password form when clicking the password accordion header', () => {
    openPasswordAccordion(fixture);
    expect(fixture.debugElement.query(By.css('[data-testid="password-form"]'))).toBeTruthy();
  });

  it('disables the submit button when fields are empty', () => {
    openPasswordAccordion(fixture);
    const btn = fixture.debugElement.query(By.css('[data-testid="password-submit"]'));
    expect(btn.componentInstance.disabled()).toBeTrue();
  });

  it('disables submit when new password is too short', () => {
    openPasswordAccordion(fixture);
    fillPasswordForm(fixture, 'old123', 'abc', 'abc');
    const btn = fixture.debugElement.query(By.css('[data-testid="password-submit"]'));
    expect(btn.componentInstance.disabled()).toBeTrue();
  });

  it('disables submit when passwords do not match', () => {
    openPasswordAccordion(fixture);
    fillPasswordForm(fixture, 'old123', 'newPass1', 'newPass2');
    const btn = fixture.debugElement.query(By.css('[data-testid="password-submit"]'));
    expect(btn.componentInstance.disabled()).toBeTrue();
  });

  it('shows mismatch error when confirmPassword is dirty and passwords differ', () => {
    openPasswordAccordion(fixture);
    fillPasswordForm(fixture, 'old123', 'newPass1', 'newPass2');
    component['confirmPasswordCtrl'].markAsDirty();
    fixture.detectChanges();
    expect(fixture.debugElement.query(By.css('.settings-overlay__field-error'))).toBeTruthy();
  });

  it('toggles current password visibility', () => {
    openPasswordAccordion(fixture);
    const input: HTMLInputElement = fixture.debugElement.query(
      By.css('[data-testid="current-password-input"]'),
    ).nativeElement;
    expect(input.type).toBe('password');
    fixture.debugElement
      .query(By.css('[data-testid="toggle-current-password"]'))
      .triggerEventHandler('click');
    fixture.detectChanges();
    expect(input.type).toBe('text');
  });

  const submitUsernameForm = (f: ComponentFixture<SettingsOverlay>) => {
    f.debugElement.query(By.css('[data-testid="username-form"]')).triggerEventHandler('ngSubmit', null);
    f.detectChanges();
  };

  const confirmUsernameChange = (f: ComponentFixture<SettingsOverlay>) => {
    f.debugElement.query(By.css('[data-testid="username-confirm-ok"]')).triggerEventHandler('pressed');
    f.detectChanges();
  };

  const submitPasswordForm = (f: ComponentFixture<SettingsOverlay>) => {
    f.debugElement.query(By.css('[data-testid="password-form"]')).triggerEventHandler('ngSubmit', null);
    f.detectChanges();
  };

  const confirmPasswordChange = (f: ComponentFixture<SettingsOverlay>) => {
    f.debugElement.query(By.css('[data-testid="password-confirm-ok"]')).triggerEventHandler('pressed');
    f.detectChanges();
  };

  it('opens the confirmation dialog on submit without calling the API yet', () => {
    openPasswordAccordion(fixture);
    fillPasswordForm(fixture, 'oldPass1', 'newPass1', 'newPass1');

    expect(fixture.debugElement.query(By.css('[data-testid="password-confirm-ok"]'))).toBeNull();

    submitPasswordForm(fixture);

    expect(fixture.debugElement.query(By.css('[data-testid="password-confirm-ok"]'))).toBeTruthy();
    httpMock.expectNone('http://localhost:8080/api/v1/users/me/password');
  });

  it('cancels the confirmation dialog without calling the API', () => {
    openPasswordAccordion(fixture);
    fillPasswordForm(fixture, 'oldPass1', 'newPass1', 'newPass1');
    submitPasswordForm(fixture);

    fixture.debugElement
      .query(By.css('[data-testid="password-confirm-cancel"]'))
      .triggerEventHandler('pressed');
    fixture.detectChanges();

    expect(fixture.debugElement.query(By.css('[data-testid="password-confirm-ok"]'))).toBeNull();
    httpMock.expectNone('http://localhost:8080/api/v1/users/me/password');
  });

  it('calls PATCH /api/v1/users/me/password and shows success after confirming', () => {
    openPasswordAccordion(fixture);
    fillPasswordForm(fixture, 'oldPass1', 'newPass1', 'newPass1');
    submitPasswordForm(fixture);
    confirmPasswordChange(fixture);

    const req = httpMock.expectOne('http://localhost:8080/api/v1/users/me/password');
    expect(req.request.method).toBe('PATCH');
    expect(req.request.body).toEqual({ currentPassword: 'oldPass1', newPassword: 'newPass1' });
    req.flush(null);
    fixture.detectChanges();

    expect(fixture.debugElement.query(By.css('[data-testid="password-success"]'))).toBeTruthy();
    expect(fixture.debugElement.query(By.css('[data-testid="password-confirm-ok"]'))).toBeNull();
  });

  it('shows 401 error when current password is wrong after confirming', () => {
    openPasswordAccordion(fixture);
    fillPasswordForm(fixture, 'wrongPass', 'newPass1', 'newPass1');
    submitPasswordForm(fixture);
    confirmPasswordChange(fixture);

    const req = httpMock.expectOne('http://localhost:8080/api/v1/users/me/password');
    req.flush({ message: 'Unauthorized' }, { status: 401, statusText: 'Unauthorized' });
    fixture.detectChanges();

    expect(fixture.debugElement.query(By.css('[data-testid="password-error401"]'))).toBeTruthy();
  });

  it('shows generic error on non-401 failure after confirming', () => {
    openPasswordAccordion(fixture);
    fillPasswordForm(fixture, 'oldPass1', 'newPass1', 'newPass1');
    submitPasswordForm(fixture);
    confirmPasswordChange(fixture);

    const req = httpMock.expectOne('http://localhost:8080/api/v1/users/me/password');
    req.flush({ message: 'Server error' }, { status: 500, statusText: 'Internal Server Error' });
    fixture.detectChanges();

    expect(fixture.debugElement.query(By.css('[data-testid="password-error"]'))).toBeTruthy();
  });
});
