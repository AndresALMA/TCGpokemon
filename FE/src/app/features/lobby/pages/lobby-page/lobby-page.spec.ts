import { ComponentFixture, TestBed } from '@angular/core/testing';
import { LobbyPage } from './lobby-page';
import { provideRouter, Router } from '@angular/router';
import { GameService } from '../../../../core/services/game.service';
import { DeckService } from '../../../../core/services/deck.service';
import { BattlePassService } from '../../../../core/services/battle-pass.service';
import { SessionService } from '../../../../core/services/session.service';
import { Title } from '@angular/platform-browser';
import { NEVER, of, throwError } from 'rxjs';
import { GameSummary, GameHistory, GameStateView } from '../../../../shared/models/game.model';
import { Deck } from '../../../../shared/models/deck.model';
import { signal } from '@angular/core';

describe('LobbyPage', () => {
  let component: LobbyPage;
  let fixture: ComponentFixture<LobbyPage>;
  let mockGameService: jasmine.SpyObj<GameService>;
  let mockDeckService: jasmine.SpyObj<DeckService>;
  let mockBattlePassService: jasmine.SpyObj<BattlePassService>;
  let mockSessionService: jasmine.SpyObj<SessionService>;
  let router: Router;

  const samplePlayer = { id: '42', username: 'AshKetchum', email: 'ash@pallet.com' };
  const sampleDeck: Deck = { id: 1, name: 'Fuego', playerId: 42, isPublic: false, cards: [] };

  beforeEach(async () => {
    // XP/level computations read from localStorage — keep them deterministic.
    localStorage.clear();

    mockGameService = jasmine.createSpyObj('GameService', [
      'getAll', 'getHistory', 'create', 'quickMatch', 'join', 'joinByCode', 'abandon',
      'getActiveGameForPlayer',
    ]);
    mockDeckService = jasmine.createSpyObj('DeckService', ['getByPlayer', 'createRandom', 'delete']);

    // BattlePassService signal-based properties mock
    mockBattlePassService = jasmine.createSpyObj('BattlePassService', ['syncHistory'], {
      currentLevel: signal(5),
      xpProgress: signal(50),
    });

    // SessionService signal-based properties mock
    mockSessionService = jasmine.createSpyObj('SessionService', ['clearPlayer'], {
      currentPlayer: signal(samplePlayer),
    });

    mockGameService.getAll.and.returnValue(of([]));
    mockGameService.getHistory.and.returnValue(of([]));
    mockGameService.getActiveGameForPlayer.and.returnValue(of(null));
    mockDeckService.getByPlayer.and.returnValue(of([sampleDeck]));

    await TestBed.configureTestingModule({
      imports: [LobbyPage],
      providers: [
        { provide: GameService, useValue: mockGameService },
        { provide: DeckService, useValue: mockDeckService },
        { provide: BattlePassService, useValue: mockBattlePassService },
        { provide: SessionService, useValue: mockSessionService },
        Title,
        provideRouter([]),
      ],
    }).compileComponents();

    router = TestBed.inject(Router);
    spyOn(router, 'navigate');

    fixture = TestBed.createComponent(LobbyPage);
    component = fixture.componentInstance;
    fixture.detectChanges();
  });

  it('should create the lobby component', () => {
    expect(component).toBeTruthy();
  });

  it('should load decks on init', () => {
    expect(mockDeckService.getByPlayer).toHaveBeenCalledWith(42);
    expect(component.decks().length).toBe(1);
    expect(component.decks()[0].name).toBe('Fuego');
    expect(component.selectedDeckId()).toBe(1); // Auto-selects the first deck
  });

  it('should calculate wins, total XP and level correctly based on history', () => {
    const history: GameHistory[] = [
      { gameId: 'g1', opponentId: 99, result: 'WIN', turn: 8, playedAt: '', deckId: 1 },
      { gameId: 'g2', opponentId: 99, result: 'LOSS', turn: 6, playedAt: '', deckId: 1 },
    ];
    component.history.set(history);

    // XP: 2 games played * 100 + 1 win * 150 = 350
    expect(component.wins()).toBe(1);
    expect(component.totalXp()).toBe(350);
    expect(component.level()).toBe(4); // levelInfo() accumulation for 350 XP
  });

  it('should open and close the modes selection modal', () => {
    component.selectedDeckId.set(1);
    expect(component.showModal()).toBeFalse();
    component.openModal();
    expect(component.showModal()).toBeTrue();
    component.closeModal();
    expect(component.showModal()).toBeFalse();
  });

  it('should handle private room creation successfully', () => {
    const pendingGame: GameSummary = {
      gameId: 'game-uuid-1',
      status: 'WAITING',
      player1Id: 42,
      player2Id: null,
      createdAt: '',
      roomCode: 'ROOM42',
    };
    mockGameService.create.and.returnValue(of(pendingGame));

    component.selectedDeckId.set(1);
    component.createPrivateRoom();

    expect(mockGameService.create).toHaveBeenCalledWith({ player1Id: 42, deckId1: 1, isPrivate: true });
    expect(router.navigate).toHaveBeenCalledWith(['/lobby/waiting', 'game-uuid-1'], {
      queryParams: { mode: 'private', code: 'ROOM42' },
    });
  });

  it('should join game by room code successfully', () => {
    const game = { gameId: 'game-123', status: 'ACTIVE' } as unknown as GameStateView;
    mockGameService.joinByCode.and.returnValue(of(game));

    component.selectedDeckId.set(1);
    component.joinCodeInput.set('ROOM42');
    component.joinByCode();

    expect(mockGameService.joinByCode).toHaveBeenCalledWith({ roomCode: 'ROOM42', player2Id: 42, deckId2: 1 });
    expect(router.navigate).toHaveBeenCalledWith(['/game', 'game-123']);
  });

  it('should set error message when joinByCode fails', () => {
    mockGameService.joinByCode.and.returnValue(throwError(() => ({ error: { message: 'Sala llena' } })));

    component.selectedDeckId.set(1);
    component.joinCodeInput.set('ROOM42');
    component.joinByCode();

    expect(component.error()).toBe('Código inválido o sala no disponible (Sala llena)');
    expect(component.joiningByCode()).toBeFalse();
  });

  // -------------------- startQuickMatch error signal reset --------------------

  it('startQuickMatch — clears stale error before request', () => {
    component.error.set('old error');
    component.selectedDeckId.set(1);
    mockGameService.quickMatch.and.returnValue(NEVER);

    component.startQuickMatch();

    expect(component.error()).toBe('');
  });

  it('startQuickMatch — on success, no error is shown', () => {
    const game = { gameId: 'g1', status: 'WAITING' } as unknown as GameStateView;
    component.selectedDeckId.set(1);
    mockGameService.quickMatch.and.returnValue(of(game));

    component.startQuickMatch();

    expect(component.error()).toBe('');
  });

  it('startQuickMatch — on server error, shows new error only (not stale)', () => {
    component.error.set('old error');
    component.selectedDeckId.set(1);
    mockGameService.quickMatch.and.returnValue(
      throwError(() => ({ error: { message: 'deck invalid' } })),
    );

    component.startQuickMatch();

    expect(component.error()).not.toContain('old error');
    expect(component.error()).toContain('deck invalid');
  });

  // -------------------- quickMatch (regression guard) --------------------

  it('quickMatch — clears error before request (regression guard)', () => {
    component.error.set('stale error');
    component.selectedDeckId.set(1);
    mockGameService.quickMatch.and.returnValue(NEVER);

    component.quickMatch();

    expect(component.error()).toBe('');
  });

  it('quickMatch — sets error when no deck selected', () => {
    component.selectedDeckId.set(null);
    component.quickMatch();
    expect(component.error()).toContain('mazo');
  });

  it('quickMatch — navigates to waiting room on WAITING status', () => {
    const state = { gameId: 'g1', status: 'WAITING' } as unknown as GameStateView;
    component.selectedDeckId.set(1);
    mockGameService.quickMatch.and.returnValue(of(state));
    component.quickMatch();
    expect(router.navigate).toHaveBeenCalledWith(['/lobby/waiting', 'g1'], { queryParams: { mode: 'auto' } });
  });

  it('quickMatch — navigates to game on ACTIVE status', () => {
    const state = { gameId: 'g2', status: 'ACTIVE' } as unknown as GameStateView;
    component.selectedDeckId.set(1);
    mockGameService.quickMatch.and.returnValue(of(state));
    component.quickMatch();
    expect(router.navigate).toHaveBeenCalledWith(['/game', 'g2']);
  });

  it('quickMatch — shows error on failure', () => {
    component.selectedDeckId.set(1);
    mockGameService.quickMatch.and.returnValue(throwError(() => ({ error: { message: 'deck not valid' } })));
    component.quickMatch();
    expect(component.error()).toContain('deck not valid');
    expect(component.matchmaking()).toBe(false);
  });

  it('startQuickMatch — sets error when no deck selected', () => {
    component.selectedDeckId.set(null);
    component.startQuickMatch();
    expect(component.error()).toContain('mazo');
  });

  it('startQuickMatch — navigates to game on ACTIVE status', () => {
    const game = { gameId: 'g3', status: 'ACTIVE' } as unknown as GameStateView;
    component.selectedDeckId.set(1);
    mockGameService.quickMatch.and.returnValue(of(game));
    component.startQuickMatch();
    expect(router.navigate).toHaveBeenCalledWith(['/game', 'g3']);
  });

  it('openModal — does nothing when no deck selected', () => {
    component.selectedDeckId.set(null);
    component.openModal();
    expect(component.showModal()).toBe(false);
  });

  it('createPrivateRoom — does nothing when no deck selected', () => {
    component.selectedDeckId.set(null);
    component.createPrivateRoom();
    expect(mockGameService.create).not.toHaveBeenCalled();
  });

  it('createPrivateRoom — shows error on failure', () => {
    mockGameService.create.and.returnValue(throwError(() => new Error('server error')));
    component.selectedDeckId.set(1);
    component.createPrivateRoom();
    expect(component.error()).toContain('sala privada');
  });

  it('deleteDeck — removes deck from list on success', () => {
    mockDeckService.delete = jasmine.createSpy().and.returnValue(of({}));
    component.decks.set([{ id: 1, name: 'Fuego', playerId: 42, isPublic: false, cards: [] }]);
    component.selectedDeckId.set(1);
    component.deleteDeck(1);
    expect(component.decks().length).toBe(0);
    expect(component.selectedDeckId()).toBeNull();
  });

  it('deleteDeck — sets error on failure', () => {
    mockDeckService.delete = jasmine.createSpy().and.returnValue(throwError(() => new Error('fail')));
    component.decks.set([{ id: 1, name: 'Fuego', playerId: 42, isPublic: false, cards: [] }]);
    component.deleteDeck(1);
    expect(component.error()).toContain('eliminar');
  });

  it('createRandomDeck — adds deck and selects it on success', () => {
    const newDeck = { id: 99, name: 'Random', playerId: 42, isPublic: false, cards: [] };
    mockDeckService.createRandom = jasmine.createSpy().and.returnValue(of(newDeck));
    component.createRandomDeck();
    expect(component.decks().some((d) => d.id === 99)).toBe(true);
    expect(component.selectedDeckId()).toBe(99);
  });

  it('createRandomDeck — shows error on failure', () => {
    mockDeckService.createRandom = jasmine.createSpy().and.returnValue(
      throwError(() => ({ status: 500, error: { message: 'db error' } }))
    );
    component.createRandomDeck();
    expect(component.error()).toContain('500');
  });

  it('joinGame — sets error when no deck selected', () => {
    component.selectedDeckId.set(null);
    component.joinGame('g1');
    expect(component.error()).toContain('mazo');
  });

  it('joinGame — navigates to game on success', () => {
    const game = { gameId: 'gX' } as any;
    mockGameService.join.and.returnValue(of(game));
    component.selectedDeckId.set(1);
    component.joinGame('gX');
    expect(router.navigate).toHaveBeenCalledWith(['/game', 'gX']);
  });

  it('joinGame — shows error on failure', () => {
    mockGameService.join.and.returnValue(throwError(() => new Error('fail')));
    component.selectedDeckId.set(1);
    component.joinGame('gX');
    expect(component.error()).toContain('unir');
  });

  it('abandonGame — removes game from list on success', () => {
    const game: GameSummary = { gameId: 'g1', status: 'ACTIVE', player1Id: 42, player2Id: null, createdAt: '' };
    component.activeGames.set([game]);
    mockGameService.abandon.and.returnValue(of(undefined as void));
    component.abandonGame('g1');
    expect(component.activeGames().length).toBe(0);
    expect(component.abandoningGameId()).toBeNull();
  });

  it('abandonGame — shows error on failure', () => {
    mockGameService.abandon.and.returnValue(throwError(() => new Error('fail')));
    component.abandonGame('g1');
    expect(component.error()).toContain('abandonar');
  });

  it('waitingTime — returns seconds when diff < 60', () => {
    const now = new Date().toISOString();
    expect(component.waitingTime(now)).toMatch(/^\d+s$/);
  });

  it('waitingTime — returns minutes when diff >= 60', () => {
    const old = new Date(Date.now() - 90000).toISOString();
    expect(component.waitingTime(old)).toMatch(/^\d+min$/);
  });

  it('joinByCode — does nothing when no code or no deckId', () => {
    component.selectedDeckId.set(null);
    component.joinCodeInput.set('');
    component.joinByCode();
    expect(mockGameService.joinByCode).not.toHaveBeenCalled();
  });

  it('totalXp — includes claimed challenges XP', () => {
    localStorage.setItem('claimed_challenges', JSON.stringify(['play_1']));
    component.claimedChallenges.set(['play_1']);
    // 0 games + play_1 XP = 100
    expect(component.totalXp()).toBeGreaterThanOrEqual(100);
  });

  it('level reaches 20 at very high XP', () => {
    // Set massive XP to hit level 20
    localStorage.setItem('shop_purchased_xp', '99999');
    component.history.set([]);
    expect(component.levelInfo().level).toBe(20);
    localStorage.removeItem('shop_purchased_xp');
  });

  it('ngOnDestroy clears interval', () => {
    const clearSpy = spyOn(window, 'clearInterval');
    component.ngOnDestroy();
    expect(clearSpy).toHaveBeenCalled();
  });
});
