import {
  ChangeDetectionStrategy,
  Component,
  HostListener,
  computed,
  inject,
  signal,
} from '@angular/core';
import { AbstractControl, NonNullableFormBuilder, ReactiveFormsModule, ValidatorFn, Validators } from '@angular/forms';
import { Router } from '@angular/router';

import { AuthService } from '../../../core/services/auth.service';
import { GameBridge } from '../../../core/services/game-bridge';
import { SoundService } from '../../../core/services/sound.service';
import { UserService } from '../../../core/services/user.service';
import { GbaBox } from '../../../shared/ui-gba/gba-box/gba-box';
import { GbaButton } from '../../../shared/ui-gba/gba-button/gba-button';
import { GbaConfirm } from '../../../shared/ui-gba/gba-confirm/gba-confirm';
import { ControlsPanel } from '../controls-panel/controls-panel';

export type SettingsSection = 'main' | 'sound' | 'controls' | 'account';
type SubmitState = 'idle' | 'loading' | 'success' | 'error400' | 'error409' | 'error';
type PasswordSubmitState = 'idle' | 'loading' | 'success' | 'error401' | 'error';
type AvatarSubmitState = 'idle' | 'loading' | 'success' | 'error400' | 'error';

interface MenuItem {
  id: SettingsSection;
  icon: string;
  label: string;
}

const NO_SPACES = Validators.pattern(/^\S+$/);

const passwordsMatchValidator: ValidatorFn = (group: AbstractControl) => {
  const newPwd = group.get('newPassword')?.value as string;
  const confirm = group.get('confirmPassword')?.value as string;
  return newPwd === confirm ? null : { passwordsMismatch: true };
};

/**
 * In-game settings menu (the "ruedita") for the overworld.
 *
 * Shows a main menu with 3 navigable options (GBA cursor ▶), each opening
 * its own sub-section with a back button. ESC is owned solely by the shell;
 * the backdrop click and × close the overlay from any section.
 * Keyboard: ↑ ↓ to move cursor, Enter to select (main view only).
 */
@Component({
  selector: 'app-settings-overlay',
  imports: [GbaBox, GbaButton, GbaConfirm, ControlsPanel, ReactiveFormsModule],
  templateUrl: './settings-overlay.html',
  styleUrl: './settings-overlay.scss',
  changeDetection: ChangeDetectionStrategy.OnPush,
})
export class SettingsOverlay {
  private readonly bridge = inject(GameBridge);
  protected readonly auth = inject(AuthService);
  private readonly router = inject(Router);
  private readonly userService = inject(UserService);
  private readonly fb = inject(NonNullableFormBuilder);
  protected readonly sound = inject(SoundService);

  protected readonly activeSection = signal<SettingsSection>('main');
  protected readonly selectedIndex = signal(0);
  protected readonly submitState = signal<SubmitState>('idle');
  protected readonly passwordSubmitState = signal<PasswordSubmitState>('idle');
  protected readonly avatarSubmitState = signal<AvatarSubmitState>('idle');
  protected readonly passwordConfirmPending = signal(false);
  protected readonly usernameConfirmPending = signal(false);
  protected readonly avatarConfirmPending = signal(false);
  protected readonly expandedAccordion = signal<'username' | 'password' | 'avatar' | null>(null);

  protected readonly showUsernamePassword = signal(false);
  protected readonly showCurrentPassword = signal(false);
  protected readonly showNewPassword = signal(false);
  protected readonly showConfirmPassword = signal(false);
  protected readonly showAvatarPassword = signal(false);

  protected toggleUsernamePassword(): void { this.showUsernamePassword.update((v) => !v); }
  protected toggleCurrentPassword(): void { this.showCurrentPassword.update((v) => !v); }
  protected toggleNewPassword(): void { this.showNewPassword.update((v) => !v); }
  protected toggleConfirmPassword(): void { this.showConfirmPassword.update((v) => !v); }
  protected toggleAvatarPassword(): void { this.showAvatarPassword.update((v) => !v); }

  protected readonly menuItems: MenuItem[] = [
    { id: 'sound', icon: '♪', label: 'Sonido' },
    { id: 'controls', icon: '✦', label: 'Controles' },
    { id: 'account', icon: '★', label: 'Cuenta' },
  ];

  protected readonly sectionTitle = computed(() => {
    const section = this.activeSection();
    return this.menuItems.find((m) => m.id === section)?.label ?? 'Opciones';
  });

  protected readonly usernameForm = this.fb.group({
    newUsername: [
      '',
      [Validators.required, Validators.minLength(3), Validators.maxLength(20), NO_SPACES],
    ],
    currentPassword: ['', Validators.required],
  });

  protected get newUsernameCtrl() {
    return this.usernameForm.controls.newUsername;
  }

  protected get usernamePasswordCtrl() {
    return this.usernameForm.controls.currentPassword;
  }

  protected readonly passwordForm = this.fb.group(
    {
      currentPassword: ['', Validators.required],
      newPassword: ['', [Validators.required, Validators.minLength(8), NO_SPACES]],
      confirmPassword: ['', Validators.required],
    },
    { validators: passwordsMatchValidator },
  );

  protected get currentPasswordCtrl() { return this.passwordForm.controls.currentPassword; }
  protected get newPasswordCtrl() { return this.passwordForm.controls.newPassword; }
  protected get confirmPasswordCtrl() { return this.passwordForm.controls.confirmPassword; }

  protected readonly avatarForm = this.fb.group({
    avatar: [this.auth.avatar() as 'MALE' | 'FEMALE'],
    currentPassword: ['', Validators.required],
  });

  protected get avatarCtrl() { return this.avatarForm.controls.avatar; }
  protected get avatarPasswordCtrl() { return this.avatarForm.controls.currentPassword; }

