import { WritableSignal, signal } from '@angular/core';
import { ComponentFixture, TestBed } from '@angular/core/testing';
import { Router, provideRouter } from '@angular/router';

import { AuthService } from '../../../core/services/auth.service';
import { AppHeader } from './app-header';

describe('AppHeader (#142)', () => {
  let fixture: ComponentFixture<AppHeader>;
  let authenticated: WritableSignal<boolean>;
  let logout: jasmine.Spy;
  let router: Router;

  function configure(initial: boolean): void {
    authenticated = signal(initial);
    logout = jasmine.createSpy('logout');
    TestBed.configureTestingModule({
      imports: [AppHeader],
      providers: [
        provideRouter([]),
        {
          provide: AuthService,
          useValue: { isAuthenticated: authenticated, logout },
        },
      ],
    });
    router = TestBed.inject(Router);
    spyOn(router, 'navigateByUrl');
  }

  function build(): HTMLElement {
    fixture = TestBed.createComponent(AppHeader);
    fixture.detectChanges();
    return fixture.nativeElement as HTMLElement;
  }

  function element<T extends HTMLElement>(testId: string): T | null {
    return fixture.nativeElement.querySelector(`[data-testid="${testId}"]`);
  }

  it('sin sesión muestra el link de login y oculta mazos y logout', () => {
    configure(false);

    build();

    expect(element('login')).not.toBeNull();
    expect(element('logout')).toBeNull();
    expect(element('nav-decks')).toBeNull();
    expect(element('nav-overworld')).toBeNull();
  });

  it('con sesión muestra mazos, el overworld y el botón de logout', () => {
    configure(true);

    build();

    expect(element('logout')).not.toBeNull();
    expect(element('nav-decks')).not.toBeNull();
    expect(element('nav-overworld')).not.toBeNull();
    expect(element('login')).toBeNull();
  });

  it('cerrar sesión llama a logout y redirige a /login', () => {
    configure(true);

    build();
    element<HTMLButtonElement>('logout')!.click();

    expect(logout).toHaveBeenCalled();
    expect(router.navigateByUrl).toHaveBeenCalledWith('/login');
  });

  it('reacciona al cambio de sesión en vivo', () => {
    configure(false);

    build();
    expect(element('login')).not.toBeNull();

    authenticated.set(true);
    fixture.detectChanges();

    expect(element('logout')).not.toBeNull();
    expect(element('login')).toBeNull();
  });
});
