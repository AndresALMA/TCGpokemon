import { TestBed } from '@angular/core/testing';
import { provideHttpClient } from '@angular/common/http';
import { provideHttpClientTesting, HttpTestingController } from '@angular/common/http/testing';
import { GameService } from './game.service';
import { API } from '../constants/api';
import { GameAction, GameEvent, GameStateView, ReconnectResponse } from '../../shared/models/game.model';

describe('GameService', () => {
  let service: GameService;
  let http: HttpTestingController;

  beforeEach(() => {
    TestBed.configureTestingModule({
      providers: [provideHttpClient(), provideHttpClientTesting(), GameService],
    });
    service = TestBed.inject(GameService);
    http = TestBed.inject(HttpTestingController);
  });

  afterEach(() => http.verify());

  describe('quickMatch', () => {
    it('sends correct payload with playerId and deckId', () => {
      service.quickMatch(1, 42).subscribe();
      const req = http.expectOne(API.games.matchmaking);
      expect(req.request.method).toBe('POST');
      expect(req.request.body).toEqual({ playerId: 1, deckId: 42 });
      req.flush({ ...gameStateStub(), gameId: 'game-99' });
    });

    it('does NOT use player1Id/player2Id in the body', () => {
      service.quickMatch(1, 42).subscribe();
      const req = http.expectOne(API.games.matchmaking);
      expect(req.request.body['player1Id']).toBeUndefined();
      expect(req.request.body['player2Id']).toBeUndefined();
      req.flush({ ...gameStateStub(), gameId: 'game-99' });
    });
  });

  describe('join', () => {
    it('posts to the join URL and validates the returned game state', () => {
      let result: GameStateView | undefined;

      service.join('game-123', { player2Id: 2, deckId2: 20 }).subscribe((state) => (result = state));

      const req = http.expectOne(API.games.join('game-123'));
      expect(req.request.method).toBe('POST');
      expect(req.request.body).toEqual({ player2Id: 2, deckId2: 20 });
      req.flush(gameStateStub());

      expect(result!.gameId).toBe('game-123');
      expect(result!.player2!.playerId).toBe('2');
    });
  });

  describe('executeAction', () => {
    it('posts to the correct actions URL', () => {
      const action: GameAction = { type: 'ATTACK', playerId: 'p1', attackIndex: 0 };
      service.executeAction('game-123', action).subscribe();
      const req = http.expectOne(API.games.actions('game-123'));
      expect(req.request.method).toBe('POST');
      expect(req.request.body).toEqual(action);
      req.flush(gameStateStub());
    });
  });

  describe('reconnect', () => {
    it('returns a typed ReconnectResponse', () => {
      const stub: ReconnectResponse = {
        state: {
          gameId: 'game-123',
          status: 'ACTIVE',
          turnPhase: 'MAIN',
          turn: 5,
          currentPlayerId: '1',
          gameOver: false,
          winnerId: null,
          viewerId: '1',
          stadium: null,
          pendingDecision: null,
          player1: {
            playerId: '1', playerName: 'Alice', firstPlayer: true,
            handCount: 5, hand: null, deckCount: 40, prizeCount: 4,
            discardPile: [], active: null, bench: [],
            turnFlags: { usedSupporterThisTurn: false, attachedEnergyThisTurn: false, retreatUsedThisTurn: false, hasPlayedFirstTurn: true },
          },
          player2: {
            playerId: '2', playerName: 'Bob', firstPlayer: false,
            handCount: 4, hand: null, deckCount: 41, prizeCount: 4,
            discardPile: [], active: null, bench: [],
            turnFlags: { usedSupporterThisTurn: false, attachedEnergyThisTurn: false, retreatUsedThisTurn: false, hasPlayedFirstTurn: false },
          },
        },
        missedActions: [],
      };

      let result: ReconnectResponse | undefined;
      service.reconnect('game-123', 1).subscribe((r) => (result = r));

      const req = http.expectOne((r) => r.url === API.games.reconnect('game-123'));
      expect(req.request.method).toBe('GET');
      expect(req.request.params.get('playerId')).toBe('1');
      req.flush(stub);

      expect(result).toBeDefined();
      expect(result!.state.gameId).toBe('game-123');
      expect(result!.missedActions).toEqual([]);
    });

    it('rejects malformed reconnect payloads', () => {
      let error: unknown;

      service.reconnect('game-123', 1).subscribe({ error: (err) => (error = err) });

      const req = http.expectOne((r) => r.url === API.games.reconnect('game-123'));
      req.flush({ state: { gameId: 'game-123', status: 'BROKEN' }, missedActions: [] });

      expect(error).toBeDefined();
    });
  });

  describe('getLog', () => {
    it('calls /games/:id/log with GET', () => {
      service.getLog('game-1').subscribe();
      const req = http.expectOne(API.games.log('game-1'));
      expect(req.request.method).toBe('GET');
      req.flush([]);
    });

    it('returns typed GameEvent values from the REST log', () => {
      const stub: GameEvent[] = [
        cardPlayedEvent({ cardName: 'Bulbasaur' }),
        cardPlayedEvent({ cardId: 'xy1-2', cardName: 'Ivysaur', timestamp: '2026-01-01T00:00:01Z' }),
        {
          type: 'ATTACKED',
          gameId: 'game-1',
          playerId: 'p2',
          turn: 5,
          timestamp: '2026-01-01T00:05:00Z',
          attackerCardId: 'xy1-3',
          attackName: 'Vine Whip',
          defenderCardId: 'xy1-4',
        },
      ];
      let result: GameEvent[] | undefined;
      service.getLog('game-1').subscribe((r) => (result = r));
      http.expectOne(API.games.log('game-1')).flush(stub);
      expect(result).toEqual(stub);
      expect(result!.length).toBe(3);
      expect(result![0].type).toBe('CARD_PLAYED');
      expect(result![1].type).toBe('CARD_PLAYED');
      expect(result![2].type).toBe('ATTACKED');
    });

    it('rejects malformed REST log events', () => {
      let error: unknown;
      service.getLog('game-1').subscribe({ error: (err) => (error = err) });
      http.expectOne(API.games.log('game-1')).flush([{ type: 'CARD_PLAYED' }]);
      expect(error).toBeDefined();
    });

    it('returns an empty array when there are no events', () => {
      let result: GameEvent[] | undefined;
      service.getLog('game-1').subscribe((r) => (result = r));
      http.expectOne(API.games.log('game-1')).flush([]);
      expect(result).toEqual([]);
    });
  });
  describe('getAll', () => {
    it('calls GET /games and parses list of GameSummary', () => {
      let result: any[] | undefined;
      service.getAll('ACTIVE').subscribe((res) => (result = res));

      const req = http.expectOne((r) => r.url === API.games.base && r.params.get('status') === 'ACTIVE');
      expect(req.request.method).toBe('GET');

      const mockResponse = [
        {
          gameId: 'game-123',
          player1Id: 1,
          player2Id: null,
          status: 'WAITING',
          createdAt: '2026-06-06T14:14:40-03:00',
        },
      ];
      req.flush(mockResponse);

      expect(result).toBeDefined();
      expect(result!.length).toBe(1);
      expect(result![0].gameId).toBe('game-123');
    });

    it('works without status parameter', () => {
      service.getAll().subscribe();
      const req = http.expectOne((r) => r.url === API.games.base);
      expect(req.request.params.has('status')).toBe(false);
      req.flush([]);
    });
  });

  describe('getState', () => {
    it('calls GET /games/:id with viewerId and returns state', () => {
      let result: GameStateView | undefined;
      service.getState('game-123', 1).subscribe((res) => (result = res));

      const req = http.expectOne((r) => r.url === API.games.byId('game-123') && r.params.get('viewerId') === '1');
      expect(req.request.method).toBe('GET');
      req.flush(gameStateStub());

      expect(result).toBeDefined();
      expect(result!.gameId).toBe('game-123');
    });
  });

  describe('create', () => {
    it('calls POST /games with payload and returns game summary', () => {
      let result: any | undefined;
      service.create({ player1Id: 1, deckId1: 10 }).subscribe((res) => (result = res));

      const req = http.expectOne(API.games.base);
      expect(req.request.method).toBe('POST');
      expect(req.request.body).toEqual({ player1Id: 1, deckId1: 10 });

      const mockResponse = {
        gameId: 'game-123',
        player1Id: 1,
        player2Id: null,
        status: 'WAITING',
        createdAt: '2026-06-06T14:14:40-03:00',
      };
      req.flush(mockResponse);

      expect(result).toBeDefined();
      expect(result.gameId).toBe('game-123');
    });
  });

  describe('abandon', () => {
    it('calls DELETE /games/:id with playerId', () => {
      service.abandon('game-123', 1).subscribe();

      const req = http.expectOne((r) => r.url === API.games.byId('game-123') && r.params.get('playerId') === '1');
      expect(req.request.method).toBe('DELETE');
      req.flush(null);
    });
  });

  describe('getHistory', () => {
    it('calls GET /games/history with playerId and returns GameHistory list', () => {
      let result: any[] | undefined;
      service.getHistory(1).subscribe((res) => (result = res));

      const req = http.expectOne((r) => r.url === API.games.history && r.params.get('playerId') === '1');
      expect(req.request.method).toBe('GET');

      const mockResponse = [
        {
          gameId: 'game-123',
          player1Name: 'Alice',
          player2Name: 'Bob',
          winnerName: 'Alice',
          createdAt: '2026-01-01',
        },
      ];
      req.flush(mockResponse);

      expect(result).toEqual(mockResponse);
    });
  });
});

