import { HttpErrorResponse } from '@angular/common/http';
import { ComponentFixture, TestBed } from '@angular/core/testing';
import { Router, provideRouter } from '@angular/router';
import { of, throwError } from 'rxjs';

import type { AuthResponse } from '../../../../core/api/generated';
import { AuthService } from '../../../../core/services/auth.service';
import { RegisterPage } from './register-page';

const TOKEN: AuthResponse = { token: 'jwt', tokenType: 'Bearer', expiresInMinutes: 60 };

describe('RegisterPage (#142 · restyle GBA #237)', () => {
  let fixture: ComponentFixture<RegisterPage>;
  let auth: jasmine.SpyObj<AuthService>;
  let router: Router;

  function configure(): void {
    auth = jasmine.createSpyObj<AuthService>('AuthService', ['register']);
    TestBed.configureTestingModule({
      imports: [RegisterPage],
      providers: [provideRouter([]), { provide: AuthService, useValue: auth }],
    });
    router = TestBed.inject(Router);
    spyOn(router, 'navigateByUrl');
  }

  function build(): HTMLElement {
    fixture = TestBed.createComponent(RegisterPage);
    fixture.detectChanges();
    return fixture.nativeElement as HTMLElement;
  }

  function element<T extends HTMLElement>(testId: string): T | null {
    return fixture.nativeElement.querySelector(`[data-testid="${testId}"]`);
  }

  function setInput(testId: string, value: string): void {
    const input = element<HTMLInputElement>(testId)!;
    input.value = value;
    input.dispatchEvent(new Event('input'));
  }

  function fill(username: string, password: string, confirm = password): void {
    setInput('username', username);
    setInput('password', password);
    setInput('confirm', confirm);
    fixture.detectChanges();
  }

  /** Clicks the "Siguiente" button to advance to step 2. */
  function next(): void {
    element<HTMLElement>('next')!.querySelector('button')!.click();
    fixture.detectChanges();
  }

  /** Submits the form from step 2. */
  function submit(): void {
    const form = fixture.nativeElement.querySelector('form') as HTMLFormElement;
    form.dispatchEvent(new Event('submit'));
    fixture.detectChanges();
  }

  it('step 1 muestra los campos de usuario y contraseña', () => {
    configure();
    build();
    expect(element('username')).not.toBeNull();
    expect(element('password')).not.toBeNull();
    expect(element('confirm')).not.toBeNull();
    expect(element('next')).not.toBeNull();
    expect(element('submit')).toBeNull();
  });

  it('avanza al paso 2 con datos válidos y muestra el selector de avatar', () => {
    configure();
    build();
    fill('ash', 'pikapika');
    next();
    expect(element('next')).toBeNull();
    expect(element('submit')).not.toBeNull();
  });

  it('con datos válidos llama a register y redirige a la raíz', () => {
    configure();
    auth.register.and.returnValue(of(TOKEN));

    build();
    fill('ash', 'pikapika');
    next();
    submit();

    expect(auth.register).toHaveBeenCalledWith({ username: 'ash', password: 'pikapika', avatar: 'MALE' });
    expect(router.navigateByUrl).toHaveBeenCalledWith('/overworld');
  });

  it('un 409 muestra que el usuario ya está tomado y no redirige', () => {
    configure();
    auth.register.and.returnValue(
      throwError(() => new HttpErrorResponse({ status: 409 })),
    );

    build();
    fill('ash', 'pikapika');
    next();
    submit();

    const message = element('error')!.textContent!;
    expect(message).toContain('ya está tomado');
    // The Professor voice never leaks technical terms (H9).
    expect(message).not.toMatch(/409|token|request|server|servidor|error/i);
    expect(router.navigateByUrl).not.toHaveBeenCalled();
  });

  it('passwords que no coinciden bloquean el avance al paso 2', () => {
    configure();

    build();
    fill('ash', 'pikapika', 'distinta');
    next();

    // Still on step 1 — submit button not visible
    expect(element('submit')).toBeNull();
    expect(element('confirm-error')).not.toBeNull();
    expect(auth.register).not.toHaveBeenCalled();
  });

  it('ESC en paso 1 resetea el formulario y limpia el error (H3)', () => {
    configure();
    auth.register.and.returnValue(
      throwError(() => new HttpErrorResponse({ status: 409 })),
    );

    build();
    fill('ash', 'pikapika');
    next();
    submit();
    expect(element('error')).not.toBeNull();

    // ESC from step 2 goes back to step 1
    document.dispatchEvent(new KeyboardEvent('keydown', { key: 'Escape' }));
    fixture.detectChanges();

    expect(element('next')).not.toBeNull();
    expect(element('submit')).toBeNull();

    // ESC from step 1 resets the form
    document.dispatchEvent(new KeyboardEvent('keydown', { key: 'Escape' }));
    fixture.detectChanges();

    expect(element('error')).toBeNull();
    expect(element<HTMLInputElement>('username')!.value).toBe('');
  });

  it('ESC en paso 2 vuelve al paso 1 sin borrar los datos', () => {
    configure();
    build();
    fill('ash', 'pikapika');
    next();

    expect(element('submit')).not.toBeNull();

    document.dispatchEvent(new KeyboardEvent('keydown', { key: 'Escape' }));
    fixture.detectChanges();

    expect(element('next')).not.toBeNull();
    expect(element('submit')).toBeNull();
    expect(element<HTMLInputElement>('username')!.value).toBe('ash');
  });

  it('volver desde el paso 2 regresa al paso 1', () => {
    configure();
    build();
    fill('ash', 'pikapika');
    next();

    element<HTMLButtonElement>('back')!.click();
    fixture.detectChanges();

    expect(element('next')).not.toBeNull();
    expect(element('submit')).toBeNull();
  });

  it('los toggles de contraseña y confirmación son independientes', () => {
    configure();
    build();

    const passwordInput = element<HTMLInputElement>('password')!;
    const confirmInput = element<HTMLInputElement>('confirm')!;

    expect(passwordInput.type).toBe('password');
    expect(confirmInput.type).toBe('password');

    element<HTMLButtonElement>('toggle-password')!.click();
    fixture.detectChanges();

    expect(passwordInput.type).toBe('text');
    expect(confirmInput.type).toBe('password');

    element<HTMLButtonElement>('toggle-confirm')!.click();
    fixture.detectChanges();

    expect(passwordInput.type).toBe('text');
    expect(confirmInput.type).toBe('text');
  });

  it('no avanza al paso 2 si el formulario está incompleto', () => {
    configure();

    build();
    next();

    expect(auth.register).not.toHaveBeenCalled();
    expect(element('username-error')).not.toBeNull();
    expect(element('submit')).toBeNull();
  });
});
