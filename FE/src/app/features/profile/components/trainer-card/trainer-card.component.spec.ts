import { ComponentFixture, TestBed, fakeAsync, tick } from '@angular/core/testing';
import { CUSTOM_ELEMENTS_SCHEMA, signal } from '@angular/core';
import { provideRouter } from '@angular/router';
import { TrainerCardComponent } from './trainer-card.component';
import { CosmeticsService } from '../../../../core/services/cosmetics.service';

function makePlayer() {
  return { id: 1, username: 'Ash', email: 'ash@test.com', createdAt: '2024-01-01', coins: 100, xp: 500, level: 5 };
}

function makeCosmetics(): any {
  return {
    equippedPet: signal(null),
    itemsByCollection: jasmine.createSpy().and.returnValue([]),
    isOwned: jasmine.createSpy().and.returnValue(false),
    buy: jasmine.createSpy(),
    equip: jasmine.createSpy(),
    load: jasmine.createSpy(),
  };
}

describe('TrainerCardComponent', () => {
  let fixture: ComponentFixture<TrainerCardComponent>;
  let comp: TrainerCardComponent;

  function setInputs() {
    fixture.componentRef.setInput('player', makePlayer());
    fixture.componentRef.setInput('activeTheme', 'fire');
    fixture.componentRef.setInput('activeFrameClass', 'frame-default');
    fixture.componentRef.setInput('trainerMotto', 'Gotta catch em all!');
    fixture.componentRef.setInput('selectedTrainerTitle', 'Entrenador');
    fixture.componentRef.setInput('maxWinStreak', 5);
    fixture.componentRef.setInput('averageTurns', 12);
    fixture.componentRef.setInput('decksCount', 3);
    fixture.componentRef.setInput('uniqueCardCount', 45);
    fixture.componentRef.setInput('level', 5);
    fixture.componentRef.setInput('xpInCurrentLevel', 200);
    fixture.componentRef.setInput('xpPercentage', 40);
  }

  beforeEach(async () => {
    await TestBed.configureTestingModule({
      imports: [TrainerCardComponent],
      schemas: [CUSTOM_ELEMENTS_SCHEMA],
      providers: [
        provideRouter([]),
        { provide: CosmeticsService, useValue: makeCosmetics() },
      ],
    }).compileComponents();

    fixture = TestBed.createComponent(TrainerCardComponent);
    comp = fixture.componentInstance;
    setInputs();
    fixture.detectChanges();
  });

  afterEach(() => fixture.destroy());

  it('creates the component', () => expect(comp).toBeTruthy());

  it('isCardFlipped starts as false', () => {
    expect(comp.isCardFlipped()).toBe(false);
  });

  it('isFlipping starts as false', () => {
    expect(comp.isFlipping()).toBe(false);
  });

  it('is3DAvatar returns true for .glb path', () => {
    expect(comp.is3DAvatar('https://models.readyplayer.me/avatar.glb')).toBe(true);
  });

  it('is3DAvatar returns true for readyplayer.me url', () => {
    expect(comp.is3DAvatar('https://readyplayer.me/avatar')).toBe(true);
  });

  it('is3DAvatar returns false for regular image', () => {
    expect(comp.is3DAvatar('https://example.com/avatar.png')).toBe(false);
  });

  it('is3DAvatar returns false for null', () => {
    expect(comp.is3DAvatar(null)).toBe(false);
  });

  it('selectTheme emits themeChanged and sets energyFlash', fakeAsync(() => {
    const emitted: string[] = [];
    comp.themeChanged.subscribe((t: string) => emitted.push(t));
    comp.selectTheme('water');
    expect(emitted).toContain('water');
    expect(comp.energyFlash()).toBe(true);
    tick(800);
    expect(comp.energyFlash()).toBe(false);
  }));

  it('onSaveMotto emits mottoSaved and stops editing', () => {
    const emitted: string[] = [];
    comp.mottoSaved.subscribe((m: string) => emitted.push(m));
    comp.isEditingMotto.set(true);
    comp.onSaveMotto('  New motto!  ');
    expect(emitted).toContain('New motto!');
    expect(comp.isEditingMotto()).toBe(false);
  });

  it('onEditProfile emits editProfileClicked', () => {
    let emitted = false;
    comp.editProfileClicked.subscribe(() => { emitted = true; });
    comp.onEditProfile();
    expect(emitted).toBe(true);
  });

  it('toggleCardFlip does nothing while flipping', fakeAsync(() => {
    comp.isFlipping.set(true);
    comp.toggleCardFlip();
    expect(comp.isCardFlipped()).toBe(false);
    tick(700);
  }));

  it('toggleCardFlip flips the card', fakeAsync(() => {
    comp.toggleCardFlip();
    expect(comp.isCardFlipped()).toBe(true);
    expect(comp.isFlipping()).toBe(true);
    tick(700);
    expect(comp.isFlipping()).toBe(false);
  }));

  it('pinnedBadgesDetails computes correctly', () => {
    fixture.componentRef.setInput('badges', [{ id: 'b1', name: 'B1' }, { id: 'b2', name: 'B2' }]);
    fixture.componentRef.setInput('pinnedBadges', ['b1']);
    fixture.detectChanges();
    expect(comp.pinnedBadgesDetails().length).toBe(1);
    expect(comp.pinnedBadgesDetails()[0].id).toBe('b1');
  });

  it('ngOnDestroy does not throw', () => {
    expect(() => comp.ngOnDestroy()).not.toThrow();
  });
});
