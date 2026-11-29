import { ComponentFixture, TestBed } from '@angular/core/testing';
import { CUSTOM_ELEMENTS_SCHEMA } from '@angular/core';
import { ProfileCustomizationModalComponent } from './profile-customization-modal.component';
import { CosmeticsService } from '../../../../core/services/cosmetics.service';

describe('ProfileCustomizationModalComponent', () => {
  let fixture: ComponentFixture<ProfileCustomizationModalComponent>;
  let comp: ProfileCustomizationModalComponent;
  let cosmeticsSpy: jasmine.SpyObj<CosmeticsService>;

  beforeEach(async () => {
    cosmeticsSpy = jasmine.createSpyObj('CosmeticsService', [
      'itemsByCollection', 'buy', 'equip', 'isOwned', 'load',
    ]);
    cosmeticsSpy.itemsByCollection.and.returnValue([]);
    cosmeticsSpy.isOwned.and.returnValue(false);

    await TestBed.configureTestingModule({
      imports: [ProfileCustomizationModalComponent],
      schemas: [CUSTOM_ELEMENTS_SCHEMA],
      providers: [{ provide: CosmeticsService, useValue: cosmeticsSpy }],
    }).compileComponents();

    fixture = TestBed.createComponent(ProfileCustomizationModalComponent);
    comp = fixture.componentInstance;
    fixture.componentRef.setInput('show', false);
    fixture.componentRef.setInput('activeFrame', 'default');
    fixture.componentRef.setInput('selectedTrainerTitle', 'Entrenador');
    fixture.componentRef.setInput('unlockedTitles', []);
    fixture.componentRef.setInput('frames', []);
    fixture.detectChanges();
  });

  it('creates the component', () => expect(comp).toBeTruthy());

  it('modalTab defaults to "avatar"', () => {
    expect(comp.modalTab()).toBe('avatar');
  });

  it('activeCollection defaults to "classic"', () => {
    expect(comp.activeCollection()).toBe('classic');
  });

  it('rarityColor returns correct color for legendary', () => {
    expect(comp.rarityColor('legendary')).toBe('#f59e0b');
  });

  it('rarityColor returns correct color for epic', () => {
    expect(comp.rarityColor('epic')).toBe('#a855f7');
  });

  it('rarityColor returns correct color for rare', () => {
    expect(comp.rarityColor('rare')).toBe('#38bdf8');
  });

  it('rarityColor returns default for unknown rarity', () => {
    expect(comp.rarityColor('common')).toBe('#64748b');
  });

  it('isBadgePinned returns false when badge is not pinned', () => {
    fixture.componentRef.setInput('pinnedBadges', ['badge1']);
    fixture.detectChanges();
    expect(comp.isBadgePinned('badge2')).toBe(false);
  });

  it('isBadgePinned returns true when badge is pinned', () => {
    fixture.componentRef.setInput('pinnedBadges', ['badge1']);
    fixture.detectChanges();
    expect(comp.isBadgePinned('badge1')).toBe(true);
  });

  it('getBadgePinIndex returns 1-based index', () => {
    fixture.componentRef.setInput('pinnedBadges', ['b1', 'b2']);
    fixture.detectChanges();
    expect(comp.getBadgePinIndex('b2')).toBe(2);
  });

  it('onEquipCosmetic calls buy when not owned', () => {
    const item = { id: '1', name: 'Pikachu' } as any;
    comp.onEquipCosmetic(item);
    expect(cosmeticsSpy.buy).toHaveBeenCalledWith(item);
  });

  it('onEquipCosmetic calls equip when owned', () => {
    cosmeticsSpy.isOwned.and.returnValue(true);
    const item = { id: '1', name: 'Pikachu' } as any;
    comp.onEquipCosmetic(item);
    expect(cosmeticsSpy.equip).toHaveBeenCalledWith(item);
  });
});
