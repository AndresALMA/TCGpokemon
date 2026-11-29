import { TestBed } from '@angular/core/testing';
import { CosmeticsService, CosmeticItem } from './cosmetics.service';
import { BoosterShopService } from './booster-shop.service';
import { ToastService } from './toast.service';

const STORAGE_KEY = 'tcg_cosmetics';

function makeItem(overrides: Partial<CosmeticItem> = {}): CosmeticItem {
  return {
    id: 'pet-test',
    name: 'Test Pet',
    collection: 'classic',
    price: 300,
    rarity: 'common',
    sprite: 'https://example.com/sprite.gif',
    ...overrides,
  };
}

describe('CosmeticsService', () => {
  let service: CosmeticsService;
  let shopSpy: jasmine.SpyObj<BoosterShopService>;
  let toastSpy: jasmine.SpyObj<ToastService>;

  beforeEach(() => {
    localStorage.removeItem(STORAGE_KEY);

    shopSpy = jasmine.createSpyObj('BoosterShopService', ['spendCredits'], {
      credits: jasmine.createSpy('credits').and.returnValue(5000),
    });
    toastSpy = jasmine.createSpyObj('ToastService', ['push']);

    TestBed.configureTestingModule({
      providers: [
        CosmeticsService,
        { provide: BoosterShopService, useValue: shopSpy },
        { provide: ToastService, useValue: toastSpy },
      ],
    });
    service = TestBed.inject(CosmeticsService);
  });

  afterEach(() => localStorage.removeItem(STORAGE_KEY));

  // ── isOwned ───────────────────────────────────────────────────────────────

  it('isOwned devuelve true para items con price === 0 (desbloqueados por defecto)', () => {
    const free = makeItem({ price: 0 });
    expect(service.isOwned(free)).toBe(true);
  });

  it('isOwned devuelve false para items de pago no comprados', () => {
    const paid = makeItem({ price: 300 });
    expect(service.isOwned(paid)).toBe(false);
  });

  it('isOwned devuelve true para un item después de ser otorgado', () => {
    const item = makeItem({ id: 'pet-meowth', price: 400 });
    shopSpy.spendCredits.and.returnValue(true);
    service.buy(item);
    expect(service.isOwned(item)).toBe(true);
  });

  // ── isEquipped ────────────────────────────────────────────────────────────

  it('isEquipped devuelve true para pet-pikachu por defecto', () => {
    const pikachu = service.catalog.find(c => c.id === 'pet-pikachu')!;
    expect(service.isEquipped(pikachu)).toBe(true);
  });

  it('isEquipped devuelve false para un item no equipado', () => {
    const eevee = service.catalog.find(c => c.id === 'pet-eevee')!;
    expect(service.isEquipped(eevee)).toBe(false);
  });

  // ── equippedPet computed ──────────────────────────────────────────────────

  it('equippedPet devuelve Pikachu como mascota inicial por defecto', () => {
    expect(service.equippedPet()?.id).toBe('pet-pikachu');
  });

  // ── buy ───────────────────────────────────────────────────────────────────

  it('buy devuelve true y otorga el item cuando hay saldo suficiente', () => {
    shopSpy.spendCredits.and.returnValue(true);
    const item = makeItem({ id: 'pet-meowth', price: 400 });
    const result = service.buy(item);
    expect(result).toBe(true);
    expect(service.isOwned(item)).toBe(true);
  });

  it('buy devuelve false y no otorga el item cuando no hay saldo', () => {
    shopSpy.spendCredits.and.returnValue(false);
    const item = makeItem({ id: 'pet-snorlax', price: 600 });
    const result = service.buy(item);
    expect(result).toBe(false);
    expect(service.isOwned(item)).toBe(false);
  });

  it('buy devuelve true sin gastar monedas si el item ya es poseído', () => {
    const free = makeItem({ price: 0 });
    const result = service.buy(free);
    expect(result).toBe(true);
    expect(shopSpy.spendCredits).not.toHaveBeenCalled();
  });

  it('buy muestra un toast de éxito al comprar', () => {
    shopSpy.spendCredits.and.returnValue(true);
    service.buy(makeItem({ id: 'pet-charmander' }));
    expect(toastSpy.push).toHaveBeenCalledWith(jasmine.stringContaining('Test Pet'), 'success');
  });

  // ── equip ─────────────────────────────────────────────────────────────────

  it('equip cambia la mascota equipada cuando el item es poseído', () => {
    shopSpy.spendCredits.and.returnValue(true);
    const eevee = service.catalog.find(c => c.id === 'pet-eevee')!;
    service.buy(eevee);
    service.equip(eevee);
    expect(service.equippedPet()?.id).toBe('pet-eevee');
  });

  it('equip no hace nada si el item no es poseído', () => {
    const snorlax = service.catalog.find(c => c.id === 'pet-snorlax')!;
    service.equip(snorlax);
    expect(service.equippedPet()?.id).toBe('pet-pikachu');
  });

  // ── openCosmeticPack ──────────────────────────────────────────────────────

  it('openCosmeticPack devuelve null cuando ya se poseen todas las mascotas comunes', () => {
    shopSpy.spendCredits.and.returnValue(true);
    const commons = service.catalog.filter(c => c.rarity === 'common');
    commons.forEach(c => service.buy(c));
    const result = service.openCosmeticPack();
    expect(result).toBeNull();
    expect(toastSpy.push).toHaveBeenCalledWith(jasmine.stringContaining('todas las mascotas'), 'info');
  });

  it('openCosmeticPack devuelve null si no hay saldo suficiente', () => {
    shopSpy.spendCredits.and.returnValue(false);
    const result = service.openCosmeticPack();
    expect(result).toBeNull();
  });

  it('openCosmeticPack devuelve una mascota común no poseída y la otorga', () => {
    shopSpy.spendCredits.and.returnValue(true);
    const result = service.openCosmeticPack();
    expect(result).not.toBeNull();
    expect(result?.rarity).toBe('common');
    expect(service.isOwned(result!)).toBe(true);
  });

  // ── persistencia en localStorage ──────────────────────────────────────────

  it('equip persiste la mascota equipada en localStorage', () => {
    shopSpy.spendCredits.and.returnValue(true);
    const eevee = service.catalog.find(c => c.id === 'pet-eevee')!;
    service.buy(eevee);
    service.equip(eevee);
    const stored = JSON.parse(localStorage.getItem(STORAGE_KEY)!);
    expect(stored.equippedPet).toBe('pet-eevee');
  });

  it('buy persiste el item comprado en localStorage', () => {
    shopSpy.spendCredits.and.returnValue(true);
    const item = makeItem({ id: 'pet-snorlax', price: 600 });
    service.buy(item);
    const stored = JSON.parse(localStorage.getItem(STORAGE_KEY)!);
    expect(stored.owned).toContain('pet-snorlax');
  });
});
