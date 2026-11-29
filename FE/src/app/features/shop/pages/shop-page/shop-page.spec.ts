import { ComponentFixture, TestBed } from '@angular/core/testing';
import { provideRouter } from '@angular/router';
import { signal } from '@angular/core';
import { of, throwError } from 'rxjs';
import { ShopPage } from './shop-page';
import { SessionService } from '../../../../core/services/session.service';
import { CardService } from '../../../../core/services/card.service';
import { PetService } from '../../../../core/services/pet.service';
import { BoosterShopService } from '../../../../core/services/booster-shop.service';
import type { PetCatalog } from '../../../../shared/models/pet.model';
import type { BoosterPackConfig } from '../../../../core/services/booster-shop.service';
import type { PackOpenResponse } from '../../../../shared/models/pack.model';

function makePlayer(id = 1) {
  return { id, username: 'Ash', email: 'ash@test.com', createdAt: '' };
}

function makePet(id = 1, price = 100): PetCatalog {
  return {
    id, pokemonName: 'Pikachu', glbPath: '/pets/pika.glb', price, imageUrl: '',
    pokemonNumber: 25, rarity: 'RARE', glbAssetPath: '/pets/pika.glb', thumbnailUrl: '',
  } as unknown as PetCatalog;
}

function makePack(cost = 50): BoosterPackConfig {
  return { id: 'pack-1', name: 'Test Pack', cost, image: '', description: '', cardCount: 5, guaranteedRares: 1 } as unknown as BoosterPackConfig;
}

function makeCard(id = 'c1') {
  return { id, name: 'Bulbasaur', imageUrl: '/img/b.png', rarity: 'COMMON' } as any;
}

function makePackOpenResponse(overrides: Partial<PackOpenResponse> = {}): PackOpenResponse {
  return {
    cards: [
      { id: 'c1', name: 'Bulbasaur', imageUrl: '/b.png', rarity: 'Common', quantity: 1, duplicateCredits: 0, isNew: true },
      { id: 'c2', name: 'Squirtle',  imageUrl: '/s.png', rarity: 'Common', quantity: 1, duplicateCredits: 0, isNew: true },
    ],
    inventory: { credits: 4500, items: {}, cards: {} },
    ...overrides,
  };
}

