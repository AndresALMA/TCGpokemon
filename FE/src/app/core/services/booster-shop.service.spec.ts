import { TestBed } from '@angular/core/testing';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { provideHttpClient } from '@angular/common/http';
import { BoosterShopService, BoosterPackConfig } from './booster-shop.service';
import { ToastService } from './toast.service';
import { BackendCard } from './card.service';
import { PackOpenResponse } from '../../shared/models/pack.model';
import { API } from '../constants/api';

const STORAGE_KEYS = [
  'tcg_credits', 'tcg_owned_cards',
  'tcg_claimed_milestones', 'tcg_new_cards', 'tcg_starter_granted', 'shop_purchased_xp',
];

function clearStorage(): void {
  STORAGE_KEYS.forEach(k => localStorage.removeItem(k));
}

function makeCard(overrides: Partial<BackendCard> = {}): BackendCard {
  return {
    id: 'xy1-1',
    name: 'Charmander',
    supertype: 'Pokémon',
    rarity: 'Common',
    setName: 'XY',
    setCode: 'xy1',
    artist: 'Mitsuhiro Arita',
    imageUrl: 'https://example.com/xy1-1.png',
    certificationStatus: 'CERTIFIED',
    ...overrides,
  };
}

const standardPack: BoosterPackConfig = {
  id: 'xy-base',
  name: 'Sobre XY Base Set',
  setDescription: 'XY base set',
  setCode: 'xy1',
  cost: 500,
  isPremium: false,
  themeColor: '#ef4444',
  gradientFrom: 'from-red-600',
  gradientTo: 'to-red-950',
  packImage: '/img/sobre.png',
};

const premiumPack: BoosterPackConfig = {
  ...standardPack,
  id: 'obsidian-premium',
  name: 'Sobre Obsidian Holo',
  setCode: 'mixed',
  cost: 1200,
  isPremium: true,
};

/** Pool mínimo con 3 commons, 2 uncommons, 1 rare, 1 ultra-rare del mismo set. */
function makeCardPool(): BackendCard[] {
  return [
    makeCard({ id: 'xy1-1', rarity: 'Common' }),
    makeCard({ id: 'xy1-2', rarity: 'Common' }),
    makeCard({ id: 'xy1-3', rarity: 'Common' }),
    makeCard({ id: 'xy1-4', rarity: 'Uncommon' }),
    makeCard({ id: 'xy1-5', rarity: 'Uncommon' }),
    makeCard({ id: 'xy1-6', rarity: 'Rare' }),
    makeCard({ id: 'xy1-7', rarity: 'Ultra Rare' }),
  ];
}

function makePackOpenResponse(overrides: Partial<PackOpenResponse> = {}): PackOpenResponse {
  return {
    cards: [
      { id: 'xy1-1', name: 'Charmander', imageUrl: '/xy1-1.png', rarity: 'Common', quantity: 1, duplicateCredits: 0, isNew: true },
      { id: 'xy1-2', name: 'Squirtle',   imageUrl: '/xy1-2.png', rarity: 'Common', quantity: 1, duplicateCredits: 0, isNew: true },
      { id: 'xy1-3', name: 'Bulbasaur',  imageUrl: '/xy1-3.png', rarity: 'Common', quantity: 2, duplicateCredits: 0, isNew: false },
      { id: 'xy1-4', name: 'Caterpie',   imageUrl: '/xy1-4.png', rarity: 'Uncommon', quantity: 1, duplicateCredits: 0, isNew: true },
      { id: 'xy1-5', name: 'Pidgey',     imageUrl: '/xy1-5.png', rarity: 'Uncommon', quantity: 1, duplicateCredits: 0, isNew: true },
      { id: 'xy1-6', name: 'Charizard',  imageUrl: '/xy1-6.png', rarity: 'Rare Holo', quantity: 1, duplicateCredits: 0, isNew: true },
    ],
    inventory: { credits: 4500, items: {}, cards: { 'xy1-1': 1 } },
    ...overrides,
  };
}