  @HostListener('keydown', ['$event'])
  protected onKeydown(e: KeyboardEvent): void {
    if (this.activeSection() !== 'main') return;

    if (e.key === 'ArrowUp') {
      e.preventDefault();
      this.selectedIndex.update((i) => (i - 1 + this.menuItems.length) % this.menuItems.length);
    } else if (e.key === 'ArrowDown') {
      e.preventDefault();
      this.selectedIndex.update((i) => (i + 1) % this.menuItems.length);
    } else if (e.key === 'Enter') {
      e.preventDefault();
      this.navigateTo(this.menuItems[this.selectedIndex()].id);
    }
  }

  protected toggleAccordion(panel: 'username' | 'password' | 'avatar'): void {
    this.expandedAccordion.update((current) => (current === panel ? null : panel));
    this.submitState.set('idle');
    this.passwordSubmitState.set('idle');
    this.avatarSubmitState.set('idle');
    this.passwordConfirmPending.set(false);
    this.usernameConfirmPending.set(false);
    this.avatarConfirmPending.set(false);
    this.usernameForm.reset();
    this.passwordForm.reset();
    this.avatarForm.reset({ avatar: this.auth.avatar() });
    this.showUsernamePassword.set(false);
    this.showCurrentPassword.set(false);
    this.showNewPassword.set(false);
    this.showConfirmPassword.set(false);
    this.showAvatarPassword.set(false);
  }

  protected navigateTo(section: SettingsSection): void {
    this.activeSection.set(section);
    this.submitState.set('idle');
    this.expandedAccordion.set(null);
    this.usernameForm.reset();
  }

  protected selectAndNavigate(index: number, section: SettingsSection): void {
    this.selectedIndex.set(index);
    this.navigateTo(section);
  }

  protected goBack(): void {
    this.activeSection.set('main');
    this.submitState.set('idle');
    this.expandedAccordion.set(null);
    this.usernameForm.reset();
  }

  protected submitPassword(): void {
    if (this.passwordForm.invalid || this.passwordSubmitState() === 'loading') return;
    this.passwordConfirmPending.set(true);
  }

  protected cancelPasswordChange(): void {
    this.passwordConfirmPending.set(false);
  }

  protected confirmPasswordChange(): void {
    if (this.passwordForm.invalid || this.passwordSubmitState() === 'loading') return;

    this.passwordSubmitState.set('loading');
    const { currentPassword, newPassword } = this.passwordForm.getRawValue();

    this.userService.changePassword(currentPassword, newPassword).subscribe({
      next: () => {
        this.passwordConfirmPending.set(false);
        this.passwordSubmitState.set('success');
        this.passwordForm.reset();
        this.showCurrentPassword.set(false);
        this.showNewPassword.set(false);
        this.showConfirmPassword.set(false);
      },
      error: (err) => {
        this.passwordConfirmPending.set(false);
        this.passwordSubmitState.set(err?.status === 401 ? 'error401' : 'error');
      },
    });
  }

  protected submitUsername(): void {
    if (this.usernameForm.invalid || this.submitState() === 'loading') return;
    this.usernameConfirmPending.set(true);
  }

  protected cancelUsernameChange(): void {
    this.usernameConfirmPending.set(false);
  }

  protected confirmUsernameChange(): void {
    if (this.usernameForm.invalid || this.submitState() === 'loading') return;

    this.submitState.set('loading');
    const { newUsername, currentPassword } = this.usernameForm.getRawValue();

    this.userService.changeUsername(newUsername, currentPassword).subscribe({
      next: (res) => {
        this.auth.updateUsername(res.username);
        this.usernameConfirmPending.set(false);
        this.submitState.set('success');
        this.usernameForm.reset();
        this.showUsernamePassword.set(false);
      },
      error: (err) => {
        this.usernameConfirmPending.set(false);
        if (err?.status === 409) {
          this.submitState.set('error409');
        } else if (err?.status === 400) {
          this.submitState.set('error400');
        } else {
          this.submitState.set('error');
        }
      },
    });
  }

  protected submitAvatar(): void {
    if (this.avatarForm.invalid || this.avatarSubmitState() === 'loading') return;
    this.avatarConfirmPending.set(true);
  }

  protected cancelAvatarChange(): void {
    this.avatarConfirmPending.set(false);
  }

  protected confirmAvatarChange(): void {
    if (this.avatarForm.invalid || this.avatarSubmitState() === 'loading') return;

    this.avatarSubmitState.set('loading');
    const { avatar, currentPassword } = this.avatarForm.getRawValue();

    this.userService.changeAvatar(avatar, currentPassword).subscribe({
      next: (res) => {
        this.auth.updateAvatar(res.avatar ?? avatar);
        this.avatarConfirmPending.set(false);
        this.avatarSubmitState.set('success');
        this.avatarForm.reset({ avatar: res.avatar ?? avatar });
        this.showAvatarPassword.set(false);
      },
      error: (err) => {
        this.avatarConfirmPending.set(false);
        this.avatarSubmitState.set(err?.status === 400 ? 'error400' : 'error');
      },
    });
  }

  protected close(): void {
    this.bridge.closeSettings();
  }

  protected toggleSound(): void {
    this.sound.toggle();
  }

  protected onVolumeChange(event: Event): void {
    const value = parseFloat((event.target as HTMLInputElement).value);
    this.sound.setVolume(value);
  }

  protected volumePercent(): number {
    return Math.round(this.sound.volume() * 100);
  }

  protected logout(): void {
    this.bridge.closeSettings();
    this.auth.logout();
    void this.router.navigateByUrl('/login');
  }
}
