import { ChangeDetectionStrategy, Component, inject } from '@angular/core';
import { Router } from '@angular/router';

import { AuthService } from '../../../core/services/auth.service';
import { GameBridge } from '../../../core/services/game-bridge';
import { SoundService } from '../../../core/services/sound.service';
import { GbaBox } from '../../../shared/ui-gba/gba-box/gba-box';
import { GbaButton } from '../../../shared/ui-gba/gba-button/gba-button';
import { ControlsPanel } from '../controls-panel/controls-panel';

/**
 * In-game settings menu (the "ruedita") for the overworld.
 *
 * Opened from the gear button or by pressing ESC on a clear screen (the shell
 * routes that through {@link GameBridge.openSettings}). Holds the keyboard
 * cheat-sheet, the sound on/off switch and the logout action — the things the
 * removed top navbar used to cover.
 *
 * It deliberately does NOT use {@link GbaModal}: that component closes itself on
 * ESC, which would fight the shell's own ESC handling (close vs. re-open). Here
 * ESC is owned solely by the shell; the backdrop click and × just close.
 */
@Component({
  selector: 'app-settings-overlay',
  imports: [GbaBox, GbaButton, ControlsPanel],
  templateUrl: './settings-overlay.html',
  styleUrl: './settings-overlay.scss',
  changeDetection: ChangeDetectionStrategy.OnPush,
})
export class SettingsOverlay {
  private readonly bridge = inject(GameBridge);
  private readonly auth = inject(AuthService);
  private readonly router = inject(Router);
  protected readonly sound = inject(SoundService);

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
