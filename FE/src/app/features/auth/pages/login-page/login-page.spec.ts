import { HttpErrorResponse } from '@angular/common/http';
import { ComponentFixture, TestBed } from '@angular/core/testing';
import { Router, provideRouter } from '@angular/router';
import { of, throwError } from 'rxjs';

import type { AuthResponse } from '../../../../core/api/generated';
import { AuthService } from '../../../../core/services/auth.service';
import { LoginPage } from './login-page';

const TOKEN: AuthResponse = { token: 'jwt', tokenType: 'Bearer', expiresInMinutes: 60 };

describe('LoginPage (#142 · restyle GBA #236)', () => {
  let fixture: ComponentFixture<LoginPage>;
  let auth: jasmine.SpyObj<AuthService>;
  let router: Router;

  function configure(): void {
    auth = jasmine.createSpyObj<AuthService>('AuthService', ['login']);
    TestBed.configureTestingModule({
      imports: [LoginPage],
      providers: [provideRouter([]), { provide: AuthService, useValue: auth }],
    });
    router = TestBed.inject(Router);
    spyOn(router, 'navigateByUrl');
  }

  function build(): HTMLElement {
    fixture = TestBed.createComponent(LoginPage);
    fixture.detectChanges();
    return fixture.nativeElement as HTMLElement;
  }

  function element<T extends HTMLElement>(testId: string): T | null {
    return fixture.nativeElement.querySelector(`[data-testid="${testId}"]`);
  }

  function fill(username: string, password: string): void {
    const u = element<HTMLInputElement>('username')!;
    const p = element<HTMLInputElement>('password')!;
    u.value = username;
    u.dispatchEvent(new Event('input'));
    p.value = password;
    p.dispatchEvent(new Event('input'));
    fixture.detectChanges();
  }

  function submit(): void {
    element<HTMLFormElement>('submit')!.closest('form')!.dispatchEvent(new Event('submit'));
    fixture.detectChanges();
  }

  it('con credenciales válidas llama a login y redirige a la raíz', () => {
    configure();
    auth.login.and.returnValue(of(TOKEN));

    build();
    fill('ash', 'pikapika');
    submit();

    expect(auth.login).toHaveBeenCalledWith({ username: 'ash', password: 'pikapika' });
    expect(router.navigateByUrl).toHaveBeenCalledWith('/overworld');
  });

  it('un 401 muestra el error inline y no redirige', () => {
    configure();
    auth.login.and.returnValue(
      throwError(() => new HttpErrorResponse({ status: 401 })),
    );

    build();
    fill('ash', 'wrong');
    submit();

    const message = element('error')!.textContent!;
    expect(message).toContain('no coinciden');
    // The Professor voice never leaks technical terms (H9).
    expect(message).not.toMatch(/401|token|request|server|servidor|error/i);
    expect(router.navigateByUrl).not.toHaveBeenCalled();
  });

  it('un error de red muestra un mensaje genérico', () => {
    configure();
    auth.login.and.returnValue(
      throwError(() => new HttpErrorResponse({ status: 500 })),
    );

    build();
    fill('ash', 'pikapika');
    submit();

    expect(element('error')!.textContent).toContain('Probá de nuevo');
  });

  it('no llama a login si el formulario está incompleto', () => {
    configure();

    build();
    submit();

    expect(auth.login).not.toHaveBeenCalled();
    expect(element('username-error')).not.toBeNull();
  });

  it('expone un shell responsive sin overflow horizontal', () => {
    configure();

    const host = build();
    const page = element<HTMLElement>('login-page')!;
    const box = element<HTMLElement>('login-box')!;

    expect(page).not.toBeNull();
    expect(box).not.toBeNull();
    expect(page.classList).toContain('login');
    expect(box.classList).toContain('login__box');

    const pageStyles = getComputedStyle(page);
    const hostStyles = getComputedStyle(host);

    expect(pageStyles.overflowX).toBe('hidden');
    expect(hostStyles.display).toBe('block');
  });

  it('mantiene inputs y enlace secundario como targets táctiles de al menos 44px', () => {
    configure();

    build();

    const username = element<HTMLInputElement>('username')!;
    const password = element<HTMLInputElement>('password')!;
    const register = element<HTMLAnchorElement>('to-register')!;

    expect(parseFloat(getComputedStyle(username).minHeight)).toBeGreaterThanOrEqual(44);
    expect(parseFloat(getComputedStyle(password).minHeight)).toBeGreaterThanOrEqual(44);
    expect(parseFloat(getComputedStyle(register).minHeight)).toBeGreaterThanOrEqual(44);
    expect(register.classList).toContain('login__switch-link');
  });

  it('el campo de contraseña empieza oculto y el toggle lo muestra', () => {
    configure();

    build();

    const passwordInput = element<HTMLInputElement>('password')!;
    expect(passwordInput.type).toBe('password');

    element<HTMLButtonElement>('toggle-password')!.click();
    fixture.detectChanges();

    expect(passwordInput.type).toBe('text');
  });

  it('ESC resetea el formulario y limpia el error (H3)', () => {
    configure();
    auth.login.and.returnValue(
      throwError(() => new HttpErrorResponse({ status: 401 })),
    );

    build();
    fill('ash', 'wrong');
    submit();
    expect(element('error')).not.toBeNull();

    document.dispatchEvent(new KeyboardEvent('keydown', { key: 'Escape' }));
    fixture.detectChanges();

    expect(element('error')).toBeNull();
    expect(element<HTMLInputElement>('username')!.value).toBe('');
    expect(element<HTMLInputElement>('password')!.value).toBe('');
  });
});
