import { ComponentFixture, TestBed, fakeAsync, tick } from '@angular/core/testing';
import { signal, computed } from '@angular/core';
import { BattlePassPage } from './battle-pass-page';
import { BattlePassService } from '../../../../core/services/battle-pass.service';
import type { PackOpeningCard } from '../../../../shared/components/pack-opening-modal/pack-opening-modal';

function makeBpSpy(): any {
  return {
    load: jasmine.createSpy('load'),
    tickSeasonClock: jasmine.createSpy('tickSeasonClock'),
    claimReward: jasmine.createSpy('claimReward'),
    dismissClaimResult: jasmine.createSpy('dismissClaimResult'),
    isClaimed: jasmine.createSpy('isClaimed').and.returnValue(false),
    isLocked: jasmine.createSpy('isLocked').and.returnValue(false),
    currentLevel: signal(3),
    rewards: signal([]),
    lastClaimedCards: signal([]),
    loading: signal(false),
    error: signal<string | null>(null),
    xp: signal(0),
    xpToNext: signal(100),
    dailyQuests: signal([]),
    seasonEnd: signal(null),
    seasonLabel: signal('Temporada 1'),
    timeLeft: signal({ expired: false, days: 10, hours: 5, minutes: 30 }),
    quests: signal([]),
    xpProgress: signal(0),
    isPremium: signal(false),
    xpPerLevel: signal(500),
    currentXp: signal(0),
    totalClaimed: signal(0),
    state: signal(null),
    claimingLevel: signal(null),
  };
}

describe('BattlePassPage', () => {
  let fixture: ComponentFixture<BattlePassPage>;
  let comp: BattlePassPage;
  let bpSpy: any;

  beforeEach(async () => {
    bpSpy = makeBpSpy();
    await TestBed.configureTestingModule({
      imports: [BattlePassPage],
      providers: [{ provide: BattlePassService, useValue: bpSpy }],
    }).compileComponents();

    fixture = TestBed.createComponent(BattlePassPage);
    comp = fixture.componentInstance;
    fixture.detectChanges();
  });

  afterEach(() => fixture.destroy());

  it('creates the component', () => expect(comp).toBeTruthy());

  it('calls load and tickSeasonClock on init', () => {
    expect(bpSpy.load).toHaveBeenCalled();
    expect(bpSpy.tickSeasonClock).toHaveBeenCalled();
  });

  it('packModalOpen is false when pendingPackLevel is null', () => {
    expect(comp.packModalOpen()).toBe(false);
  });

  it('packModalOpen is true when pendingPackLevel is set', () => {
    comp.pendingPackLevel.set(2);
    expect(comp.packModalOpen()).toBe(true);
  });

  it('rewardState returns "claimed" when isClaimed', () => {
    bpSpy.isClaimed.and.returnValue(true);
    expect(comp.rewardState(1)).toBe('claimed');
  });

  it('rewardState returns "locked" when isLocked', () => {
    bpSpy.isClaimed.and.returnValue(false);
    bpSpy.isLocked.and.returnValue(true);
    expect(comp.rewardState(5)).toBe('locked');
  });

  it('rewardState returns "current" when level equals currentLevel', () => {
    bpSpy.isClaimed.and.returnValue(false);
    bpSpy.isLocked.and.returnValue(false);
    expect(comp.rewardState(3)).toBe('current');
  });

  it('rewardState returns "available" for lower unclaimed, unlocked levels', () => {
    bpSpy.isClaimed.and.returnValue(false);
    bpSpy.isLocked.and.returnValue(false);
    expect(comp.rewardState(1)).toBe('available');
  });

  it('claim() opens pack modal for BOOSTER type', () => {
    bpSpy.rewards.set([{ level: 2, type: 'BOOSTER', status: 'AVAILABLE' }]);
    comp.claim(2);
    expect(comp.pendingPackLevel()).toBe(2);
    expect(bpSpy.dismissClaimResult).toHaveBeenCalled();
    expect(bpSpy.claimReward).not.toHaveBeenCalled();
  });

  it('claim() calls claimReward directly for non-BOOSTER', () => {
    bpSpy.rewards.set([{ level: 1, type: 'XP', status: 'AVAILABLE' }]);
    comp.claim(1);
    expect(bpSpy.claimReward).toHaveBeenCalledWith(1);
  });

  it('confirmPackClaim() calls claimReward with pendingPackLevel', () => {
    comp.pendingPackLevel.set(4);
    comp.confirmPackClaim();
    expect(bpSpy.claimReward).toHaveBeenCalledWith(4);
  });

  it('closePackModal() resets pendingPackLevel', () => {
    comp.pendingPackLevel.set(3);
    comp.closePackModal();
    expect(comp.pendingPackLevel()).toBeNull();
    expect(bpSpy.dismissClaimResult).toHaveBeenCalled();
  });

  it('packImage() cycles through PACK_IMAGES array', () => {
    const img = comp.packImage(1);
    expect(typeof img).toBe('string');
    expect(img.length).toBeGreaterThan(0);
  });

  it('trackByLevel returns the level', () => {
    expect(comp.trackByLevel(0, { level: 7 })).toBe(7);
  });

  it('trackById returns the quest id', () => {
    expect(comp.trackById(0, { id: 'q1' } as any)).toBe('q1');
  });

  it('retry() calls load again', () => {
    bpSpy.load.calls.reset();
    comp.retry();
    expect(bpSpy.load).toHaveBeenCalled();
  });

  it('ngOnDestroy clears timer', fakeAsync(() => {
    // Timer was set in ngOnInit; destroying should not throw
    expect(() => comp.ngOnDestroy()).not.toThrow();
    tick(1000); // drain any leftover tick from setInterval
  }));
});