describe('BoosterShopService', () => {
  let service: BoosterShopService;
  let toastSpy: jasmine.SpyObj<ToastService>;
  let httpMock: HttpTestingController;

  beforeEach(() => {
    clearStorage();
    localStorage.setItem('tcg_starter_granted', 'true'); // evita auto-grant en constructor
    toastSpy = jasmine.createSpyObj('ToastService', ['push']);
    TestBed.configureTestingModule({
      providers: [
        BoosterShopService,
        { provide: ToastService, useValue: toastSpy },
        provideHttpClient(),
        provideHttpClientTesting(),
      ],
    });
    service = TestBed.inject(BoosterShopService);
    httpMock = TestBed.inject(HttpTestingController);
  });

  afterEach(() => {
    httpMock.verify();
    clearStorage();
  });

  // ── estado inicial ────────────────────────────────────────────────────────

  it('arranca con 5000 créditos por defecto', () => {
    expect(service.credits()).toBe(5000);
  });

  it('arranca con colección vacía si no hay estado en localStorage', () => {
    expect(service.ownedCards()).toEqual({});
  });

  // ── spendCredits ──────────────────────────────────────────────────────────

  it('spendCredits(0) devuelve true sin modificar el saldo', () => {
    const result = service.spendCredits(0);
    expect(result).toBe(true);
    expect(service.credits()).toBe(5000);
  });

  it('spendCredits descuenta el monto correctamente cuando hay saldo suficiente', () => {
    const result = service.spendCredits(500);
    expect(result).toBe(true);
    expect(service.credits()).toBe(4500);
  });

  it('spendCredits devuelve false y no modifica el saldo cuando es insuficiente', () => {
    service.spendCredits(4999); // deja 1 crédito
    const result = service.spendCredits(500);
    expect(result).toBe(false);
    expect(service.credits()).toBe(1);
  });

  it('spendCredits muestra toast de error cuando el saldo es insuficiente', () => {
    service.spendCredits(99999);
    expect(toastSpy.push).toHaveBeenCalledWith(jasmine.stringContaining('suficientes'), 'error');
  });

  // ── earnCredits ───────────────────────────────────────────────────────────

  it('earnCredits suma el monto al saldo actual', () => {
    service.earnCredits(200);
    expect(service.credits()).toBe(5200);
  });

  it('earnCredits muestra toast de éxito con el monto ganado', () => {
    service.earnCredits(150);
    expect(toastSpy.push).toHaveBeenCalledWith(jasmine.stringContaining('150'), 'success');
  });

  // ── syncServerInventory ───────────────────────────────────────────────────

  it('syncServerInventory actualiza credits y ownedCards desde el servidor', () => {
    const inventory = {
      credits: 500,
      cards: { 'xy1-1': 2, 'xy1-2': 1 },
    } as any;
    service.syncServerInventory(inventory);
    expect(service.credits()).toBe(500);
    expect(service.ownedCards()).toEqual({ 'xy1-1': 2, 'xy1-2': 1 });
  });

  // ── resetState ────────────────────────────────────────────────────────────

  it('resetState restablece credits a 5000 y vacía la colección', () => {
    service.earnCredits(1000);
    service.resetState();
    expect(service.credits()).toBe(5000);
    expect(service.ownedCards()).toEqual({});
  });

  it('resetState elimina tcg_starter_granted para que el próximo init otorgue el starter', () => {
    service.resetState();
    expect(localStorage.getItem('tcg_starter_granted')).toBeNull();
  });

  // ── getSetProgress ────────────────────────────────────────────────────────

  it('getSetProgress devuelve { total:0, owned:0, percentage:0 } para pool vacío', () => {
    const result = service.getSetProgress(standardPack, []);
    expect(result).toEqual({ total: 0, owned: 0, percentage: 0 });
  });

  it('getSetProgress devuelve 0% cuando no se posee ninguna carta del set', () => {
    const result = service.getSetProgress(standardPack, makeCardPool());
    expect(result.owned).toBe(0);
    expect(result.percentage).toBe(0);
    expect(result.total).toBe(7);
  });

  it('getSetProgress devuelve 100% cuando se poseen todas las cartas del set', () => {
    const pool = makeCardPool();
    const owned: Record<string, number> = {};
    pool.forEach(c => (owned[c.id] = 1));
    service.syncServerInventory({ credits: 5000, cards: owned } as any);
    const result = service.getSetProgress(standardPack, pool);
    expect(result.percentage).toBe(100);
    expect(result.owned).toBe(pool.length);
  });

  it('getSetProgress calcula el porcentaje correcto para posesión parcial', () => {
    const pool = makeCardPool(); // 7 cartas
    service.syncServerInventory({ credits: 5000, cards: { 'xy1-1': 1 } } as any);
    const result = service.getSetProgress(standardPack, pool);
    expect(result.owned).toBe(1);
    expect(result.percentage).toBe(Math.round((1 / 7) * 100));
  });

  it('getSetProgress filtra por setCode y excluye cartas de otros sets', () => {
    const mixedPool = [
      ...makeCardPool(),
      makeCard({ id: 'bw10-1', rarity: 'Common', setCode: 'bw10' }),
    ];
    const result = service.getSetProgress(standardPack, mixedPool); // setCode='xy1'
    expect(result.total).toBe(7); // solo las xy1
  });

  // ── buyAndRollPack (server-authoritative) ─────────────────────────────────

  it('buyAndRollPack emite PackOpenResponse en un request POST a /packs/open', () => {
    const response = makePackOpenResponse();
    let emitted: PackOpenResponse | undefined;

    service.buyAndRollPack(standardPack, 1).subscribe(r => (emitted = r));

    const req = httpMock.expectOne(API.packs.open);
    expect(req.request.method).toBe('POST');
    expect(req.request.body).toEqual({ packId: 'xy-base', playerId: 1 });
    req.flush(response);

    expect(emitted).toEqual(response);
  });

  it('buyAndRollPack sincroniza el inventario del servidor tras abrir el sobre', () => {
    const response = makePackOpenResponse({ inventory: { credits: 4500, items: {}, cards: {} } });

    service.buyAndRollPack(standardPack, 1).subscribe();
    httpMock.expectOne(API.packs.open).flush(response);

    expect(service.credits()).toBe(4500);
  });

  it('buyAndRollPack agrega cartas nuevas al set newCardIds tras la respuesta del servidor', () => {
    const response = makePackOpenResponse();

    service.buyAndRollPack(standardPack, 1).subscribe();
    httpMock.expectOne(API.packs.open).flush(response);

    const newIds = service.newCardIds();
    // All 5 isNew:true cards should be in the set
    expect(newIds.has('xy1-1')).toBeTrue();
    expect(newIds.has('xy1-2')).toBeTrue();
    expect(newIds.has('xy1-4')).toBeTrue();
  });

  it('buyAndRollPack no agrega a newCardIds cartas que no son nuevas (isNew=false)', () => {
    const response = makePackOpenResponse();

    service.buyAndRollPack(standardPack, 1).subscribe();
    httpMock.expectOne(API.packs.open).flush(response);

    // xy1-3 has isNew:false
    expect(service.newCardIds().has('xy1-3')).toBeFalse();
  });

  it('buyAndRollPack envía el packId correcto al servidor para pack premium', () => {
    service.buyAndRollPack(premiumPack, 42).subscribe();

    const req = httpMock.expectOne(API.packs.open);
    expect(req.request.body.packId).toBe('obsidian-premium');
    expect(req.request.body.playerId).toBe(42);
    req.flush(makePackOpenResponse());
  });

  it('buyAndRollPack propaga el error del servidor al suscriptor', (done) => {
    service.buyAndRollPack(standardPack, 1).subscribe({
      error: (err) => {
        expect(err.status).toBe(400);
        done();
      }
    });

    httpMock.expectOne(API.packs.open).flush('Insufficient credits', { status: 400, statusText: 'Bad Request' });
  });

  it('buyAndRollPack propaga error 404 cuando el pack no existe en el catálogo', (done) => {
    service.buyAndRollPack(standardPack, 1).subscribe({
      error: (err) => {
        expect(err.status).toBe(404);
        done();
      }
    });

    httpMock.expectOne(API.packs.open).flush('Pack not found', { status: 404, statusText: 'Not Found' });
  });

  // ── claimMilestone ────────────────────────────────────────────────────────

  it('claimMilestone devuelve null si el hito ya fue reclamado', () => {
    service.claimMilestone('xy-base', 25, false); // primer reclamo
    const result = service.claimMilestone('xy-base', 25, false); // segundo intento
    expect(result).toBeNull();
  });

  it('claimMilestone muestra toast de error si el hito ya fue reclamado', () => {
    service.claimMilestone('xy-base', 25, false);
    toastSpy.push.calls.reset();
    service.claimMilestone('xy-base', 25, false);
    expect(toastSpy.push).toHaveBeenCalledWith(jasmine.stringContaining('reclamado'), 'error');
  });

  it('claimMilestone devuelve { credits } con un valor positivo al primer reclamo', () => {
    const result = service.claimMilestone('xy-base', 25, false);
    expect(result).not.toBeNull();
    expect(result!.credits).toBeGreaterThan(0);
  });

  it('claimMilestone actualiza la señal claimedMilestones con el hito reclamado', () => {
    service.claimMilestone('xy-base', 25, false);
    expect(service.claimedMilestones()['xy-base']).toContain(25);
  });

  it('claimMilestone hitos distintos de un mismo set se pueden reclamar independientemente', () => {
    service.claimMilestone('xy-base', 25, false);
    const result = service.claimMilestone('xy-base', 50, false);
    expect(result).not.toBeNull();
    expect(service.claimedMilestones()['xy-base']).toContain(25);
    expect(service.claimedMilestones()['xy-base']).toContain(50);
  });

  it('claimMilestone con isPremium=true otorga recompensas mayores que con isPremium=false', () => {
    spyOn(Math, 'random').and.returnValue(0); // fija al mínimo para comparar
    const normal = service.claimMilestone('set-a', 25, false)!;
    const premium = service.claimMilestone('set-b', 25, true)!;
    expect(premium.credits).toBe(normal.credits * 2);
  });

  // ── dismissNew ────────────────────────────────────────────────────────────

  it('dismissNew elimina la carta del set newCardIds', () => {
    const response = makePackOpenResponse();
    service.buyAndRollPack(standardPack, 1).subscribe();
    httpMock.expectOne(API.packs.open).flush(response);

    const [firstNew] = service.newCardIds();
    service.dismissNew(firstNew);
    expect(service.newCardIds().has(firstNew)).toBe(false);
  });

  it('dismissNew no lanza error si la carta no está en newCardIds', () => {
    expect(() => service.dismissNew('carta-inexistente')).not.toThrow();
  });
});
