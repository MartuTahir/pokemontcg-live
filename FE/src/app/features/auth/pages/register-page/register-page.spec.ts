import { HttpErrorResponse } from '@angular/common/http';
import { ComponentFixture, TestBed } from '@angular/core/testing';
import { Router, provideRouter } from '@angular/router';
import { of, throwError } from 'rxjs';

import type { AuthResponse } from '../../../../core/api/generated';
import { AuthService } from '../../../../core/services/auth.service';
import { RegisterPage } from './register-page';

const TOKEN: AuthResponse = { token: 'jwt', tokenType: 'Bearer', expiresInMinutes: 60 };

describe('RegisterPage (#142)', () => {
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

  function submit(): void {
    element<HTMLFormElement>('submit')!.closest('form')!.dispatchEvent(new Event('submit'));
    fixture.detectChanges();
  }

  it('con datos válidos llama a register y redirige a la raíz', () => {
    configure();
    auth.register.and.returnValue(of(TOKEN));

    build();
    fill('ash', 'pikapika');
    submit();

    expect(auth.register).toHaveBeenCalledWith({ username: 'ash', password: 'pikapika' });
    expect(router.navigateByUrl).toHaveBeenCalledWith('/');
  });

  it('un 409 muestra que el usuario ya está tomado y no redirige', () => {
    configure();
    auth.register.and.returnValue(
      throwError(() => new HttpErrorResponse({ status: 409 })),
    );

    build();
    fill('ash', 'pikapika');
    submit();

    expect(element('error')!.textContent).toContain('ya está tomado');
    expect(router.navigateByUrl).not.toHaveBeenCalled();
  });

  it('no permite enviar si las contraseñas no coinciden', () => {
    configure();

    build();
    fill('ash', 'pikapika', 'distinta');
    submit();

    expect(auth.register).not.toHaveBeenCalled();
    expect(element('confirm-error')).not.toBeNull();
  });

  it('no llama a register si el formulario está incompleto', () => {
    configure();

    build();
    submit();

    expect(auth.register).not.toHaveBeenCalled();
    expect(element('username-error')).not.toBeNull();
  });
});
