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
import {
  AbstractControl,
  FormBuilder,
  ReactiveFormsModule,
  ValidationErrors,
  Validators,
} from '@angular/forms';
import { Router, RouterLink } from '@angular/router';

import type { RegisterRequest } from '../../../../core/api/generated';
import { AuthService } from '../../../../core/services/auth.service';
import { GbaBox } from '../../../../shared/ui-gba/gba-box/gba-box';
import { GbaButton } from '../../../../shared/ui-gba/gba-button/gba-button';
import { GbaPasswordInput } from '../../../../shared/ui-gba/gba-password-input/gba-password-input';

/** Username length bounds mirror the BE contract (#139). */
const USERNAME_MIN = 3;
const USERNAME_MAX = 50;
/** Password length bounds mirror the BE contract (#139). */
const PASSWORD_MIN = 8;
const PASSWORD_MAX = 72;

/** Group validator: flags a mismatch between password and its confirmation. */
function passwordsMatch(group: AbstractControl): ValidationErrors | null {
  const password = group.get('password')?.value;
  const confirm = group.get('confirmPassword')?.value;
  return password === confirm ? null : { passwordMismatch: true };
}

/**
 * Registration screen (issue #142, restyled to the GBA design system in #237).
 * Reactive form (username + password + confirmation) that creates a user through
 * {@link AuthService.register}, which auto-logs in on the `201`. A `409` (username
 * taken) arrives as an observable error and is shown inline in the Professor voice
 * (see docs/design-system.md); on success it redirects to the app root.
 */
@Component({
  selector: 'app-register-page',
  imports: [ReactiveFormsModule, RouterLink, GbaBox, GbaButton, GbaPasswordInput],
  templateUrl: './register-page.html',
  styleUrl: './register-page.scss',
  changeDetection: ChangeDetectionStrategy.OnPush,
})
export class RegisterPage {
  private readonly fb = inject(FormBuilder);
  private readonly auth = inject(AuthService);
  private readonly router = inject(Router);
  private readonly destroyRef = inject(DestroyRef);

  protected readonly submitting = signal(false);
  protected readonly error = signal<string | null>(null);

  protected readonly form = this.fb.nonNullable.group(
    {
      username: [
        '',
        [
          Validators.required,
          Validators.minLength(USERNAME_MIN),
          Validators.maxLength(USERNAME_MAX),
        ],
      ],
      password: [
        '',
        [
          Validators.required,
          Validators.minLength(PASSWORD_MIN),
          Validators.maxLength(PASSWORD_MAX),
        ],
      ],
      confirmPassword: ['', [Validators.required]],
      avatar: ['MALE' as 'MALE' | 'FEMALE'],
    },
    { validators: passwordsMatch },
  );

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

    const { username, password, avatar } = this.form.getRawValue();
    const credentials: RegisterRequest = { username, password, avatar };

    this.auth
      .register(credentials)
      .pipe(takeUntilDestroyed(this.destroyRef))
      .subscribe({
        next: () => void this.router.navigateByUrl('/overworld'),
        error: (err: HttpErrorResponse) => {
          this.error.set(
            err.status === 409
              ? 'Ese nombre ya está tomado. Probá con otro.'
              : 'El camino se cortó por un momento. Probá de nuevo en unos segundos.',
          );
          this.submitting.set(false);
        },
      });
  }
}
