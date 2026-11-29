import { TestBed } from '@angular/core/testing';
import { provideRouter, Router, UrlTree } from '@angular/router';
import { signal } from '@angular/core';
import { authGuard } from './auth.guard';
import { guestGuard } from './guest.guard';
import { SessionService } from '../services/session.service';
import type { Player } from '../../shared/models/player.model';

function makePlayer(): Player {
  return { id: 1, username: 'Ash', email: 'ash@pokemon.com', createdAt: '' };
}

function setupGuards(loggedIn: boolean) {
  const fakeSession = { currentPlayer: signal<Player | null>(loggedIn ? makePlayer() : null) };
  TestBed.configureTestingModule({
    providers: [
      provideRouter([]),
      { provide: SessionService, useValue: fakeSession },
    ],
  });
  return { router: TestBed.inject(Router) };
}

// ── authGuard ────────────────────────────────────────────────────────────────

describe('authGuard', () => {
  it('allows navigation when the user is logged in', () => {
    setupGuards(true);
    const result = TestBed.runInInjectionContext(() => authGuard({} as any, {} as any));
    expect(result).toBe(true);
  });

  it('redirects to /auth/login when the user is not logged in', () => {
    const { router } = setupGuards(false);
    const result = TestBed.runInInjectionContext(() => authGuard({} as any, {} as any));
    expect(result).toEqual(router.createUrlTree(['/auth/login']));
  });

  it('returns a UrlTree (not boolean) when redirecting', () => {
    setupGuards(false);
    const result = TestBed.runInInjectionContext(() => authGuard({} as any, {} as any));
    expect(result instanceof UrlTree).toBe(true);
  });
});

// ── guestGuard ───────────────────────────────────────────────────────────────

describe('guestGuard', () => {
  it('allows navigation when the user is NOT logged in', () => {
    setupGuards(false);
    const result = TestBed.runInInjectionContext(() => guestGuard({} as any, {} as any));
    expect(result).toBe(true);
  });

  it('redirects to /lobby when the user is already logged in', () => {
    const { router } = setupGuards(true);
    const result = TestBed.runInInjectionContext(() => guestGuard({} as any, {} as any));
    expect(result).toEqual(router.createUrlTree(['/lobby']));
  });

  it('returns a UrlTree (not boolean) when redirecting', () => {
    setupGuards(true);
    const result = TestBed.runInInjectionContext(() => guestGuard({} as any, {} as any));
    expect(result instanceof UrlTree).toBe(true);
  });
});