function gameStateStub(): GameStateView {
  return {
    gameId: 'game-123',
    status: 'ACTIVE',
    turnPhase: 'MAIN',
    turn: 5,
    currentPlayerId: '1',
    gameOver: false,
    winnerId: null,
    viewerId: '1',
    stadium: null,
    pendingDecision: null,
    player1: {
      playerId: '1',
      playerName: 'Alice',
      firstPlayer: true,
      handCount: 5,
      hand: null,
      deckCount: 40,
      prizeCount: 4,
      discardPile: [],
      active: null,
      bench: [],
      turnFlags: {
        usedSupporterThisTurn: false,
        attachedEnergyThisTurn: false,
        retreatUsedThisTurn: false,
        hasPlayedFirstTurn: true,
      },
    },
    player2: {
      playerId: '2',
      playerName: 'Bob',
      firstPlayer: false,
      handCount: 4,
      hand: null,
      deckCount: 41,
      prizeCount: 4,
      discardPile: [],
      active: null,
      bench: [],
      turnFlags: {
        usedSupporterThisTurn: false,
        attachedEnergyThisTurn: false,
        retreatUsedThisTurn: false,
        hasPlayedFirstTurn: false,
      },
    },
  };
}

function cardPlayedEvent(overrides: Partial<GameEvent> = {}): GameEvent {
  return {
    type: 'CARD_PLAYED',
    gameId: 'game-1',
    playerId: 'p1',
    turn: 1,
    timestamp: '2026-01-01T00:00:00Z',
    cardId: 'xy1-1',
    cardName: 'Bulbasaur',
    ...overrides,
  } as GameEvent;
}
