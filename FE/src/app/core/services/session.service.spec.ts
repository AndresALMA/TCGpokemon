import { TestBed, fakeAsync, tick } from '@angular/core/testing';
import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { SessionService } from './session.service';
import type { Player } from '../../shared/models/player.model';

const SESSION_KEY = 'pokemon_tcg_player';

function makePlayer(overrides: Partial<Player> = {}): Player {
  return {
    id: 1,
    username: 'Ash',
    email: 'ash@pokemon.com',
    createdAt: new Date().toISOString(),
    ...overrides,
  };
}

describe('SessionService', () => {
  let service: SessionService;
  let httpMock: HttpTestingController;

  beforeEach(() => {
    localStorage.removeItem(SESSION_KEY);

    TestBed.configureTestingModule({
      providers: [
        SessionService,
        provideHttpClient(),
        provideHttpClientTesting(),
      ],
    });
    service = TestBed.inject(SessionService);
    httpMock = TestBed.inject(HttpTestingController);
  });

  afterEach(() => {
    httpMock.verify();
    localStorage.removeItem(SESSION_KEY);
  });

  // ── initial state ─────────────────────────────────────────────────────────

  it('currentPlayer starts as null when localStorage is empty', () => {
    expect(service.currentPlayer()).toBeNull();
  });

  // ── setPlayer ─────────────────────────────────────────────────────────────

  it('setPlayer updates the currentPlayer signal', () => {
    const player = makePlayer();
    service.setPlayer(player);
    expect(service.currentPlayer()).toEqual(player);
  });

  it('setPlayer persists the player to localStorage', () => {
    const player = makePlayer({ username: 'Misty' });
    service.setPlayer(player);
    const stored = JSON.parse(localStorage.getItem(SESSION_KEY)!);
    expect(stored.username).toBe('Misty');
    expect(stored.id).toBe(1);
  });

  // ── clearPlayer ───────────────────────────────────────────────────────────

  it('clearPlayer sets currentPlayer to null', () => {
    service.setPlayer(makePlayer());
    service.clearPlayer();
    expect(service.currentPlayer()).toBeNull();
  });

  it('clearPlayer removes the entry from localStorage', () => {
    service.setPlayer(makePlayer());
    service.clearPlayer();
    expect(localStorage.getItem(SESSION_KEY)).toBeNull();
  });

  // ── resetInvalidSession ───────────────────────────────────────────────────

  it('resetInvalidSession clears the player and returns null', () => {
    service.setPlayer(makePlayer());
    const result = service.resetInvalidSession();
    expect(result).toBeNull();
    expect(service.currentPlayer()).toBeNull();
  });

  // ── validateSession ───────────────────────────────────────────────────────

  it('logout calls the backend and clears the stored player on success', fakeAsync(() => {
    service.setPlayer(makePlayer());
    let completed = false;

    service.logout().subscribe({ complete: () => { completed = true; } });
    const req = httpMock.expectOne(r => r.url.includes('/auth/logout'));
    expect(req.request.method).toBe('POST');
    req.flush(null);
    tick();

    expect(completed).toBe(true);
    expect(service.currentPlayer()).toBeNull();
    expect(localStorage.getItem(SESSION_KEY)).toBeNull();
  }));

  it('logout clears the stored player even when the backend request fails', fakeAsync(() => {
    service.setPlayer(makePlayer());
    let completed = false;

    service.logout().subscribe({ complete: () => { completed = true; } });
    const req = httpMock.expectOne(r => r.url.includes('/auth/logout'));
    req.flush('Server error', { status: 500, statusText: 'Server Error' });
    tick();

    expect(completed).toBe(true);
    expect(service.currentPlayer()).toBeNull();
    expect(localStorage.getItem(SESSION_KEY)).toBeNull();
  }));

  it('validateSession completes immediately without an HTTP call when no player is set', fakeAsync(() => {
    let completed = false;
    service.validateSession().subscribe({ complete: () => { completed = true; } });
    tick();
    expect(completed).toBe(true);
    httpMock.expectNone(() => true);
  }));

  it('validateSession GETs the player profile and updates currentPlayer', fakeAsync(() => {
    service.setPlayer(makePlayer());
    const updated = makePlayer({ username: 'AshUpdated', email: 'new@pokemon.com' });

    service.validateSession().subscribe();
    const req = httpMock.expectOne(r => r.url.includes('/players/1'));
    req.flush(updated);
    tick();

    expect(service.currentPlayer()?.username).toBe('AshUpdated');
  }));

  it('validateSession on API error calls resetInvalidSession and completes gracefully', fakeAsync(() => {
    service.setPlayer(makePlayer());
    let completed = false;

    service.validateSession().subscribe({ complete: () => { completed = true; } });
    const req = httpMock.expectOne(r => r.url.includes('/players/1'));
    req.flush('Unauthorized', { status: 401, statusText: 'Unauthorized' });
    tick();

    expect(completed).toBe(true);
    expect(service.currentPlayer()).toBeNull();
  }));

  it('validateSession uses the logged-in player id in the request URL', fakeAsync(() => {
    service.setPlayer(makePlayer({ id: 42 }));
    service.validateSession().subscribe();
    const req = httpMock.expectOne(r => r.url.includes('/players/42'));
    expect(req.request.method).toBe('GET');
    req.flush(makePlayer({ id: 42 }));
    tick();
  }));
});

// ── initialization from localStorage ─────────────────────────────────────────

describe('SessionService — init from localStorage', () => {
  afterEach(() => localStorage.removeItem(SESSION_KEY));

  it('restores a valid player from localStorage on service creation', () => {
    const player = makePlayer({ username: 'Brock', id: 7 });
    localStorage.setItem(SESSION_KEY, JSON.stringify(player));

    TestBed.configureTestingModule({
      providers: [SessionService, provideHttpClient(), provideHttpClientTesting()],
    });
    const svc = TestBed.inject(SessionService);

    expect(svc.currentPlayer()?.username).toBe('Brock');
    expect(svc.currentPlayer()?.id).toBe(7);
  });

  it('coerces stored id to number even if JSON serialized as string', () => {
    localStorage.setItem(SESSION_KEY, JSON.stringify({ ...makePlayer(), id: '5' }));

    TestBed.configureTestingModule({
      providers: [SessionService, provideHttpClient(), provideHttpClientTesting()],
    });
    const svc = TestBed.inject(SessionService);

    expect(typeof svc.currentPlayer()?.id).toBe('number');
    expect(svc.currentPlayer()?.id).toBe(5);
  });

  it('returns null when localStorage contains invalid JSON', () => {
    localStorage.setItem(SESSION_KEY, 'not-valid-json{{{');

    TestBed.configureTestingModule({
      providers: [SessionService, provideHttpClient(), provideHttpClientTesting()],
    });
    const svc = TestBed.inject(SessionService);

    expect(svc.currentPlayer()).toBeNull();
  });
});
