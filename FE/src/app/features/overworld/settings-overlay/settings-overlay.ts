import {
  ChangeDetectionStrategy,
  Component,
  HostListener,
  computed,
  inject,
  signal,
} from '@angular/core';
import { NonNullableFormBuilder, ReactiveFormsModule, Validators } from '@angular/forms';
import { Router } from '@angular/router';

import { AuthService } from '../../../core/services/auth.service';
import { GameBridge } from '../../../core/services/game-bridge';
import { SoundService } from '../../../core/services/sound.service';
import { UserService } from '../../../core/services/user.service';
import { GbaBox } from '../../../shared/ui-gba/gba-box/gba-box';
import { GbaButton } from '../../../shared/ui-gba/gba-button/gba-button';
import { ControlsPanel } from '../controls-panel/controls-panel';

export type SettingsSection = 'main' | 'sound' | 'controls' | 'account';
type SubmitState = 'idle' | 'loading' | 'success' | 'error409' | 'error';

interface MenuItem {
  id: SettingsSection;
  icon: string;
  label: string;
}

const NO_SPACES = Validators.pattern(/^\S+$/);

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
  imports: [GbaBox, GbaButton, ControlsPanel, ReactiveFormsModule],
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
  protected readonly expandedAccordion = signal<'username' | 'password' | null>(null);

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
  });

  protected get newUsernameCtrl() {
    return this.usernameForm.controls.newUsername;
  }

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

  protected toggleAccordion(panel: 'username' | 'password'): void {
    this.expandedAccordion.update((current) => (current === panel ? null : panel));
    this.submitState.set('idle');
    this.usernameForm.reset();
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

  protected submitUsername(): void {
    if (this.usernameForm.invalid || this.submitState() === 'loading') return;

    this.submitState.set('loading');
    const newUsername = this.newUsernameCtrl.value;

    this.userService.changeUsername(newUsername).subscribe({
      next: (res) => {
        this.auth.updateUsername(res.username);
        this.submitState.set('success');
        this.usernameForm.reset();
      },
      error: (err) => {
        this.submitState.set(err?.status === 409 ? 'error409' : 'error');
      },
    });
  }

  protected close(): void {
    this.bridge.closeSettings();
  }

  protected toggleSound(): void {
    this.sound.toggle();
  }

  protected logout(): void {
    this.bridge.closeSettings();
    this.auth.logout();
    void this.router.navigateByUrl('/login');
  }
}
