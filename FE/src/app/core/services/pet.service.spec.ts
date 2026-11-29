import { TestBed } from '@angular/core/testing';
import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { PetService } from './pet.service';
import { API } from '../constants/api';
import { PetCatalog, PlayerPet } from '../../shared/models/pet.model';

describe('PetService', () => {
  let service: PetService;
  let http: HttpTestingController;

  const stubCatalogItem: PetCatalog = {
    id: 1,
    pokemonName: 'Pikachu',
    pokemonNumber: 25,
    rarity: 'COMMON',
    glbAssetPath: '/assets/ptcgl/pets/pikachu.glb',
    thumbnailUrl: '/assets/ptcgl/pets/pikachu.png',
    price: 0,
  };

  const stubPlayerPet: PlayerPet = {
    playerPetId: 10,
    catalogId: 1,
    pokemonName: 'Pikachu',
    pokemonNumber: 25,
    rarity: 'COMMON',
    glbAssetPath: '/assets/ptcgl/pets/pikachu.glb',
    thumbnailUrl: null,
    acquiredAt: '2024-06-01T00:00:00Z',
    activePet: true,
  };

  beforeEach(() => {
    TestBed.configureTestingModule({
      providers: [PetService, provideHttpClient(), provideHttpClientTesting()],
    });
    service = TestBed.inject(PetService);
    http = TestBed.inject(HttpTestingController);
  });

  afterEach(() => http.verify());

  // ── getCatalog ────────────────────────────────────────────────────────────

  it('getCatalog() hace GET al endpoint del catálogo', () => {
    service.getCatalog().subscribe();
    const req = http.expectOne(API.pets.catalog);
    expect(req.request.method).toBe('GET');
    req.flush([stubCatalogItem]);
  });

  it('getCatalog() devuelve el array de mascotas del catálogo', () => {
    let result: PetCatalog[] | undefined;
    service.getCatalog().subscribe(r => (result = r));
    http.expectOne(API.pets.catalog).flush([stubCatalogItem]);
    expect(result?.[0].pokemonName).toBe('Pikachu');
    expect(result?.[0].rarity).toBe('COMMON');
  });

  // ── getPlayerPets ─────────────────────────────────────────────────────────

  it('getPlayerPets() hace GET a /players/:id/pets', () => {
    service.getPlayerPets(42).subscribe();
    const req = http.expectOne(API.pets.byPlayer(42));
    expect(req.request.method).toBe('GET');
    req.flush([stubPlayerPet]);
  });

  it('getPlayerPets() devuelve las mascotas del jugador', () => {
    let result: PlayerPet[] | undefined;
    service.getPlayerPets(42).subscribe(r => (result = r));
    http.expectOne(API.pets.byPlayer(42)).flush([stubPlayerPet]);
    expect(result?.[0].playerPetId).toBe(10);
    expect(result?.[0].activePet).toBe(true);
  });

  // ── getActivePet ──────────────────────────────────────────────────────────

  it('getActivePet() hace GET a /players/:id/pets/active', () => {
    service.getActivePet(42).subscribe();
    const req = http.expectOne(API.pets.active(42));
    expect(req.request.method).toBe('GET');
    req.flush(stubPlayerPet);
  });

  it('getActivePet() devuelve null cuando el jugador no tiene mascota activa', () => {
    let result: PlayerPet | null | undefined;
    service.getActivePet(42).subscribe(r => (result = r));
    http.expectOne(API.pets.active(42)).flush(null);
    expect(result).toBeNull();
  });

  // ── setActivePet ──────────────────────────────────────────────────────────

  it('setActivePet() hace PATCH con playerPetId como query param', () => {
    service.setActivePet(42, 10).subscribe();
    const req = http.expectOne(r =>
      r.url.includes(API.pets.setActive(42)) && r.url.includes('playerPetId=10'),
    );
    expect(req.request.method).toBe('PATCH');
    req.flush(stubPlayerPet);
  });

  it('setActivePet() devuelve el PlayerPet actualizado', () => {
    let result: PlayerPet | undefined;
    service.setActivePet(42, 10).subscribe(r => (result = r));
    http.expectOne(r => r.url.includes('playerPetId=10')).flush(stubPlayerPet);
    expect(result?.playerPetId).toBe(10);
  });

  // ── deactivatePet ─────────────────────────────────────────────────────────

  it('deactivatePet() hace DELETE a /players/:id/pets/active', () => {
    service.deactivatePet(42).subscribe();
    const req = http.expectOne(API.pets.active(42));
    expect(req.request.method).toBe('DELETE');
    req.flush(null);
  });

  // ── purchasePet ───────────────────────────────────────────────────────────

  it('purchasePet() hace POST con petCatalogId como query param', () => {
    service.purchasePet(42, 1).subscribe();
    const req = http.expectOne(r =>
      r.url.includes(API.pets.purchase(42)) && r.url.includes('petCatalogId=1'),
    );
    expect(req.request.method).toBe('POST');
    req.flush({ pet: stubPlayerPet, credits: 4500 });
  });

  it('purchasePet() devuelve el resultado con la mascota y el saldo restante', () => {
    let result: { pet: PlayerPet; credits: number } | undefined;
    service.purchasePet(42, 1).subscribe(r => (result = r));
    http.expectOne(r => r.url.includes('petCatalogId=1')).flush({ pet: stubPlayerPet, credits: 4500 });
    expect(result?.pet.pokemonName).toBe('Pikachu');
    expect(result?.credits).toBe(4500);
  });

  // ── redeemCode ────────────────────────────────────────────────────────────

  it('redeemCode() hace POST al endpoint de canje con el code en el body', () => {
    service.redeemCode(42, 'PROMO-2024').subscribe();
    const req = http.expectOne(API.pets.redeem(42));
    expect(req.request.method).toBe('POST');
    expect(req.request.body).toEqual({ code: 'PROMO-2024' });
    req.flush(stubPlayerPet);
  });

  it('redeemCode() devuelve el PlayerPet canjeado', () => {
    let result: PlayerPet | undefined;
    service.redeemCode(42, 'PROMO-2024').subscribe(r => (result = r));
    http.expectOne(API.pets.redeem(42)).flush(stubPlayerPet);
    expect(result?.pokemonName).toBe('Pikachu');
  });

  // ── getCredits ──────────────────────────────────────────────────────────────

  it('getCredits() hace GET a /players/:id/credits', () => {
    service.getCredits(42).subscribe();
    const req = http.expectOne(API.pets.credits(42));
    expect(req.request.method).toBe('GET');
    req.flush({ credits: 4500 });
  });

  it('getCredits() devuelve el saldo de créditos del jugador', () => {
    let result: { credits: number } | undefined;
    service.getCredits(42).subscribe(r => (result = r));
    http.expectOne(API.pets.credits(42)).flush({ credits: 4500 });
    expect(result?.credits).toBe(4500);
  });

  // ── getAchievements ───────────────────────────────────────────────────────

  it('getAchievements() hace GET a /players/:id/achievements', () => {
    service.getAchievements(42).subscribe();
    const req = http.expectOne(API.pets.achievements(42));
    expect(req.request.method).toBe('GET');
    req.flush([]);
  });

  it('getAchievements() devuelve los logros del jugador', () => {
    const stubAchievement = {
      code: 'FIRST_WIN',
      name: 'Primera victoria',
      description: 'Ganaste tu primera partida.',
      coinsReward: 100,
      earnedAt: '2024-06-01T00:00:00Z',
    };
    let result: typeof stubAchievement[] | undefined;
    service.getAchievements(42).subscribe(r => (result = r as any));
    http.expectOne(API.pets.achievements(42)).flush([stubAchievement]);
    expect(result?.[0].code).toBe('FIRST_WIN');
    expect(result?.[0].coinsReward).toBe(100);
  });
});
