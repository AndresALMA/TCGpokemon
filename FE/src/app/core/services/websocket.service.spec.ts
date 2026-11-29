import { fakeAsync, TestBed, tick } from '@angular/core/testing';
import { Client, IFrame, IMessage, StompSubscription } from '@stomp/stompjs';
import { calculateReconnectDelay, WebSocketService } from './websocket.service';
import { GameEvent, GameStateView } from '../../shared/models/game.model';

describe('WebSocketService', () => {
  let service: WebSocketService;
  let mockClient: MockStompClient;

  beforeEach(() => {
    mockClient = createMockClient();
    spyOn(TestableWebSocketService.prototype, 'createClient').and.callFake(
      () => mockClient as unknown as Client,
    );
    spyOn(console, 'warn');

    TestBed.configureTestingModule({ providers: [TestableWebSocketService] });
    service = TestBed.inject(TestableWebSocketService);
  });

  it('starts disconnected and transitions through reconnecting to connected', () => {
    expect(service.connectionState()).toBe('DISCONNECTED');

    service.connect('game-1', 'jwt-token');
    expect(service.connectionState()).toBe('RECONNECTING');
    expect(mockClient.activate).toHaveBeenCalledTimes(1);

    mockClient.onConnect?.({} as IFrame);
    expect(service.connectionState()).toBe('CONNECTED');
  });

  it('configures SockJS STOMP with bearer auth headers and heartbeat', () => {
    const rawService = TestBed.runInInjectionContext(() => new TestableWebSocketService());
    const client = rawService.exposeCreateClient('jwt-token');

    expect(client.connectHeaders).toEqual({ Authorization: 'Bearer jwt-token' });
    expect(client.heartbeatOutgoing).toBe(10000);
    expect(client.heartbeatIncoming).toBe(10000);
    expect(client.reconnectDelay).toBe(0);
  });

  it('subscribes a player to ONLY their filtered state topic (not the spectator base)', () => {
    service.connect('game-1', 'jwt-token');
    mockClient.onConnect?.({} as IFrame);

    const destinations = mockClient.subscribe.calls.allArgs().map(([destination]) => destination);
    // No base /topic/game/game-1/state — that spectator view (options null) would overwrite
    // the player's filtered view and freeze pending decisions.
    expect(destinations).toEqual([
      '/topic/game/game-1/state/jwt-token',
      '/topic/game/game-1/events',
      '/topic/game/game-1/chat',
      '/topic/game/game-1/emote',
      '/user/queue/errors',
    ]);
  });

  it('subscribes a spectator (no playerId) to the base state topic', () => {
    service.connect('game-1');
    mockClient.onConnect?.({} as IFrame);

    const destinations = mockClient.subscribe.calls.allArgs().map(([destination]) => destination);
    expect(destinations).toContain('/topic/game/game-1/state');
    expect(destinations).not.toContain('/topic/game/game-1/state/null');
  });

  it('updates state signal only when a valid GameStateView snapshot arrives', () => {
    service.connect('game-1', 'jwt-token');
    mockClient.onConnect?.({} as IFrame);

    const topic = '/topic/game/game-1/state/jwt-token';
    subscriptionCallback(topic)({ body: JSON.stringify(gameStateStub()) } as IMessage);
    expect(service.state()?.gameId).toBe('game-1');
    expect(service.state()?.turn).toBe(3);

    subscriptionCallback(topic)({ body: JSON.stringify({ gameId: 'game-1' }) } as IMessage);
    expect(service.state()?.turn).toBe(3);
    expect(console.warn).toHaveBeenCalled();
  });

  it('emits parsed GameEvent values and discards malformed event payloads', () => {
    const received: GameEvent[] = [];
    service.events$.subscribe((event) => received.push(event));
    service.connect('game-1', 'jwt-token');
    mockClient.onConnect?.({} as IFrame);

    subscriptionCallback('/topic/game/game-1/events')({
      body: JSON.stringify(cardPlayedEvent()),
    } as IMessage);
    subscriptionCallback('/topic/game/game-1/events')({
      body: JSON.stringify({ type: 'CARD_PLAYED' }),
    } as IMessage);

    expect(received).toEqual([cardPlayedEvent()]);
    expect(console.warn).toHaveBeenCalled();
  });

  it('emits private queue error messages from JSON or plain text bodies', () => {
    const received: string[] = [];
    service.errors$.subscribe((message) => received.push(message));
    service.connect('game-1', 'jwt-token');
    mockClient.onConnect?.({} as IFrame);

    const errors = subscriptionCallback('/user/queue/errors');
    errors({ body: JSON.stringify({ error: 'Invalid target' }) } as IMessage);
    errors({ body: JSON.stringify({ message: 'Not your turn' }) } as IMessage);
    errors({ body: 'Plain server error' } as IMessage);

    expect(received).toEqual(['Invalid target', 'Not your turn', 'Plain server error']);
  });

  it('calculates exponential reconnect backoff and caps the delay at 30 seconds', () => {
    expect([1, 2, 3, 4, 5, 6, 7].map(calculateReconnectDelay)).toEqual([
      1000, 2000, 4000, 8000, 16000, 30000, 30000,
    ]);
  });

  it('uses exponential reconnect backoff for retry attempts', fakeAsync(() => {
    service.connect('game-1', 'jwt-token');
    mockClient.onConnect?.({} as IFrame);
    expect(service.connectionState()).toBe('CONNECTED');

    mockClient.onWebSocketClose?.({} as CloseEvent);
    expect(service.connectionState()).toBe('RECONNECTING');
    tick(999);
    expect(mockClient.activate).toHaveBeenCalledTimes(1);
    tick(1);
    expect(mockClient.activate).toHaveBeenCalledTimes(2);

    mockClient.onWebSocketClose?.({} as CloseEvent);
    tick(2000);
    expect(mockClient.activate).toHaveBeenCalledTimes(3);

    mockClient.onWebSocketClose?.({} as CloseEvent);
    tick(4000);
    expect(mockClient.activate).toHaveBeenCalledTimes(4);

    mockClient.onWebSocketClose?.({} as CloseEvent);
    tick(8000);
    expect(mockClient.activate).toHaveBeenCalledTimes(5);

    mockClient.onWebSocketClose?.({} as CloseEvent);
    tick(16000);
    expect(mockClient.activate).toHaveBeenCalledTimes(6);
  }));

  it('transitions to disconnected after the retry budget is exhausted', fakeAsync(() => {
    service.connect('game-1', 'jwt-token');
    mockClient.onConnect?.({} as IFrame);

    for (const delay of [1000, 2000, 4000, 8000, 16000]) {
      mockClient.onWebSocketClose?.({} as CloseEvent);
      tick(delay);
    }

    mockClient.onWebSocketClose?.({} as CloseEvent);
    expect(service.connectionState()).toBe('DISCONNECTED');
  }));

  it('does not reconnect after manual disconnect', fakeAsync(() => {
    service.connect('game-1', 'jwt-token');
    mockClient.onConnect?.({} as IFrame);

    service.disconnect();
    mockClient.onWebSocketClose?.({} as CloseEvent);
    tick(30000);

    expect(service.connectionState()).toBe('DISCONNECTED');
    expect(mockClient.deactivate).toHaveBeenCalledTimes(1);
    expect(mockClient.activate).toHaveBeenCalledTimes(1);
  }));

  function subscriptionCallback(destination: string): (message: IMessage) => void {
    const args = mockClient.subscribe.calls.allArgs().find(([current]) => current === destination);
    expect(args).toBeDefined();
    return args?.[1] as (message: IMessage) => void;
  }
});