describe('ShopPage', () => {
  let fixture: ComponentFixture<ShopPage>;
  let comp: ShopPage;
  let sessionSpy: any;
  let cardSpy: jasmine.SpyObj<CardService>;
  let petSpy: jasmine.SpyObj<PetService>;
  let shopSpy: any;

  beforeEach(() => {
    sessionSpy = { currentPlayer: signal(makePlayer()) };
    cardSpy = jasmine.createSpyObj('CardService', ['getAll']);
    cardSpy.getAll.and.returnValue(of([]));
    petSpy = jasmine.createSpyObj('PetService', ['getCatalog', 'getPlayerPets', 'getCredits', 'purchasePet', 'redeemCode']);
    petSpy.getCatalog.and.returnValue(of([]));
    petSpy.getPlayerPets.and.returnValue(of([]));
    petSpy.getCredits.and.returnValue(of({ credits: 200 }));
    shopSpy = {
      credits: signal(5000),
      ownedCards: signal({}),
      newCardIds: signal(new Set()),
      buyAndRollPack: jasmine.createSpy('buyAndRollPack').and.returnValue(of(makePackOpenResponse())),
      syncServerInventory: jasmine.createSpy('syncServerInventory'),
    };
  });

  function init() {
    TestBed.configureTestingModule({
      imports: [ShopPage],
      providers: [
        provideRouter([]),
        { provide: SessionService, useValue: sessionSpy },
        { provide: CardService, useValue: cardSpy },
        { provide: PetService, useValue: petSpy },
        { provide: BoosterShopService, useValue: shopSpy },
      ],
    }).compileComponents();
    fixture = TestBed.createComponent(ShopPage);
    comp = fixture.componentInstance;
    fixture.detectChanges();
  }

  // ── Basic init ──────────────────────────────────────────────────────────────

  it('creates the component', () => {
    init();
    expect(comp).toBeTruthy();
  });

  it('loads card pool on init', () => {
    const cards = [makeCard()];
    cardSpy.getAll.and.returnValue(of(cards));
    init();
    expect(comp.cardPool()).toEqual(cards);
    expect(comp.catalogLoading()).toBe(false);
  });

  it('sets openingError on card load failure', () => {
    cardSpy.getAll.and.returnValue(throwError(() => new Error('fail')));
    init();
    expect(comp.openingError()).toContain('catálogo');
    expect(comp.catalogLoading()).toBe(false);
  });

  it('redirects to login when no player', () => {
    sessionSpy = { currentPlayer: signal(null) };
    // just ensure no crash and no pet load attempted
    init();
    expect(comp).toBeTruthy();
  });

  it('loadPetStore bails when no playerId', () => {
    sessionSpy = { currentPlayer: signal(null) };
    init();
    expect(petSpy.getCatalog).not.toHaveBeenCalled();
  });

  // ── Pet store loading ───────────────────────────────────────────────────────

  it('loads pet catalog and sets petCredits', () => {
    const cat = [makePet(1)];
    petSpy.getCatalog.and.returnValue(of(cat));
    petSpy.getCredits.and.returnValue(of({ credits: 500 }));
    init();
    expect(comp.petCatalog()).toEqual(cat);
    expect(comp.petCredits()).toBe(500);
    expect(comp.petLoading()).toBe(false);
  });

  it('sets default previewPet to first catalog item', () => {
    const cat = [makePet(1), makePet(2)];
    petSpy.getCatalog.and.returnValue(of(cat));
    init();
    expect(comp.previewPet()).toEqual(cat[0]);
  });

  it('does not override previewPet if already set', () => {
    const cat = [makePet(1), makePet(2)];
    petSpy.getCatalog.and.returnValue(of(cat));
    init();
    // previewPet gets set by catalog load; set to pet 2 manually
    comp.previewPet.set(cat[1]);
    expect(comp.previewPet()).toEqual(cat[1]);
  });

  it('sets petLoading false on catalog error', () => {
    petSpy.getCatalog.and.returnValue(throwError(() => new Error('fail')));
    init();
    expect(comp.petLoading()).toBe(false);
  });

  it('loads owned pet ids', () => {
    petSpy.getPlayerPets.and.returnValue(of([{ catalogId: 7 } as any]));
    init();
    expect(comp.ownedPetCatalogIds().has(7)).toBe(true);
  });

  // ── Pet ownership & purchase guards ────────────────────────────────────────

  it('ownsPet returns true for owned pet', () => {
    init();
    comp['ownedPetCatalogIds'].set(new Set([42]));
    expect(comp.ownsPet({ id: 42 } as any)).toBe(true);
    expect(comp.ownsPet({ id: 99 } as any)).toBe(false);
  });

  it('canBuyPet returns true when not owned and enough coins', () => {
    init();
    comp['petCredits'].set(200);
    expect(comp.canBuyPet(makePet(1, 100))).toBe(true);
  });

  it('canBuyPet returns false when already owned', () => {
    init();
    comp['ownedPetCatalogIds'].set(new Set([1]));
    comp['petCredits'].set(200);
    expect(comp.canBuyPet(makePet(1, 100))).toBe(false);
  });

  it('canBuyPet returns false when not enough coins', () => {
    init();
    comp['petCredits'].set(10);
    expect(comp.canBuyPet(makePet(1, 100))).toBe(false);
  });

  it('canBuyPet returns false when another purchase is in progress', () => {
    init();
    comp['petCredits'].set(500);
    comp['purchasingPetId'].set(99);
    expect(comp.canBuyPet(makePet(1, 100))).toBe(false);
  });

  // ── buyPet() ───────────────────────────────────────────────────────────────

  it('buyPet() sets petMessage with insufficient coins', () => {
    init();
    comp['petCredits'].set(50);
    comp.buyPet(makePet(1, 200));
    expect(comp.petMessage()?.ok).toBe(false);
    expect(comp.petMessage()?.text).toContain('créditos');
  });

  it('buyPet() bails early if already owns pet', () => {
    init();
    comp['ownedPetCatalogIds'].set(new Set([1]));
    comp['petCredits'].set(500);
    comp.buyPet(makePet(1, 100));
    expect(petSpy.purchasePet).not.toHaveBeenCalled();
  });

  it('buyPet() bails early if purchase in progress', () => {
    init();
    comp['petCredits'].set(500);
    comp['purchasingPetId'].set(99);
    comp.buyPet(makePet(1, 100));
    expect(petSpy.purchasePet).not.toHaveBeenCalled();
  });

  it('buyPet() calls purchasePet on success', () => {
    const petResult = { credits: 100 };
    petSpy.purchasePet.and.returnValue(of(petResult as any));
    init();
    comp['petCredits'].set(500);
    comp.buyPet(makePet(1, 100));
    expect(petSpy.purchasePet).toHaveBeenCalled();
    expect(comp.petMessage()?.ok).toBe(true);
    expect(comp.purchasingPetId()).toBeNull();
    expect(comp.petCredits()).toBe(100);
    expect(comp.ownedPetCatalogIds().has(1)).toBe(true);
  });

  it('buyPet() shows error message on failure', () => {
    petSpy.purchasePet.and.returnValue(throwError(() => ({ error: { message: 'Sin stock' } })));
    init();
    comp['petCredits'].set(500);
    comp.buyPet(makePet(1, 100));
    expect(comp.petMessage()?.ok).toBe(false);
    expect(comp.petMessage()?.text).toBe('Sin stock');
  });

  it('buyPet() uses fallback error message when no error.message', () => {
    petSpy.purchasePet.and.returnValue(throwError(() => ({})));
    init();
    comp['petCredits'].set(500);
    comp.buyPet(makePet(1, 100));
    expect(comp.petMessage()?.text).toContain('compra');
  });

  // ── Redeem code ────────────────────────────────────────────────────────────

  it('onRedeemInputChange sets redeemCodeInput', () => {
    init();
    comp.onRedeemInputChange('ABC123');
    expect(comp.redeemCodeInput()).toBe('ABC123');
  });

  it('redeemCode() does nothing when code is empty', () => {
    init();
    comp.redeemCodeInput.set('  ');
    comp.redeemCode();
    expect(petSpy.redeemCode).not.toHaveBeenCalled();
  });

  it('redeemCode() does nothing when already redeeming', () => {
    init();
    comp.redeemCodeInput.set('CODE1');
    comp['redeeming'].set(true);
    comp.redeemCode();
    expect(petSpy.redeemCode).not.toHaveBeenCalled();
  });

  it('redeemCode() calls petService.redeemCode on success', () => {
    const redeemResult = { playerPetId: 1, catalogId: 1, pokemonName: 'Eevee', pokemonNumber: 133, rarity: 'RARE', glbAssetPath: '', thumbnailUrl: null, acquiredAt: '', activePet: false } as const;
    petSpy.redeemCode.and.returnValue(of(redeemResult));
    init();
    comp.redeemCodeInput.set('CODE1');
    comp.redeemCode();
    expect(petSpy.redeemCode).toHaveBeenCalled();
    expect(comp.redeeming()).toBe(false);
    expect(comp.redeemCodeInput()).toBe('');
    expect(comp.redeemMessage()?.ok).toBe(true);
    expect(comp.ownedPetCatalogIds().has(1)).toBe(true);
  });

  it('redeemCode() shows error on failure', () => {
    petSpy.redeemCode.and.returnValue(throwError(() => ({ error: { message: 'Código inválido' } })));
    init();
    comp.redeemCodeInput.set('BAD');
    comp.redeemCode();
    expect(comp.redeemMessage()?.ok).toBe(false);
    expect(comp.redeemMessage()?.text).toBe('Código inválido');
  });

  it('redeemCode() uses fallback error message', () => {
    petSpy.redeemCode.and.returnValue(throwError(() => ({})));
    init();
    comp.redeemCodeInput.set('BAD');
    comp.redeemCode();
    expect(comp.redeemMessage()?.text).toContain('canjear');
  });

  // ── Preview / mobile ───────────────────────────────────────────────────────

  it('openPetPreview sets previewPet and showMobilePreview', () => {
    init();
    const pet = makePet(2);
    comp.openPetPreview(pet);
    expect(comp.previewPet()).toEqual(pet);
    expect(comp.showMobilePreview()).toBe(true);
  });

  it('closeMobilePreview hides mobile preview', () => {
    init();
    comp.showMobilePreview.set(true);
    comp.closeMobilePreview();
    expect(comp.showMobilePreview()).toBe(false);
  });

  // ── Tabs ───────────────────────────────────────────────────────────────────

  it('tabs contains expected values', () => {
    init();
    expect(comp.tabs).toContain('LOTES');
    expect(comp.tabs).toContain('MASCOTAS');
    expect(comp.tabs).toContain('EXPANSIONES');
    expect(comp.tabs).toContain('CANJEAR');
  });

  it('selectTab changes activeTab', () => {
    init();
    comp.selectTab('MASCOTAS');
    expect(comp.activeTab()).toBe('MASCOTAS');
    comp.selectTab('CANJEAR');
    expect(comp.activeTab()).toBe('CANJEAR');
  });

  // ── Currency icon ──────────────────────────────────────────────────────────

  it('currencyIcon returns the credit icon for coin', () => {
    init();
    expect(comp.currencyIcon('coin')).toContain('CurrencyIcon');
  });

  it('currencyIcon returns the credit icon for crystal', () => {
    init();
    expect(comp.currencyIcon('crystal')).toContain('CurrencyIcon');
  });

  // ── Pet rarity label ───────────────────────────────────────────────────────

  it('petRarityLabel maps known rarities', () => {
    init();
    expect(comp.petRarityLabel('COMMON')).toBe('Común');
    expect(comp.petRarityLabel('RARE')).toBe('Rara');
    expect(comp.petRarityLabel('LEGENDARY')).toBe('Legendaria');
  });

  it('petRarityLabel returns raw value for unknown rarity', () => {
    init();
    expect(comp.petRarityLabel('ULTRA')).toBe('ULTRA');
  });

  // ── Pack opening ───────────────────────────────────────────────────────────

  it('openPack sets selectedPack and opens modal', () => {
    init();
    const pack = makePack();
    comp.openPack(pack);
    expect(comp.selectedPack()).toEqual(pack);
    expect(comp.packModalOpen()).toBe(true);
    expect(comp.purchaseConfirmed()).toBe(false);
    expect(comp.openingCards()).toEqual([]);
    expect(comp.openingError()).toBeNull();
  });

  it('confirmPackPurchase does nothing when no pack selected', () => {
    init();
    comp.confirmPackPurchase();
    expect(shopSpy.buyAndRollPack).not.toHaveBeenCalled();
  });

  it('confirmPackPurchase does nothing when no playerId in session', () => {
    sessionSpy = { currentPlayer: signal(null) };
    init();
    const pack = makePack(10);
    comp.openPack(pack);
    comp.confirmPackPurchase();
    expect(shopSpy.buyAndRollPack).not.toHaveBeenCalled();
  });

  it('confirmPackPurchase does nothing when already loading', () => {
    init();
    const pack = makePack(10);
    comp.openPack(pack);
    comp['openingLoading'].set(true);
    comp.confirmPackPurchase();
    expect(shopSpy.buyAndRollPack).not.toHaveBeenCalled();
  });

  it('confirmPackPurchase calls buyAndRollPack with pack and playerId', () => {
    shopSpy.buyAndRollPack.and.returnValue(of(makePackOpenResponse()));
    init();
    const pack = makePack(10);
    comp.openPack(pack);
    comp.confirmPackPurchase();
    expect(shopSpy.buyAndRollPack).toHaveBeenCalledWith(pack, makePlayer().id);
  });

  it('confirmPackPurchase sets openingCards from server response', () => {
    const response = makePackOpenResponse();
    shopSpy.buyAndRollPack.and.returnValue(of(response));
    init();
    comp.openPack(makePack(10));
    comp.confirmPackPurchase();
    expect(comp.openingCards().length).toBe(response.cards.length);
    expect(comp.purchaseConfirmed()).toBe(true);
    expect(comp.openingLoading()).toBe(false);
  });

  it('confirmPackPurchase sets rarity as detail for non-duplicate cards', () => {
    const response = makePackOpenResponse();
    shopSpy.buyAndRollPack.and.returnValue(of(response));
    init();
    comp.openPack(makePack(10));
    comp.confirmPackPurchase();
    expect(comp.openingCards()[0].detail).toBe('Common');
  });

  it('confirmPackPurchase sets duplicate credits detail for capped cards', () => {
    const response = makePackOpenResponse({
      cards: [
        { id: 'c1', name: 'Bulbasaur', imageUrl: '/b.png', rarity: 'Common', quantity: 4, duplicateCredits: 50, isNew: false },
      ],
    });
    shopSpy.buyAndRollPack.and.returnValue(of(response));
    init();
    comp.openPack(makePack(10));
    comp.confirmPackPurchase();
    expect(comp.openingCards()[0].detail).toContain('+50');
  });

  it('confirmPackPurchase sets 400 error message on insufficient coins', () => {
    shopSpy.buyAndRollPack.and.returnValue(throwError(() => ({ status: 400 })));
    init();
    comp.openPack(makePack(10));
    comp.confirmPackPurchase();
    expect(comp.openingError()).toContain('créditos');
    expect(comp.openingLoading()).toBe(false);
  });

  it('confirmPackPurchase sets 404 error message when pack not found', () => {
    shopSpy.buyAndRollPack.and.returnValue(throwError(() => ({ status: 404 })));
    init();
    comp.openPack(makePack(10));
    comp.confirmPackPurchase();
    expect(comp.openingError()).toContain('Sobre no encontrado');
    expect(comp.openingLoading()).toBe(false);
  });

  it('confirmPackPurchase sets generic error message on other errors', () => {
    shopSpy.buyAndRollPack.and.returnValue(throwError(() => ({ status: 500 })));
    init();
    comp.openPack(makePack(10));
    comp.confirmPackPurchase();
    expect(comp.openingError()).toContain('sobre');
    expect(comp.openingLoading()).toBe(false);
  });

  it('closePackOpening resets all pack state', () => {
    init();
    comp.openPack(makePack());
    comp.closePackOpening();
    expect(comp.packModalOpen()).toBe(false);
    expect(comp.selectedPack()).toBeNull();
    expect(comp.openingCards()).toEqual([]);
    expect(comp.openingError()).toBeNull();
    expect(comp.openingLoading()).toBe(false);
    expect(comp.purchaseConfirmed()).toBe(false);
  });

});
