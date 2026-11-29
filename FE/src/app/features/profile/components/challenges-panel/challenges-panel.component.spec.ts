import { ComponentFixture, TestBed } from '@angular/core/testing';
import { ChallengesPanelComponent } from './challenges-panel.component';
import type { GameHistory } from '../../../../shared/models/game.model';
import type { Deck } from '../../../../shared/models/deck.model';

function makeHistory(result: 'WIN' | 'LOSS', turn = 10): GameHistory {
  return { gameId: Math.random().toString(), result, turn, playedAt: new Date().toISOString(), opponentId: 2 } as GameHistory;
}

describe('ChallengesPanelComponent', () => {
  let fixture: ComponentFixture<ChallengesPanelComponent>;
  let comp: ChallengesPanelComponent;

  function setup(history: GameHistory[] = [], decks: Deck[] = [], wins = 0, streak = 0) {
    TestBed.configureTestingModule({ imports: [ChallengesPanelComponent] }).compileComponents();
    fixture = TestBed.createComponent(ChallengesPanelComponent);
    comp = fixture.componentInstance;
    fixture.componentRef.setInput('history', history);
    fixture.componentRef.setInput('decks', decks);
    fixture.componentRef.setInput('uniqueCardCount', 0);
    fixture.componentRef.setInput('wins', wins);
    fixture.componentRef.setInput('maxWinStreak', streak);
    fixture.componentRef.setInput('claimedChallenges', []);
    fixture.detectChanges();
  }

  it('creates the component', () => {
    setup();
    expect(comp).toBeTruthy();
  });

  it('challenges() returns a list of challenges', () => {
    setup();
    expect(comp.challenges().length).toBeGreaterThan(0);
  });

  it('play_1 challenge is not unlocked with no history', () => {
    setup([]);
    const c = comp.challenges().find((c: any) => c.id === 'play_1');
    expect(c?.unlocked).toBe(false);
  });

  it('play_1 challenge is unlocked after playing 1 game', () => {
    setup([makeHistory('WIN')]);
    const c = comp.challenges().find((c: any) => c.id === 'play_1');
    expect(c?.unlocked).toBe(true);
  });

  it('win_1 challenge is unlocked with 1 win', () => {
    setup([makeHistory('WIN')], [], 1);
    const c = comp.challenges().find((c: any) => c.id === 'win_1');
    expect(c?.unlocked).toBe(true);
  });

  it('streak_3 challenge unlocked when maxWinStreak >= 3', () => {
    setup([], [], 3, 3);
    const c = comp.challenges().find((c: any) => c.id === 'streak_3');
    expect(c?.unlocked).toBe(true);
  });

  it('speed_win challenge unlocked when won in <= 10 turns', () => {
    setup([makeHistory('WIN', 8)]);
    const c = comp.challenges().find((c: any) => c.id === 'speed_win');
    expect(c?.unlocked).toBe(true);
  });

  it('speed_win challenge not unlocked when min turns > 10', () => {
    setup([makeHistory('WIN', 15)]);
    const c = comp.challenges().find((c: any) => c.id === 'speed_win');
    expect(c?.unlocked).toBe(false);
  });

  it('floatingXps starts empty', () => {
    setup();
    expect(comp.floatingXps()).toEqual([]);
  });
});