class TestableWebSocketService extends WebSocketService {
  override createClient(authToken?: string): Client {
    return super.createClient(authToken);
  }

  exposeCreateClient(authToken?: string): Client {
    return super.createClient(authToken);
  }
}

interface MockStompClient {
  onConnect?: (frame: IFrame) => void;
  onWebSocketClose?: (event: CloseEvent) => void;
  onStompError?: (frame: IFrame) => void;
  activate: jasmine.Spy;
  deactivate: jasmine.Spy;
  subscribe: jasmine.Spy<
    (destination: string, callback: (message: IMessage) => void) => StompSubscription
  >;
  publish: jasmine.Spy;
  connected: boolean;
}

function createMockClient(): MockStompClient {
  return {
    activate: jasmine.createSpy('activate'),
    deactivate: jasmine.createSpy('deactivate'),
    subscribe: jasmine
      .createSpy('subscribe')
      .and.returnValue({ id: 'sub-1', unsubscribe: jasmine.createSpy('unsubscribe') }),
    publish: jasmine.createSpy('publish'),
    connected: false,
  };
}

function gameStateStub(): GameStateView {
  return {
    gameId: 'game-1',
    status: 'ACTIVE',
    turnPhase: 'MAIN',
    turn: 3,
    currentPlayerId: 'p1',
    gameOver: false,
    winnerId: null,
    viewerId: 'p1',
    stadium: null,
    pendingDecision: null,
    player1: {
      playerId: 'p1',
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
      playerId: 'p2',
      playerName: 'Bob',
      firstPlayer: false,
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
        hasPlayedFirstTurn: false,
      },
    },
  };
}

function cardPlayedEvent(): GameEvent {
  return {
    type: 'CARD_PLAYED',
    gameId: 'game-1',
    playerId: 'p1',
    turn: 1,
    timestamp: '2026-01-01T00:00:00Z',
    cardId: 'xy1-1',
    cardName: 'Bulbasaur',
  };
}
