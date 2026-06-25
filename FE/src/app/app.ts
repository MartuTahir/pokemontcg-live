import { ChangeDetectionStrategy, Component, inject } from '@angular/core';
import { toSignal } from '@angular/core/rxjs-interop';
import { NavigationEnd, Router, RouterOutlet } from '@angular/router';
import { filter, map } from 'rxjs';

import { AppHeader } from './shared/components/app-header/app-header';
import { GbaToast } from './shared/ui-gba/gba-toast/gba-toast';

@Component({
  selector: 'app-root',
  imports: [RouterOutlet, AppHeader, GbaToast],
  templateUrl: './app.html',
  styleUrl: './app.scss',
  changeDetection: ChangeDetectionStrategy.OnPush,
})
export class App {
  private readonly router = inject(Router);

  /**
   * Routes that render without the top navbar: the auth screens (clean entry)
   * and the immersive overworld (its settings/logout live in the gear menu).
   * Login/register send the player straight into the game on success.
   */
  private static readonly NAVLESS = ['/login', '/register', '/overworld'];

  protected readonly showHeader = toSignal(
    this.router.events.pipe(
      filter((e): e is NavigationEnd => e instanceof NavigationEnd),
      map((e) => App.showsHeaderFor(e.urlAfterRedirects)),
    ),
    { initialValue: App.showsHeaderFor(this.router.url) },
  );

  private static showsHeaderFor(url: string): boolean {
    return !App.NAVLESS.some((path) => url === path || url.startsWith(`${path}/`));
  }
}
