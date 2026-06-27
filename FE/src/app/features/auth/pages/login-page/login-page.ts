import { HttpErrorResponse } from '@angular/common/http';
import {
  ChangeDetectionStrategy,
  Component,
  DestroyRef,
  HostListener,
  inject,
  signal,
} from '@angular/core';
import { takeUntilDestroyed } from '@angular/core/rxjs-interop';
import { FormBuilder, ReactiveFormsModule, Validators } from '@angular/forms';
import { Router, RouterLink } from '@angular/router';

import type { LoginRequest } from '../../../../core/api/generated';
import { AuthService } from '../../../../core/services/auth.service';
import { GbaBox } from '../../../../shared/ui-gba/gba-box/gba-box';
import { GbaButton } from '../../../../shared/ui-gba/gba-button/gba-button';
import { GbaPasswordInput } from '../../../../shared/ui-gba/gba-password-input/gba-password-input';

/**
 * Login screen (issue #142, restyled to the GBA design system in #236).
 *
 * Reactive form (username + password) that opens a session through
 * {@link AuthService.login}; the service owns the token and storage, so this
 * page only drives UI feedback and player-facing copy (the Professor voice —
 * see docs/design-system.md). A `401` arrives as an error of the observable
 * (the interceptor leaves auth-endpoint 401s untouched) and is surfaced inline
 * instead of triggering a global logout. On success it redirects to the root.
 */
@Component({
  selector: 'app-login-page',
  imports: [ReactiveFormsModule, RouterLink, GbaBox, GbaButton, GbaPasswordInput],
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

  // Login validates against existing accounts, so only `required` — minLength
  // belongs to registration (FD-18) where the account is created.
  protected readonly form = this.fb.nonNullable.group({
    username: ['', [Validators.required]],
    password: ['', [Validators.required]],
  });

  /** ESC clears the error and resets the form to its pristine state (H3). */
  @HostListener('document:keydown.escape')
  protected onEscape(): void {
    this.form.reset();
    this.error.set(null);
  }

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
        next: () => void this.router.navigateByUrl('/overworld'),
        error: (err: HttpErrorResponse) => {
          this.error.set(
            err.status === 401
              ? 'Ese nombre y esa contraseña no coinciden. Revisá y probá de nuevo.'
              : 'El camino se cortó por un momento. Probá de nuevo en unos segundos.',
          );
          this.submitting.set(false);
        },
      });
  }
}
