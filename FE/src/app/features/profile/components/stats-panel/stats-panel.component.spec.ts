import { ComponentFixture, TestBed } from '@angular/core/testing';
import { StatsPanelComponent } from './stats-panel.component';
import type { GameHistory } from '../../../../shared/models/game.model';
import type { Deck } from '../../../../shared/models/deck.model';

function makeHistory(result: 'WIN' | 'LOSS' | 'DRAW', turn = 10, playedAt = new Date().toISOString()): GameHistory {
  return { gameId: Math.random().toString(), result, turn, playedAt, opponentId: 2 } as GameHistory;
}

describe('StatsPanelComponent', () => {
  let fixture: ComponentFixture<StatsPanelComponent>;
  let comp: StatsPanelComponent;

  function setup(history: GameHistory[] = [], decks: Deck[] = []) {
    TestBed.configureTestingModule({ imports: [StatsPanelComponent] }).compileComponents();
    fixture = TestBed.createComponent(StatsPanelComponent);
    comp = fixture.componentInstance;
    fixture.componentRef.setInput('history', history);
    fixture.componentRef.setInput('decks', decks);
    fixture.detectChanges();
  }

  it('creates the component', () => {
    setup();
    expect(comp).toBeTruthy();
  });

  it('wins() returns 0 with no history', () => {
    setup();
    expect(comp.wins()).toBe(0);
  });

  it('wins() counts WIN entries', () => {
    setup([makeHistory('WIN'), makeHistory('WIN'), makeHistory('LOSS')]);
    expect(comp.wins()).toBe(2);
  });

  it('losses() counts LOSS entries', () => {
    setup([makeHistory('WIN'), makeHistory('LOSS')]);
    expect(comp.losses()).toBe(1);
  });

  it('winRate() returns 0 with no history', () => {
    setup();
    expect(comp.winRate()).toBe(0);
  });

  it('winRate() computes correctly', () => {
    setup([makeHistory('WIN'), makeHistory('LOSS')]);
    expect(comp.winRate()).toBe(50);
  });

  it('maxWinStreak() returns 0 with no history', () => {
    setup();
    expect(comp.maxWinStreak()).toBe(0);
  });

  it('maxWinStreak() computes streak correctly', () => {
    const t1 = new Date(2024, 0, 1).toISOString();
    const t2 = new Date(2024, 0, 2).toISOString();
    const t3 = new Date(2024, 0, 3).toISOString();
    const t4 = new Date(2024, 0, 4).toISOString();
    setup([
      makeHistory('WIN', 10, t1),
      makeHistory('WIN', 10, t2),
      makeHistory('LOSS', 10, t3),
      makeHistory('WIN', 10, t4),
    ]);
    expect(comp.maxWinStreak()).toBe(2);
  });

  it('averageTurns() returns 0 with no history', () => {
    setup();
    expect(comp.averageTurns()).toBe(0);
  });

  it('averageTurns() computes average', () => {
    setup([makeHistory('WIN', 10), makeHistory('LOSS', 20)]);
    expect(comp.averageTurns()).toBe(15);
  });

  it('recentMatchesTrend() returns [] with no history', () => {
    setup();
    expect(comp.recentMatchesTrend()).toEqual([]);
  });

  it('recentMatchesTrend() returns trend data', () => {
    setup([makeHistory('WIN'), makeHistory('LOSS')]);
    expect(comp.recentMatchesTrend().length).toBe(2);
    expect(comp.recentMatchesTrend()[0]).toEqual(jasmine.objectContaining({ index: 1 }));
  });
});
