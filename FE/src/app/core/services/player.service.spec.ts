import { TestBed } from '@angular/core/testing';
import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { PlayerService } from './player.service';
import { API } from '../constants/api';

describe('PlayerService', () => {
  let service: PlayerService;
  let http: HttpTestingController;

  const stubPlayer = {
    id: 1,
    username: 'Ash',
    email: 'ash@pokemon.com',
    createdAt: '2024-01-01T00:00:00Z',
  };

  beforeEach(() => {
    TestBed.configureTestingModule({
      providers: [PlayerService, provideHttpClient(), provideHttpClientTesting()],
    });
    service = TestBed.inject(PlayerService);
    http = TestBed.inject(HttpTestingController);
  });

  afterEach(() => http.verify());

  // ── getAll ────────────────────────────────────────────────────────────────

  it('getAll() hace GET a /players', () => {
    service.getAll().subscribe();
    const req = http.expectOne(API.players.base);
    expect(req.request.method).toBe('GET');
    req.flush([stubPlayer]);
  });

  it('getAll() devuelve el array de players parseado por Zod', () => {
    let result: unknown[] | undefined;
    service.getAll().subscribe(r => (result = r));
    http.expectOne(API.players.base).flush([stubPlayer]);
    expect(result).toEqual([stubPlayer]);
  });

  it('getAll() lanza error si el servidor devuelve un player sin id', () => {
    const { id: _, ...withoutId } = stubPlayer;
    let error: unknown;
    service.getAll().subscribe({ error: e => (error = e) });
    http.expectOne(API.players.base).flush([withoutId]);
    expect(error).toBeDefined();
  });

  it('getAll() lanza error si el servidor devuelve un player sin username', () => {
    const { username: _, ...withoutUsername } = stubPlayer;
    let error: unknown;
    service.getAll().subscribe({ error: e => (error = e) });
    http.expectOne(API.players.base).flush([withoutUsername]);
    expect(error).toBeDefined();
  });

  // ── getById ───────────────────────────────────────────────────────────────

  it('getById() hace GET a /players/:id', () => {
    service.getById(1).subscribe();
    const req = http.expectOne(API.players.byId(1));
    expect(req.request.method).toBe('GET');
    req.flush(stubPlayer);
  });

  it('getById() devuelve el player parseado por Zod', () => {
    let result: unknown;
    service.getById(1).subscribe(r => (result = r));
    http.expectOne(API.players.byId(1)).flush(stubPlayer);
    expect((result as any).username).toBe('Ash');
  });

  it('getById() lanza error si la respuesta tiene id como string (tipo incorrecto)', () => {
    let error: unknown;
    service.getById(1).subscribe({ error: e => (error = e) });
    http.expectOne(API.players.byId(1)).flush({ ...stubPlayer, id: 'not-a-number' });
    expect(error).toBeDefined();
  });

  // ── create ────────────────────────────────────────────────────────────────

  it('create() hace POST a /players con el body de creación', () => {
    const request = { username: 'Misty', email: 'misty@pokemon.com' };
    service.create(request).subscribe();
    const req = http.expectOne(API.players.base);
    expect(req.request.method).toBe('POST');
    expect(req.request.body).toEqual(request);
    req.flush({ ...stubPlayer, username: 'Misty', email: 'misty@pokemon.com' });
  });

  // ── updateAvatar ──────────────────────────────────────────────────────────

  it('updateAvatar() hace PUT a /players/:id/avatar con el avatarUrl en el body', () => {
    service.updateAvatar(1, 'https://example.com/avatar.png').subscribe();
    const req = http.expectOne(`${API.players.byId(1)}/avatar`);
    expect(req.request.method).toBe('PUT');
    expect(req.request.body).toEqual({ avatarUrl: 'https://example.com/avatar.png' });
    req.flush(stubPlayer);
  });

  // ── getUnlockedCosmetics ──────────────────────────────────────────────────

  it('getUnlockedCosmetics() hace GET a /players/:id/cosmetics', () => {
    service.getUnlockedCosmetics(1).subscribe();
    const req = http.expectOne(API.players.cosmetics(1));
    expect(req.request.method).toBe('GET');
    req.flush(['skin-obsidian', 'border-gold']);
  });

  it('getUnlockedCosmetics() devuelve el array de keys de la respuesta', () => {
    let result: string[] | undefined;
    service.getUnlockedCosmetics(1).subscribe(r => (result = r));
    http.expectOne(API.players.cosmetics(1)).flush(['skin-obsidian']);
    expect(result).toEqual(['skin-obsidian']);
  });

  // ── unlockCosmetic ────────────────────────────────────────────────────────

  it('unlockCosmetic() hace POST con cosmeticKey y price como query params', () => {
    service.unlockCosmetic(1, 'skin-obsidian', 500).subscribe();
    const req = http.expectOne(r =>
      r.url.includes(API.players.unlockCosmetic(1)) &&
      r.url.includes('cosmeticKey=skin-obsidian') &&
      r.url.includes('price=500'),
    );
    expect(req.request.method).toBe('POST');
    req.flush(null);
  });

  it('unlockCosmetic() usa precio por defecto de 250 cuando no se especifica', () => {
    service.unlockCosmetic(1, 'border-gold').subscribe();
    const req = http.expectOne(r =>
      r.url.includes(API.players.unlockCosmetic(1)) &&
      r.url.includes('price=250'),
    );
    expect(req.request.method).toBe('POST');
    req.flush(null);
  });
});
