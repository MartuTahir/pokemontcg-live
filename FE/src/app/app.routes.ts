import { Routes } from '@angular/router';

import { authGuard } from './core/guards/auth.guard';
import { devOnlyGuard } from './core/guards/dev-only.guard';
import { PokedexPage } from './features/pokedex/pages/pokedex-page/pokedex-page';

export const routes: Routes = [
  {
    path: '',
    component: PokedexPage
  },
  {
    path: 'login',
    loadComponent: () =>
      import('./features/auth/pages/login-page/login-page').then(
        (m) => m.LoginPage,
      )
  },
  {
    path: 'register',
    loadComponent: () =>
      import('./features/auth/pages/register-page/register-page').then(
        (m) => m.RegisterPage,
      )
  },
  {
    path: 'cards',
    loadComponent: () =>
      import('./features/cards/pages/cards-page/cards-page').then(
        (m) => m.CardsPage,
      )
  },
  {
    path: 'decks',
    canActivate: [authGuard],
    loadComponent: () =>
      import('./features/decks/pages/decks-page/decks-page').then(
        (m) => m.DecksPage,
      )
  },
  {
    path: 'decks/builder',
    canActivate: [authGuard],
    loadComponent: () =>
      import('./features/decks/pages/deck-builder-page/deck-builder-page').then(
        (m) => m.DeckBuilderPage,
      )
  },
  {
    path: 'decks/builder/:id',
    canActivate: [authGuard],
    loadComponent: () =>
      import('./features/decks/pages/deck-builder-page/deck-builder-page').then(
        (m) => m.DeckBuilderPage,
      )
  },
  {
    path: 'lobby',
    canActivate: [authGuard],
    loadComponent: () =>
      import('./features/match/pages/lobby-page/lobby-page').then(
        (m) => m.LobbyPage,
      )
  },
  {
    path: 'match/:id/waiting',
    canActivate: [authGuard],
    loadComponent: () =>
      import('./features/match/pages/match-waiting-page/match-waiting-page').then(
        (m) => m.MatchWaitingPage,
      )
  },
  {
    // FD-01: foundational canvas route. The proper overworld shell + guards are
    // FD-04's responsibility; this just mounts the GameHost so the canvas is
    // visible at /overworld (issue #230 DoD).
    path: 'overworld',
    loadComponent: () =>
      import('./features/overworld/game-host/game-host').then(
        (m) => m.GameHost,
      )
  },
  {
    // FD-02: living documentation for the GBA design system. Dev-only —
    // devOnlyGuard redirects to '' in production builds.
    path: 'dev/ds',
    canMatch: [devOnlyGuard],
    loadComponent: () =>
      import(
        './features/dev/design-system-playground/design-system-playground'
      ).then((m) => m.DesignSystemPlayground)
  },
  {
    path: '**',
    redirectTo: ''
  }
];
