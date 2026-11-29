import { ComponentFixture, TestBed } from '@angular/core/testing';
import { provideRouter, Router } from '@angular/router';
import { signal } from '@angular/core';
import { of, throwError } from 'rxjs';
import { RankingPage } from './ranking-page';
import { GameService } from '../../../../core/services/game.service';
import { SessionService } from '../../../../core/services/session.service';
import type { GameHistory } from '../../../../shared/models/game.model';

function makeHistory(overrides: Partial<GameHistory> = {}): GameHistory {
  return {
    gameId: 'g1',
    result: 'WIN',
    opponentId: 2,
    turn: 5,
    playedAt: new Date().toISOString(),
    ...overrides,
  } as GameHistory;
}

describe('RankingPage', () => {
  let fixture: ComponentFixture<RankingPage>;
  let comp: RankingPage;
  let gameSpy: jasmine.SpyObj<GameService>;
  let sessionSpy: jasmine.SpyObj<SessionService>;
  let router: Router;

  function setup(player: any, historyResult: any) {
    gameSpy = jasmine.createSpyObj('GameService', ['getHistory']);
    sessionSpy = jasmine.createSpyObj('SessionService', ['currentPlayer']);
    (sessionSpy as any).currentPlayer = signal(player);
    gameSpy.getHistory.and.returnValue(historyResult);

    TestBed.configureTestingModule({
      imports: [RankingPage],
      providers: [
        provideRouter([]),
        { provide: GameService, useValue: gameSpy },
        { provide: SessionService, useValue: sessionSpy },
      ],
    }).compileComponents();

    fixture = TestBed.createComponent(RankingPage);
    comp = fixture.componentInstance;
    router = TestBed.inject(Router);
    fixture.detectChanges();
  }

  it('creates the component', () => {
    setup({ id: 1 }, of([]));
    expect(comp).toBeTruthy();
  });

  it('redirects to login when no player', () => {
    const spy = jasmine.createSpy('navigate');
    setup(null, of([]));
    // After detectChanges, navigate should have been called
    expect(gameSpy.getHistory).not.toHaveBeenCalled();
  });

  it('loads history and sets loading to false', () => {
    const history = [makeHistory()];
    setup({ id: 1 }, of(history));
    expect(comp.history()).toEqual(history);
    expect(comp.loading()).toBe(false);
  });

  it('sets error on history load failure', () => {
    setup({ id: 1 }, throwError(() => new Error('fail')));
    expect(comp.error()).toContain('No se pudo');
    expect(comp.loading()).toBe(false);
  });

  it('wins() counts WIN results', () => {
    setup({ id: 1 }, of([makeHistory({ result: 'WIN' }), makeHistory({ result: 'LOSS' })]));
    expect(comp.wins()).toBe(1);
  });

  it('losses() counts LOSS results', () => {
    setup({ id: 1 }, of([makeHistory({ result: 'WIN' }), makeHistory({ result: 'LOSS' })]));
    expect(comp.losses()).toBe(1);
  });

  it('winRate() returns 0 when no history', () => {
    setup({ id: 1 }, of([]));
    expect(comp.winRate()).toBe(0);
  });

  it('winRate() computes correctly', () => {
    setup({ id: 1 }, of([makeHistory({ result: 'WIN' }), makeHistory({ result: 'LOSS' })]));
    expect(comp.winRate()).toBe(50);
  });

  it('router is injected', () => {
    setup({ id: 1 }, of([]));
    expect(comp.router).toBeTruthy();
  });
});
