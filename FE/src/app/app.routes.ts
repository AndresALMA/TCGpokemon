import { Routes } from '@angular/router';
import { PokedexPage } from './features/pokedex/pages/pokedex-page/pokedex-page';
import { SplashPage } from './features/splash/pages/splash-page/splash-page';
import { LobbyPage } from './features/lobby/pages/lobby-page/lobby-page';
import { GamePage } from './features/game/pages/game-page/game-page';
import { DeckBuilderPage } from './features/deck-builder/pages/deck-builder-page/deck-builder-page';
import { RankingPage } from './features/ranking/pages/ranking-page/ranking-page';
import { ShopPage } from './features/shop/pages/shop-page/shop-page';
import { AuthLayout } from './shared/layouts/auth-layout/auth-layout';
import { authGuard } from './core/guards/auth.guard';
import { guestGuard } from './core/guards/guest.guard';

/**
 * Definition of the application-wide routing map.
 * Binds page components (Pokedex, Game, Lobby, Deck Builder, Ranking) to specific path rules,
 * incorporating parametric routing for individual games and wildcard fallbacks to the landing page.
 */
export const routes: Routes = [
  { path: '', component: SplashPage },
  {
    path: 'auth',
    component: AuthLayout,
    canActivate: [guestGuard],
    children: [
      {
        path: 'login',
        loadComponent: () =>
          import('./features/auth/pages/auth-page/auth-page').then((m) => m.AuthPage),
      },
      { path: 'register', redirectTo: 'login', pathMatch: 'full' },
      { path: 'verify', redirectTo: 'login', pathMatch: 'full' },
      { path: '', redirectTo: 'login', pathMatch: 'full' },
    ],
  },
  { path: 'lobby', component: LobbyPage, canActivate: [authGuard] },
  {
    path: 'info/aprender',
    loadComponent: () =>
      import('./features/lobby/pages/aprender-page/aprender-page').then((m) => m.AprenderPage),
    canActivate: [authGuard],
  },
  {
    path: 'lobby/waiting/:gameId',
    loadComponent: () =>
      import('./features/lobby/pages/waiting-room-page/waiting-room-page').then(
        (m) => m.WaitingRoomPage,
      ),
    canActivate: [authGuard],
  },
  { path: 'game/:id', component: GamePage, canActivate: [authGuard] },
  {
    // Maqueta visual estática del tablero estilo Pokémon TCG Live (sin lógica de juego)
    path: 'board-preview',
    loadComponent: () =>
      import('./features/game/pages/board-preview/board-preview').then((m) => m.BoardPreviewPage),
  },
  {
    // Laboratorio visual de la "Arena premium" (sucesora de board-preview, sin lógica de juego)
    path: 'partida-test',
    loadComponent: () =>
      import('./features/game/pages/partida-test-page/partida-test-page').then(
        (m) => m.PartidaTestPage,
      ),
  },
  { path: 'pokedex', component: PokedexPage, canActivate: [authGuard] },
  { path: 'deck-builder/new', component: DeckBuilderPage, canActivate: [authGuard] },
  {
    path: 'deck-builder/customize/:id',
    loadComponent: () =>
      import('./features/deck-builder/pages/deck-customization-page/deck-customization-page').then(
        (m) => m.DeckCustomizationPage,
      ),
    canActivate: [authGuard],
  },
  {
    path: 'deck-builder/styles-legacy/:id',
    loadComponent: () =>
      import('./features/deck-builder/pages/deck-style-page/deck-style-page').then(
        (m) => m.DeckStylePage,
      ),
    canActivate: [authGuard],
  },
  { path: 'deck-builder', component: DeckBuilderPage, canActivate: [authGuard] },
  { path: 'deck-builder/:id', component: DeckBuilderPage, canActivate: [authGuard] },
  { path: 'ranking', component: RankingPage, canActivate: [authGuard] },
  {
    path: 'profile',
    loadComponent: () =>
      import('./features/profile/pages/profile-page/profile-page').then((m) => m.ProfilePage),
    canActivate: [authGuard],
  },
  {
    path: 'community',
    loadComponent: () =>
      import('./features/community/pages/community-page/community-page').then(
        (m) => m.CommunityPage,
      ),
    canActivate: [authGuard],
  },
  { path: 'shop', component: ShopPage, canActivate: [authGuard] },
  {
    path: 'battle-pass',
    loadComponent: () =>
      import('./features/battle-pass/pages/battle-pass-page/battle-pass-page').then(
        (m) => m.BattlePassPage,
      ),
    canActivate: [authGuard],
  },
  {
    path: 'error',
    loadComponent: () =>
      import('./features/server-error/pages/server-error-page/server-error-page').then(
        (m) => m.ServerErrorPage,
      ),
  },
  {
    path: '**',
    loadComponent: () =>
      import('./features/not-found/pages/not-found-page/not-found-page').then(
        (m) => m.NotFoundPage,
      ),
  },
];
