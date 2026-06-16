import { Routes } from '@angular/router';

import { authGuard } from './core/guards/auth.guard';
import { devOnlyGuard } from './core/guards/dev-only.guard';
import { overlayResolver } from './features/overworld/overworld-shell/overlay.resolver';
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
    // FD-04 (#228): shell del overworld con rutas hijas para overlays.
    // Las hijas existen para deep-link entrante; en uso normal el GameBridge
    // es la fuente de verdad y la URL no cambia al abrir/cerrar overlays.
    path: 'overworld',
    loadComponent: () =>
      import('./features/overworld/overworld-shell/overworld-shell').then(
        (m) => m.OverworldShell,
      ),
    children: [
      { path: '', children: [] },
      {
        path: 'pokedex',
        canActivate: [overlayResolver('pokedex')],
        children: [],
      },
      {
        path: 'deck-builder',
        canActivate: [overlayResolver('deck-builder')],
        children: [],
      },
      {
        path: 'matchmaking',
        canActivate: [overlayResolver('matchmaking')],
        children: [],
      },
    ],
  },
  {
    // Stub temporal del tablero hasta que aterrice MB-01 (Ventana B). El
    // handoff de FD-21 navega acá cuando una mesa pasa a SETUP; reemplazar
    // por el tablero real cuando esté.
    path: 'match/:id',
    canActivate: [authGuard],
    loadComponent: () =>
      import('./features/match/match-board-stub/match-board-stub').then(
        (m) => m.MatchBoardStub,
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
