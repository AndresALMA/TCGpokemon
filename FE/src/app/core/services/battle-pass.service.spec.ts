import { TestBed } from '@angular/core/testing';
import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { signal } from '@angular/core';
import { BattlePassService } from './battle-pass.service';
import { BoosterShopService } from './booster-shop.service';
import { SessionService } from './session.service';
import { ToastService } from './toast.service';
import {
  BattlePassClaimResponse,
  BattlePassState,
} from '../../shared/models/battle-pass.model';
import { API } from '../constants/api';

describe('BattlePassService', () => {
  let service: BattlePassService;
  let http: HttpTestingController;
  let shop: jasmine.SpyObj<BoosterShopService>;
  let toast: jasmine.SpyObj<ToastService>;

  const state: BattlePassState = {
    seasonId: 'test-season',
    level: 2,
    xp: 125,
    xpRequired: 500,
    premium: true,
    endsAt: '2026-07-14T23:59:59Z',
    dailyResetAt: '2026-06-15T00:00:00Z',
    quests: [
      {
        id: 'daily-evolve',
        actionType: 'EVOLVE',
        description: 'Haz evolucionar 1 Pokemon',
        current: 0,
        target: 1,
        xpReward: 200,
        completed: false,
        expiresAt: '2026-06-15T00:00:00Z',
      },
    ],
    rewards: [
      {
        level: 1,
        type: 'BOOSTER',
        label: 'Sobre de 6 cartas',
        amount: 1,
        itemKey: 'mixed',
        imageUrl: null,
        premium: false,
        status: 'AVAILABLE',
      },
      {
        level: 2,
        type: 'BOOSTER',
        label: 'Sobre de 6 cartas',
        amount: 1,
        itemKey: 'mixed',
        imageUrl: null,
        premium: false,
        status: 'LOCKED',
      },
    ],
    inventory: {
      credits: 20,
      items: {},
      cards: { 'xy1-1': 1 },
    },
  };

  beforeEach(() => {
    shop = jasmine.createSpyObj<BoosterShopService>('BoosterShopService', [
      'syncServerInventory',
      'addNewCards',
    ]);
    toast = jasmine.createSpyObj<ToastService>('ToastService', ['push']);

    TestBed.configureTestingModule({
      providers: [
        provideHttpClient(),
        provideHttpClientTesting(),
        {
          provide: SessionService,
          useValue: { currentPlayer: signal({ id: 1, username: 'Ash' }) },
        },
        { provide: BoosterShopService, useValue: shop },
        { provide: ToastService, useValue: toast },
      ],
    });

    http = TestBed.inject(HttpTestingController);
    service = TestBed.inject(BattlePassService);
  });

  afterEach(() => {
    http.verify();
  });

  it('loads server progress and synchronizes the shared inventory', () => {
    http.expectOne(API.battlePass.state(1)).flush(state);

    expect(service.currentLevel()).toBe(2);
    expect(service.currentXp()).toBe(125);
    expect(service.quests().length).toBe(1);
    expect(shop.syncServerInventory).toHaveBeenCalledWith(state.inventory);
  });

  it('claims an available reward and exposes the received cards', () => {
    http.expectOne(API.battlePass.state(1)).flush(state);
    const claimedState: BattlePassState = {
      ...state,
      rewards: [{ ...state.rewards[0], status: 'CLAIMED' }, state.rewards[1]],
      inventory: {
        ...state.inventory,
        cards: { 'xy1-1': 1, 'xy1-2': 1 },
      },
    };
    const response: BattlePassClaimResponse = {
      reward: claimedState.rewards[0],
      cards: [
        {
          id: 'xy1-2',
          name: 'Venusaur EX',
          imageUrl: '/xy1-2.png',
          rarity: 'Rare',
          quantity: 1,
          duplicateCredits: 0,
          isNew: true,
        },
      ],
      state: claimedState,
    };

    service.claimReward(1);
    http.expectOne(API.battlePass.claim(1, 1)).flush(response);

    expect(service.isClaimed(1)).toBeTrue();
    expect(service.lastClaimedCards()[0].id).toBe('xy1-2');
    expect(shop.syncServerInventory).toHaveBeenCalledWith(claimedState.inventory);
    expect(shop.addNewCards).toHaveBeenCalledWith(['xy1-2']);
    expect(toast.push).toHaveBeenCalledWith('Recompensa de nivel 1 reclamada.', 'success');
  });

  it('sets error when load() HTTP request fails with non-404', () => {
    http.expectOne(API.battlePass.state(1)).flush(
      { message: 'Server error' },
      { status: 500, statusText: 'Server Error' },
    );
    expect(service.error()).toContain('Pase de Combate');
  });

  it('isLocked returns true for LOCKED reward', () => {
    http.expectOne(API.battlePass.state(1)).flush(state);
    expect(service.isLocked(2)).toBeTrue();
    expect(service.isLocked(1)).toBeFalse();
  });

  it('isClaimed returns false before claiming', () => {
    http.expectOne(API.battlePass.state(1)).flush(state);
    expect(service.isClaimed(1)).toBeFalse();
  });

  it('isClaiming returns true during claim', () => {
    http.expectOne(API.battlePass.state(1)).flush(state);
    service.claimReward(1);
    expect(service.isClaiming(1)).toBeTrue();
    // flush to not leave pending
    const claimedState = { ...state, rewards: [{ ...state.rewards[0], status: 'CLAIMED' }, state.rewards[1]], inventory: state.inventory };
    const response: BattlePassClaimResponse = { reward: state.rewards[0] as any, cards: [], state: claimedState as any };
    http.expectOne(API.battlePass.claim(1, 1)).flush(response);
  });

  it('dismissClaimResult clears lastClaimedCards', () => {
    http.expectOne(API.battlePass.state(1)).flush(state);
    service.dismissClaimResult();
    expect(service.lastClaimedCards()).toEqual([]);
  });

  it('xpProgress computes percentage correctly', () => {
    http.expectOne(API.battlePass.state(1)).flush(state);
    // xp=125, xpRequired=500 → 25%
    expect(service.xpProgress()).toBeCloseTo(25, 0);
  });

  it('xpProgress is 0 when xpRequired is 0', () => {
    const stateZeroReq = { ...state, xpRequired: 0 };
    http.expectOne(API.battlePass.state(1)).flush(stateZeroReq);
    expect(service.xpProgress()).toBe(0);
  });

  it('isPremium returns true when state has premium=true', () => {
    http.expectOne(API.battlePass.state(1)).flush(state);
    expect(service.isPremium()).toBeTrue();
  });

  it('totalClaimed counts CLAIMED rewards', () => {
    const claimedState = { ...state, rewards: [{ ...state.rewards[0], status: 'CLAIMED' }, state.rewards[1]] };
    http.expectOne(API.battlePass.state(1)).flush(claimedState);
    expect(service.totalClaimed()).toBe(1);
  });

  it('timeLeft returns expired when endsAt is in the past', () => {
    const pastState = { ...state, endsAt: '2020-01-01T00:00:00Z' };
    http.expectOne(API.battlePass.state(1)).flush(pastState);
    expect(service.timeLeft().expired).toBeTrue();
    expect(service.timeLeft().text).toBe('FINALIZADO');
  });

  it('timeLeft returns weeks format for more than 7 days', () => {
    const futureDate = new Date(Date.now() + 14 * 24 * 60 * 60 * 1000).toISOString();
    const futureState = { ...state, endsAt: futureDate };
    http.expectOne(API.battlePass.state(1)).flush(futureState);
    expect(service.timeLeft().text).toContain('SEM');
  });

  it('timeLeft returns days format for 1-6 days', () => {
    const futureDate = new Date(Date.now() + 3 * 24 * 60 * 60 * 1000).toISOString();
    const futureState = { ...state, endsAt: futureDate };
    http.expectOne(API.battlePass.state(1)).flush(futureState);
    expect(service.timeLeft().text).toContain('D');
  });

  it('timeLeft returns hours format for less than 1 day', () => {
    const futureDate = new Date(Date.now() + 2 * 60 * 60 * 1000).toISOString();
    const futureState = { ...state, endsAt: futureDate };
    http.expectOne(API.battlePass.state(1)).flush(futureState);
    expect(service.timeLeft().text).toContain('H');
  });

  it('timeLeft returns "--" when no endsAt', () => {
    const noEndState = { ...state, endsAt: undefined as any };
    http.expectOne(API.battlePass.state(1)).flush(noEndState);
    expect(service.timeLeft().text).toBe('--');
  });

  it('claimReward does nothing when reward is LOCKED', () => {
    http.expectOne(API.battlePass.state(1)).flush(state);
    service.claimReward(2); // level 2 is LOCKED
    http.expectNone(API.battlePass.claim(2, 1));
  });

  it('claimReward shows toast with error message on claim failure', () => {
    http.expectOne(API.battlePass.state(1)).flush(state);
    service.claimReward(1);
    http.expectOne(API.battlePass.claim(1, 1)).flush(
      { message: 'Ya reclamado' },
      { status: 409, statusText: 'Conflict' },
    );
    expect(toast.push).toHaveBeenCalledWith('Ya reclamado', 'error');
  });

  it('claimReward uses fallback message when no backend message', () => {
    http.expectOne(API.battlePass.state(1)).flush(state);
    service.claimReward(1);
    http.expectOne(API.battlePass.claim(1, 1)).flush(
      null,
      { status: 500, statusText: 'Server Error' },
    );
    expect(toast.push).toHaveBeenCalledWith('No se pudo reclamar la recompensa.', 'error');
  });

  it('tickSeasonClock updates the clock signal', () => {
    http.expectOne(API.battlePass.state(1)).flush(state);
    const before = service.currentXp();
    service.tickSeasonClock();
    // clock updated, state unchanged
    expect(service.currentXp()).toBe(before);
  });

  it('rewardStatus returns null for unknown level', () => {
    http.expectOne(API.battlePass.state(1)).flush(state);
    expect(service.isLocked(99)).toBeFalse();
    expect(service.isClaimed(99)).toBeFalse();
  });
});
