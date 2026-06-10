import { Routes } from '@angular/router';
import { PokedexPage } from './features/pokedex/pages/pokedex-page/pokedex-page';

export const routes: Routes = [
  {
    path: '',
    component: PokedexPage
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
    loadComponent: () =>
      import('./features/decks/pages/decks-page/decks-page').then(
        (m) => m.DecksPage,
      )
  },
  {
    path: 'decks/builder',
    loadComponent: () =>
      import('./features/decks/pages/deck-builder-page/deck-builder-page').then(
        (m) => m.DeckBuilderPage,
      )
  },
  {
    path: 'decks/builder/:id',
    loadComponent: () =>
      import('./features/decks/pages/deck-builder-page/deck-builder-page').then(
        (m) => m.DeckBuilderPage,
      )
  },
  {
    path: '**',
    redirectTo: ''
  }
];
