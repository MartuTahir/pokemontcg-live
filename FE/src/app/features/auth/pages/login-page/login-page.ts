import { HttpErrorResponse } from '@angular/common/http';
import {
  ChangeDetectionStrategy,
  Component,
  DestroyRef,
  inject,
  signal,
} from '@angular/core';
import { takeUntilDestroyed } from '@angular/core/rxjs-interop';
import { FormBuilder, ReactiveFormsModule, Validators } from '@angular/forms';
import { Router, RouterLink } from '@angular/router';

import type { LoginRequest } from '../../../../core/api/generated';
import { AuthService } from '../../../../core/services/auth.service';

/**
 * Login screen (issue #142). Reactive form (username + password) that opens a
 * session through {@link AuthService.login}; the service owns the token and
 * storage, so this page only drives UI feedback. A `401` arrives as an error
 * of the observable (the interceptor leaves auth-endpoint 401s untouched) and
 * is surfaced inline instead of triggering a global logout. On success it
 * redirects to the app root.
 */
@Component({
  selector: 'app-login-page',
  imports: [ReactiveFormsModule, RouterLink],
  templateUrl: './login-page.html',
  styleUrl: './login-page.scss',
  changeDetection: ChangeDetectionStrategy.OnPush,
})
export class LoginPage {
  private readonly fb = inject(FormBuilder);
  private readonly auth = inject(AuthService);
  private readonly router = inject(Router);
  private readonly destroyRef = inject(DestroyRef);

  protected readonly submitting = signal(false);
  protected readonly error = signal<string | null>(null);

  protected readonly form = this.fb.nonNullable.group({
    username: ['', [Validators.required]],
    password: ['', [Validators.required]],
  });

  protected onSubmit(): void {
    if (this.form.invalid) {
      this.form.markAllAsTouched();
      return;
    }

    this.submitting.set(true);
    this.error.set(null);

    const credentials: LoginRequest = this.form.getRawValue();

    this.auth
      .login(credentials)
      .pipe(takeUntilDestroyed(this.destroyRef))
      .subscribe({
        next: () => void this.router.navigateByUrl('/'),
        error: (err: HttpErrorResponse) => {
          this.error.set(
            err.status === 401
              ? 'Usuario o contraseña incorrectos.'
              : 'No pudimos iniciar sesión. Probá de nuevo en un momento.',
          );
          this.submitting.set(false);
        },
      });
  }
}
