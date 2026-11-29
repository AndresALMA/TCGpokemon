import { TestBed } from '@angular/core/testing';
import { provideHttpClient } from '@angular/common/http';
import { provideHttpClientTesting, HttpTestingController } from '@angular/common/http/testing';
import { ActivatedRoute, Router } from '@angular/router';
import { Title } from '@angular/platform-browser';
import { NO_ERRORS_SCHEMA, signal, WritableSignal } from '@angular/core';
import { Subject, of } from 'rxjs';

import { GamePage } from './game-page';
import { WebSocketService } from '../../../../core/services/websocket.service';
import { GameService } from '../../../../core/services/game.service';
import { SessionService } from '../../../../core/services/session.service';
import { ToastService } from '../../../../core/services/toast.service';
import { ActionLogService } from '../../../../core/services/action-log.service';
import { PetService } from '../../../../core/services/pet.service';
import { GameStateView, TrainerCard } from '../../../../shared/models/game.model';

// ── Shared test state builder ─────────────────────────────────

function buildGameState(overrides: Partial<GameStateView> = {}): GameStateView {
  return {
    gameId: 'game-test',
    status: 'ACTIVE',
    turnPhase: 'MAIN',
    turn: 1,
    currentPlayerId: '42',
    gameOver: false,
    winnerId: null,
    viewerId: '42',
    stadium: null,
    pendingDecision: null,
    player1: {
      playerId: '42',
      playerName: 'Alice',
      firstPlayer: true,
      handCount: 5,
      hand: [],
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
      playerId: '99',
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
    ...overrides,
  };
}

function buildTrainerCard(overrides: Partial<TrainerCard> = {}): TrainerCard {
  return {
    id: 'trainer-1',
    name: 'Trainer',
    supertype: 'Trainer',
    rarity: 'Common',
    setName: 'Test Set',
    setCode: 'test',
    artist: '',
    imageUrl: '',
    subtypes: ['Item'],
    rules: [],
    trainerType: 'ITEM',
    ...overrides,
  };
}

// ── Factory helpers ────────────────────────────────────────────

function buildMockWS(
  overrides: Partial<{
    state: WritableSignal<GameStateView | null>;
    events$: Subject<any>;
    errors$: Subject<string>;
    chat$: Subject<any>;
    connectionState: WritableSignal<'DISCONNECTED' | 'CONNECTED' | 'RECONNECTING'>;
  }> = {},
) {
  const stateSignal = overrides.state ?? signal<GameStateView | null>(null);
  const events$ = overrides.events$ ?? new Subject<any>();
  const errors$ = overrides.errors$ ?? new Subject<string>();
  const chat$ = overrides.chat$ ?? new Subject<any>();
  const emotes$ = new Subject<any>();
  return {
    state: stateSignal,
    events$: events$.asObservable(),
    errors$: errors$.asObservable(),
    chat$: chat$.asObservable(),
    emotes$: emotes$.asObservable(),
    connectionState:
      overrides.connectionState ??
      signal<'DISCONNECTED' | 'CONNECTED' | 'RECONNECTING'>('DISCONNECTED'),
    connect: jasmine.createSpy('connect'),
    disconnect: jasmine.createSpy('disconnect'),
    sendChat: jasmine.createSpy('sendChat'),
    sendEmote: jasmine.createSpy('sendEmote'),
    _events$: events$,
    _errors$: errors$,
    _chat$: chat$,
    _emotes$: emotes$,
  };
}

function buildMockGameService() {
  return {
    getState: jasmine.createSpy('getState').and.returnValue(of(buildGameState())),
    executeAction: jasmine.createSpy('executeAction').and.returnValue(of(buildGameState())),
    getChatHistory: jasmine.createSpy('getChatHistory').and.returnValue(of([])),
  };
}

function buildMockSession(playerId = 42) {
  return { currentPlayer: signal({ id: playerId, name: 'Alice' }) };
}

function buildMockRoute(gameId = 'game-test') {
  return { snapshot: { paramMap: { get: () => gameId } } };
}

// ── Test suite ─────────────────────────────────────────────────

describe('GamePage', () => {
  let mockWS: ReturnType<typeof buildMockWS>;
  let mockGameService: ReturnType<typeof buildMockGameService>;
  let mockSession: ReturnType<typeof buildMockSession>;
  let http: HttpTestingController;

  beforeEach(() => {
    mockGameService = buildMockGameService();
  });

  async function createComponent(wsOverrides?: Parameters<typeof buildMockWS>[0]) {
    mockWS = buildMockWS(wsOverrides);
    mockSession = buildMockSession(42);

    await TestBed.configureTestingModule({
      imports: [GamePage],
      schemas: [NO_ERRORS_SCHEMA],
      providers: [
        provideHttpClient(),
        provideHttpClientTesting(),
        { provide: WebSocketService, useValue: mockWS },
        { provide: GameService, useValue: mockGameService },
        { provide: SessionService, useValue: mockSession },
        {
          provide: PetService,
          useValue: { getActivePet: jasmine.createSpy().and.returnValue(of(null)) },
        },
        { provide: ToastService, useValue: { push: jasmine.createSpy(), toasts: signal([]) } },
        {
          provide: ActionLogService,
          useValue: {
            clear: jasmine.createSpy(),
            addEvent: jasmine.createSpy(),
            messageForEvent: jasmine.createSpy().and.returnValue(''),
            personalizedMessageForEvent: jasmine.createSpy().and.returnValue(null),
            items: signal([]),
          },
        },
        { provide: ActivatedRoute, useValue: buildMockRoute('game-test') },
        { provide: Router, useValue: { navigate: jasmine.createSpy() } },
        { provide: Title, useValue: { setTitle: jasmine.createSpy() } },
      ],
    }).compileComponents();

    http = TestBed.inject(HttpTestingController);
    const fixture = TestBed.createComponent(GamePage);
    return fixture;
  }

  afterEach(() => {
    if (http) http.verify();
  });

  describe('should_connectWebSocket_onInit', () => {
    it('calls WebSocketService.connect with the correct gameId and playerId on init', async () => {
      const fixture = await createComponent();
      fixture.componentInstance.ngOnInit();
      expect(mockWS.connect).toHaveBeenCalledWith('game-test', '42');
    });
  });

  describe('should_disconnectWebSocket_onDestroy', () => {
    it('calls WebSocketService.disconnect on ngOnDestroy', async () => {
      const fixture = await createComponent();
      fixture.componentInstance.ngOnInit();
      fixture.componentInstance.ngOnDestroy();
      expect(mockWS.disconnect).toHaveBeenCalled();
    });
  });

  describe('should_updateGameState_whenWebSocketEmitsState', () => {
    it('updates state() signal when WS state signal changes', async () => {
      const wsState = signal<GameStateView | null>(null);
      const fixture = await createComponent({ state: wsState });
      fixture.componentInstance.ngOnInit();

      expect(fixture.componentInstance.state()?.turn).toBe(1);

      const emitted = buildGameState({ turn: 7 });
      wsState.set(emitted);
      TestBed.flushEffects();

      // After WS signal updates, state should reflect the new value (turn: 7)
      expect(fixture.componentInstance.state()!.turn).toBe(7);
      expect(fixture.componentInstance.state()!.gameId).toBe('game-test');
    });
  });

  describe('should_dispatchAction_whenEndTurnCalled', () => {
    it('calls GameService.executeAction with END_TURN action when endTurn() is invoked', async () => {
      const fixture = await createComponent();
      fixture.componentInstance.ngOnInit();

      // Set a state so gameId is populated
      fixture.componentInstance.gameId.set('game-test');

      fixture.componentInstance.endTurn();

      expect(mockGameService.executeAction).toHaveBeenCalledWith(
        'game-test',
        jasmine.objectContaining({ type: 'END_TURN', playerId: '42' }),
      );
    });
  });

  describe('should_dispatchAction_whenPendingDecisionResolved', () => {
    it('sends RESOLVE_SELECTION with selectedCardId', async () => {
      const fixture = await createComponent();
      fixture.componentInstance.ngOnInit();
      fixture.componentInstance.gameId.set('game-test');

      fixture.componentInstance.resolveSelection('xy1-1');

      expect(mockGameService.executeAction).toHaveBeenCalledWith(
        'game-test',
        jasmine.objectContaining({
          type: 'RESOLVE_SELECTION',
          playerId: '42',
          selectedCardId: 'xy1-1',
        }),
      );
    });
  });

  describe('navigation_and_loading', () => {
    it('redirects to / if game ID is missing on init', async () => {
      const mockRouteNoId = { snapshot: { paramMap: { get: () => null } } };
      TestBed.overrideProvider(ActivatedRoute, { useValue: mockRouteNoId });
      const fixture = await createComponent();
      fixture.componentInstance.ngOnInit();
      const router = TestBed.inject(Router);
      expect(router.navigate).toHaveBeenCalledWith(['/auth/login']);
    });

    it('sets error when loadState fails', async () => {
      const fixture = await createComponent();
      const { throwError } = await import('rxjs');
      mockGameService.getState.and.returnValue(throwError(() => new Error('Error')));
      fixture.componentInstance.loadState();
      expect(fixture.componentInstance.error()).toBe('No se pudo cargar el estado del juego.');
    });

    it('navigates to lobby on goToLobby', async () => {
      const fixture = await createComponent();
      fixture.componentInstance.goToLobby();
      const router = TestBed.inject(Router);
      expect(router.navigate).toHaveBeenCalledWith(['/lobby'], { state: { skipRejoin: true } });
    });
  });

  describe('turn_and_views', () => {
    it('determines if it is my turn', async () => {
      const fixture = await createComponent();
      fixture.componentInstance.state.set(buildGameState({ currentPlayerId: '42' }));
      expect(fixture.componentInstance.isMyTurn()).toBeTrue();
      fixture.componentInstance.state.set(buildGameState({ currentPlayerId: '99' }));
      expect(fixture.componentInstance.isMyTurn()).toBeFalse();
    });

    it('returns correct player and opponent views', async () => {
      const fixture = await createComponent();
      const gs = buildGameState();
      fixture.componentInstance.state.set(gs);
      expect(fixture.componentInstance.myView()?.playerId).toBe('42');
      expect(fixture.componentInstance.opponentView()?.playerId).toBe('99');
    });
  });

  describe('card_selections_and_actions', () => {
    it('does nothing when selectHandCard is called on opponent turn', async () => {
      const fixture = await createComponent();
      fixture.componentInstance.state.set(buildGameState({ currentPlayerId: '99' }));
      fixture.componentInstance.selectHandCard(0);
      expect(fixture.componentInstance.selectedHandIndex()).toBeNull();
    });

    it('toggles selection when same card index is selected', async () => {
      const fixture = await createComponent();
      fixture.componentInstance.state.set(
        buildGameState({
          currentPlayerId: '42',
          player1: {
            playerId: '42',
            playerName: 'Alice',
            firstPlayer: true,
            handCount: 1,
            hand: [
              { id: 'card-1', name: 'Pikachu', supertype: 'Pokémon', subtypes: ['Basic'] } as any,
            ],
            deckCount: 40,
            prizeCount: 4,
            discardPile: [],
            active: null,
            bench: [],
            turnFlags: {} as any,
          },
        }),
      );
      fixture.componentInstance.selectHandCard(0);
      expect(fixture.componentInstance.selectedHandIndex()).toBe(0);
      fixture.componentInstance.selectHandCard(0);
      expect(fixture.componentInstance.selectedHandIndex()).toBeNull();
    });

    it('handles card types on selectHandCard (Basic, Evolution, Energy, Trainer)', async () => {
      const fixture = await createComponent();
      const pokemonBasic = {
        id: 'card-1',
        name: 'Pikachu',
        supertype: 'Pokémon',
        subtypes: ['Basic'],
      };
      const pokemonEvo = {
        id: 'card-2',
        name: 'Raichu',
        supertype: 'Pokémon',
        subtypes: ['Stage 1'],
      };
      const energyCard = { id: 'card-3', name: 'Lightning Energy', supertype: 'Energy' };
      const trainerCard = {
        id: 'card-4',
        name: 'Potion',
        supertype: 'Trainer',
        subtypes: ['Item'],
      };

      fixture.componentInstance.state.set(
        buildGameState({
          currentPlayerId: '42',
          player1: {
            playerId: '42',
            playerName: 'Alice',
            firstPlayer: true,
            handCount: 4,
            hand: [pokemonBasic, pokemonEvo, energyCard, trainerCard] as any,
            deckCount: 40,
            prizeCount: 4,
            discardPile: [],
            active: null,
            bench: [],
            turnFlags: {} as any,
          },
        }),
      );

      fixture.componentInstance.gameId.set('game-test');

      fixture.componentInstance.selectHandCard(0);
      expect(fixture.componentInstance.selectedAction()).toBe('PLAY');

      fixture.componentInstance.selectHandCard(1);
      expect(fixture.componentInstance.selectedAction()).toBe('EVOLVE');

      fixture.componentInstance.selectHandCard(2);
      expect(fixture.componentInstance.selectedAction()).toBe('ENERGY');

      fixture.componentInstance.selectHandCard(3);
      expect(mockGameService.executeAction).toHaveBeenCalledWith(
        'game-test',
        jasmine.objectContaining({ type: 'PLAY_TRAINER', handIndex: 3 }),
      );
    });

    it('highlights valid targets when selecting a card', async () => {
      const fixture = await createComponent();
      const pokemonBasic = {
        id: 'card-1',
        name: 'Bulbasaur',
        supertype: 'Pokémon',
        subtypes: ['Basic'],
      };
      const pokemonEvo = {
        id: 'card-2',
        name: 'Raichu',
        supertype: 'Pokémon',
        subtypes: ['Stage 1'],
        evolvesFrom: 'Pikachu',
      };
      const energyCard = { id: 'card-3', name: 'Lightning Energy', supertype: 'Energy' };
      const activePikachu = {
        card: { id: 'a1', name: 'Pikachu', supertype: 'Pokémon' },
        turnsInPlay: 1,
      };
      const benchCharmander = { card: { id: 'b1', name: 'Charmander', supertype: 'Pokémon' } };

      fixture.componentInstance.state.set(
        buildGameState({
          currentPlayerId: '42',
          player1: {
            playerId: '42',
            playerName: 'Alice',
            firstPlayer: true,
            handCount: 3,
            hand: [pokemonBasic, pokemonEvo, energyCard] as any,
            deckCount: 40,
            prizeCount: 4,
            discardPile: [],
            active: activePikachu as any,
            bench: [benchCharmander] as any,
            turnFlags: {
              usedSupporterThisTurn: false,
              attachedEnergyThisTurn: false,
              retreatUsedThisTurn: false,
              hasPlayedFirstTurn: true,
            },
          },
        }),
      );

      // ENERGY: active + occupied bench
      fixture.componentInstance.selectHandCard(2);
      expect(fixture.componentInstance.highlightedTargets()).toEqual(new Set(['active', '0']));
      fixture.componentInstance.clearSelection();

      // EVOLVE: only Pokemon matching evolvesFrom (active Pikachu, not bench Charmander)
      fixture.componentInstance.selectHandCard(1);
      expect(fixture.componentInstance.highlightedTargets()).toEqual(new Set(['active']));
      fixture.componentInstance.clearSelection();

      // PLAY basic: active occupied, so only empty bench slots 1..4
      fixture.componentInstance.selectHandCard(0);
      expect(fixture.componentInstance.highlightedTargets()).toEqual(new Set(['1', '2', '3', '4']));
    });

    it('computes game over perspective and reason label', async () => {
      const fixture = await createComponent();
      fixture.componentInstance.state.set(
        buildGameState({
          gameOver: true,
          winnerId: '42',
          player1: { playerId: '42', playerName: 'Alice' } as any,
          player2: { playerId: '99', playerName: 'Bob' } as any,
        }),
      );
      fixture.componentInstance.gameOverReason.set('knockout');
      expect(fixture.componentInstance.didIWin()).toBeTrue();
      expect(fixture.componentInstance.winnerName()).toBe('Alice');
      expect(fixture.componentInstance.gameOverReasonLabel()).toContain('knockout');

      fixture.componentInstance.state.set(
        buildGameState({
          gameOver: true,
          winnerId: '99',
          player1: { playerId: '42', playerName: 'Alice' } as any,
          player2: { playerId: '99', playerName: 'Bob' } as any,
        }),
      );
      fixture.componentInstance.gameOverReason.set('empty_deck');
      expect(fixture.componentInstance.didIWin()).toBeFalse();
      expect(fixture.componentInstance.winnerName()).toBe('Bob');
      expect(fixture.componentInstance.gameOverReasonLabel()).toContain('mazo agotado');
    });

    it('validates attacks by phase, first turn and energy cost (mirrors BE canAttack)', async () => {
      const fixture = await createComponent();
      const fireEnergy = { id: 'e1', name: 'Fire Energy', supertype: 'Energy' };
      const active = {
        card: {
          id: 'a1',
          name: 'Charmander',
          supertype: 'Pokémon',
          attacks: [
            { name: 'Scratch', damage: '10', cost: ['Colorless'], text: '' },
            { name: 'Flamethrower', damage: '90', cost: ['Fire', 'Fire'], text: '' },
          ],
        },
        attachedEnergies: [fireEnergy],
      };
      const basePlayer = {
        playerId: '42',
        playerName: 'Alice',
        firstPlayer: true,
        handCount: 0,
        hand: [],
        deckCount: 40,
        prizeCount: 4,
        discardPile: [],
        active: active as any,
        bench: [],
        turnFlags: { hasPlayedFirstTurn: true } as any,
      };

      // MAIN phase: attack with covered cost is allowed (BE allows MAIN or ATTACK)
      fixture.componentInstance.state.set(
        buildGameState({
          currentPlayerId: '42',
          turnPhase: 'MAIN',
          player1: basePlayer,
        }),
      );
      expect(fixture.componentInstance.canUseAttack(0)).toBeTrue();
      // Insufficient energy: Flamethrower needs Fire Fire, only one attached
      expect(fixture.componentInstance.canUseAttack(1)).toBeFalse();

      // First player on their very first turn cannot attack
      fixture.componentInstance.state.set(
        buildGameState({
          currentPlayerId: '42',
          turnPhase: 'MAIN',
          player1: { ...basePlayer, turnFlags: { hasPlayedFirstTurn: false } as any },
        }),
      );
      expect(fixture.componentInstance.canUseAttack(0)).toBeFalse();

      // DRAW phase blocks attacks
      fixture.componentInstance.state.set(
        buildGameState({
          currentPlayerId: '42',
          turnPhase: 'DRAW',
          player1: basePlayer,
        }),
      );
      expect(fixture.componentInstance.canUseAttack(0)).toBeFalse();

      // Opponent turn blocks attacks
      fixture.componentInstance.state.set(
        buildGameState({
          currentPlayerId: '99',
          turnPhase: 'MAIN',
          player1: basePlayer,
        }),
      );
      expect(fixture.componentInstance.canUseAttack(0)).toBeFalse();
    });

    it('attackBlockReason returns phase message for DRAW and BETWEEN_TURNS (plan §4.3)', async () => {
      const fixture = await createComponent();
      const active = {
        card: { id: 'a1', attacks: [{ name: 'Scratch', damage: '10', cost: ['Colorless'], text: '' }] },
        attachedEnergies: [{ id: 'e1', name: 'Fire Energy', supertype: 'Energy' }],
        statusConditions: { exclusiveCondition: null },
      };
      const basePlayer = {
        playerId: '42',
        playerName: 'Alice',
        firstPlayer: true,
        handCount: 5,
        hand: [],
        deckCount: 40,
        prizeCount: 4,
        discardPile: [],
        active: active as any,
        bench: [],
        turnFlags: { hasPlayedFirstTurn: true } as any,
      };

      fixture.componentInstance.state.set(
        buildGameState({ currentPlayerId: '42', turnPhase: 'DRAW', player1: basePlayer }),
      );
      expect(fixture.componentInstance.attackBlockReason(0)).toContain('MAIN');

      fixture.componentInstance.state.set(
        buildGameState({ currentPlayerId: '42', turnPhase: 'BETWEEN_TURNS', player1: basePlayer }),
      );
      expect(fixture.componentInstance.attackBlockReason(0)).toContain('MAIN');
    });
  });

  describe('in_game_dispatches', () => {
    beforeEach(() => {
      mockGameService.executeAction.calls.reset();
    });

    it('dispatches PLAY_BASIC to active and bench', async () => {
      const fixture = await createComponent();
      fixture.componentInstance.gameId.set('game-test');
      fixture.componentInstance.selectedHandIndex.set(2);
      fixture.componentInstance.playToBench();
      expect(mockGameService.executeAction).toHaveBeenCalledWith(
        'game-test',
        jasmine.objectContaining({ type: 'PLAY_BASIC', handIndex: 2 }),
      );

      fixture.componentInstance.selectedHandIndex.set(2);
      fixture.componentInstance.state.set(
        buildGameState({
          player1: { playerId: '42', active: { card: {} } } as any,
        }),
      );
      fixture.componentInstance.playToActive();
      expect(fixture.componentInstance.actionMessage()).toBe(
        'Ya tenés un Pokémon activo. Usá la banca.',
      );
    });

    it('dispatches ATTACH_ENERGY to active and bench', async () => {
      const fixture = await createComponent();
      fixture.componentInstance.gameId.set('game-test');
      fixture.componentInstance.selectedHandIndex.set(1);
      fixture.componentInstance.attachEnergyToActive();
      expect(mockGameService.executeAction).toHaveBeenCalledWith(
        'game-test',
        jasmine.objectContaining({ type: 'ATTACH_ENERGY', handIndex: 1, targetBenchIndex: -1 }),
      );

      fixture.componentInstance.selectedHandIndex.set(1);
      fixture.componentInstance.attachEnergyToBench(3);
      expect(mockGameService.executeAction).toHaveBeenCalledWith(
        'game-test',
        jasmine.objectContaining({ type: 'ATTACH_ENERGY', handIndex: 1, targetBenchIndex: 3 }),
      );
    });

    it('dispatches ATTACK and EVOLVE', async () => {
      const fixture = await createComponent();
      fixture.componentInstance.gameId.set('game-test');
      fixture.componentInstance.attack(0);
      expect(mockGameService.executeAction).toHaveBeenCalledWith(
        'game-test',
        jasmine.objectContaining({ type: 'ATTACK', attackIndex: 0 }),
      );

      fixture.componentInstance.evolve(1, 2);
      expect(mockGameService.executeAction).toHaveBeenCalledWith(
        'game-test',
        jasmine.objectContaining({ type: 'EVOLVE', handIndex: 1, targetBenchIndex: 2 }),
      );
    });

    it('handles retreat flow', async () => {
      const fixture = await createComponent();
      fixture.componentInstance.gameId.set('game-test');
      fixture.componentInstance.selectRetreatTarget(1);
      expect(fixture.componentInstance.retreatPendingBenchIndex()).toBe(1);

      fixture.componentInstance.confirmRetreat();
      expect(mockGameService.executeAction).toHaveBeenCalledWith(
        'game-test',
        jasmine.objectContaining({ type: 'RETREAT', targetBenchIndex: 1 }),
      );
      expect(fixture.componentInstance.retreatPendingBenchIndex()).toBeNull();

      fixture.componentInstance.selectRetreatTarget(1);
      fixture.componentInstance.cancelRetreat();
      expect(fixture.componentInstance.retreatPendingBenchIndex()).toBeNull();
    });

    it('blocks attacks when active is PARALYZED or ASLEEP, but not CONFUSED (plan §4.3)', async () => {
      const fixture = await createComponent();
      const makeActive = (condition: string | null) => ({
        card: {
          id: 'a1',
          name: 'Charmander',
          attacks: [{ name: 'Scratch', damage: '10', cost: ['Colorless'], text: '' }],
        },
        attachedEnergies: [{ id: 'e1', name: 'Fire Energy', supertype: 'Energy' }],
        statusConditions: { exclusiveCondition: condition },
      });
      const basePlayer = (condition: string | null) => ({
        playerId: '42',
        playerName: 'Alice',
        firstPlayer: true,
        handCount: 0,
        hand: [],
        deckCount: 40,
        prizeCount: 4,
        discardPile: [],
        active: makeActive(condition) as any,
        bench: [],
        turnFlags: { hasPlayedFirstTurn: true } as any,
      });

      fixture.componentInstance.state.set(
        buildGameState({ currentPlayerId: '42', turnPhase: 'MAIN', player1: basePlayer('PARALYZED') }),
      );
      expect(fixture.componentInstance.canUseAttack(0)).toBeFalse();
      expect(fixture.componentInstance.attackBlockReason(0)).toContain('Paralizado');

      fixture.componentInstance.state.set(
        buildGameState({ currentPlayerId: '42', turnPhase: 'MAIN', player1: basePlayer('ASLEEP') }),
      );
      expect(fixture.componentInstance.canUseAttack(0)).toBeFalse();
      expect(fixture.componentInstance.attackBlockReason(0)).toContain('Dormido');

      fixture.componentInstance.state.set(
        buildGameState({ currentPlayerId: '42', turnPhase: 'MAIN', player1: basePlayer('CONFUSED') }),
      );
      expect(fixture.componentInstance.canUseAttack(0)).toBeTrue();
    });

    it('blocks retreat while ASLEEP or PARALYZED (plan §4.3)', async () => {
      const fixture = await createComponent();
      const buildWithCondition = (condition: string | null) =>
        buildGameState({
          currentPlayerId: '42',
          turnPhase: 'MAIN',
          player1: {
            playerId: '42',
            active: {
              card: {},
              attachedEnergies: [],
              statusConditions: { exclusiveCondition: condition },
            } as any,
            bench: [{ card: {} }] as any,
            turnFlags: { retreatUsedThisTurn: false } as any,
          } as any,
        });

      fixture.componentInstance.state.set(buildWithCondition('PARALYZED'));
      expect(fixture.componentInstance.canRetreat()).toBeFalse();
      expect(fixture.componentInstance.retreatBlockReason()).toContain('Paralizado');

      fixture.componentInstance.state.set(buildWithCondition('ASLEEP'));
      expect(fixture.componentInstance.canRetreat()).toBeFalse();

      fixture.componentInstance.state.set(buildWithCondition('CONFUSED'));
      expect(fixture.componentInstance.canRetreat()).toBeTrue();
    });

    it('retreatBlockReason shows Dormido message when active is ASLEEP (plan §4.3)', async () => {
      const fixture = await createComponent();
      fixture.componentInstance.state.set(
        buildGameState({
          currentPlayerId: '42',
          turnPhase: 'MAIN',
          player1: {
            playerId: '42',
            active: {
              card: {},
              attachedEnergies: [],
              statusConditions: { exclusiveCondition: 'ASLEEP' },
            } as any,
            bench: [{ card: {} }] as any,
            turnFlags: { retreatUsedThisTurn: false } as any,
          } as any,
        }),
      );
      expect(fixture.componentInstance.retreatBlockReason()).toContain('Dormido');
    });

    it('retreatBlockReason blocks when retreat was already used this turn (plan §4.3)', async () => {
      const fixture = await createComponent();
      fixture.componentInstance.state.set(
        buildGameState({
          currentPlayerId: '42',
          turnPhase: 'MAIN',
          player1: {
            playerId: '42',
            active: {
              card: {},
              attachedEnergies: [],
              statusConditions: { exclusiveCondition: null },
            } as any,
            bench: [{ card: {} }] as any,
            turnFlags: { retreatUsedThisTurn: true } as any,
          } as any,
        }),
      );
      expect(fixture.componentInstance.canRetreat()).toBeFalse();
      expect(fixture.componentInstance.retreatBlockReason()).toContain('retiraste');
    });

    it('retreatBlockReason blocks when active lacks energy for retreat cost (plan §4.3)', async () => {
      const fixture = await createComponent();
      fixture.componentInstance.state.set(
        buildGameState({
          currentPlayerId: '42',
          turnPhase: 'MAIN',
          player1: {
            playerId: '42',
            active: {
              card: { retreatCost: ['Colorless', 'Colorless'] },
              attachedEnergies: [],
              statusConditions: { exclusiveCondition: null },
            } as any,
            bench: [{ card: {} }] as any,
            turnFlags: { retreatUsedThisTurn: false } as any,
          } as any,
        }),
      );
      expect(fixture.componentInstance.canRetreat()).toBeFalse();
      expect(fixture.componentInstance.retreatBlockReason()).toContain('Energía insuficiente');
    });

    it('retreatBlockReason returns null when retreat is available (plan §4.3)', async () => {
      const fixture = await createComponent();
      fixture.componentInstance.state.set(
        buildGameState({
          currentPlayerId: '42',
          turnPhase: 'MAIN',
          player1: {
            playerId: '42',
            active: {
              card: { retreatCost: [] },
              attachedEnergies: [],
              statusConditions: { exclusiveCondition: null },
            } as any,
            bench: [{ card: {} }] as any,
            turnFlags: { retreatUsedThisTurn: false } as any,
          } as any,
        }),
      );
      expect(fixture.componentInstance.retreatBlockReason()).toBeNull();
      expect(fixture.componentInstance.canRetreat()).toBeTrue();
    });

    it('sends energy indices covering the retreat cost on confirmRetreat', async () => {
      const fixture = await createComponent();
      fixture.componentInstance.gameId.set('game-test');
      fixture.componentInstance.state.set(
        buildGameState({
          currentPlayerId: '42',
          turnPhase: 'MAIN',
          player1: {
            playerId: '42',
            active: {
              card: { retreatCost: ['Colorless'] },
              attachedEnergies: [{ id: 'e1', name: 'Fire Energy', supertype: 'Energy' }],
              statusConditions: { exclusiveCondition: null },
            } as any,
            bench: [{ card: {} }] as any,
            turnFlags: { retreatUsedThisTurn: false } as any,
          } as any,
        }),
      );

      fixture.componentInstance.selectRetreatTarget(0);
      fixture.componentInstance.confirmRetreat();
      expect(mockGameService.executeAction).toHaveBeenCalledWith(
        'game-test',
        jasmine.objectContaining({
          type: 'RETREAT',
          targetBenchIndex: 0,
          energyIndicesToDiscard: [0],
        }),
      );
    });

    it('dispatches USE_ABILITY', async () => {
      const fixture = await createComponent();
      fixture.componentInstance.gameId.set('game-test');
      fixture.componentInstance.useAbility(1, 'Quick Charge', 2);
      expect(mockGameService.executeAction).toHaveBeenCalledWith(
        'game-test',
        jasmine.objectContaining({
          type: 'USE_ABILITY',
          sourceBenchIndex: 1,
          abilityName: 'Quick Charge',
          targetBenchIndex: 2,
        }),
      );
    });

    it('handles selectHandCardById', async () => {
      const fixture = await createComponent();
      fixture.componentInstance.state.set(
        buildGameState({
          currentPlayerId: '42',
          player1: {
            playerId: '42',
            hand: [{ id: 'card-abc', name: 'Energy', supertype: 'Energy' }] as any,
            bench: [],
          } as any,
        }),
      );
      fixture.componentInstance.selectHandCardById('card-abc');
      expect(fixture.componentInstance.selectedHandIndex()).toBe(0);
    });

    it('handles selectOwnActive for PLAY', async () => {
      const fixture = await createComponent();
      fixture.componentInstance.state.set(
        buildGameState({
          currentPlayerId: '42',
          player1: {
            playerId: '42',
            active: null,
            bench: [{ card: { id: 'c1' } }],
          } as any,
        }),
      );
      fixture.componentInstance.gameId.set('game-test');
      fixture.componentInstance.selectedAction.set('PLAY');
      fixture.componentInstance.selectedHandIndex.set(0);
      fixture.componentInstance.selectOwnActive();
      expect(mockGameService.executeAction).toHaveBeenCalledWith(
        'game-test',
        jasmine.objectContaining({ type: 'PLAY_BASIC', handIndex: 0 }),
      );
    });

    it('handles selectOwnActive for ENERGY', async () => {
      const fixture = await createComponent();
      fixture.componentInstance.state.set(
        buildGameState({
          currentPlayerId: '42',
          player1: {
            playerId: '42',
            active: null,
            bench: [{ card: { id: 'c1' } }],
          } as any,
        }),
      );
      fixture.componentInstance.gameId.set('game-test');
      fixture.componentInstance.selectedAction.set('ENERGY');
      fixture.componentInstance.selectedHandIndex.set(0);
      fixture.componentInstance.selectOwnActive();
      expect(mockGameService.executeAction).toHaveBeenCalledWith(
        'game-test',
        jasmine.objectContaining({ type: 'ATTACH_ENERGY', handIndex: 0, targetBenchIndex: -1 }),
      );
    });

    it('handles selectOwnActive for EVOLVE', async () => {
      const fixture = await createComponent();
      fixture.componentInstance.state.set(
        buildGameState({
          currentPlayerId: '42',
          player1: {
            playerId: '42',
            active: null,
            bench: [{ card: { id: 'c1' } }],
          } as any,
        }),
      );
      fixture.componentInstance.gameId.set('game-test');
      fixture.componentInstance.selectedAction.set('EVOLVE');
      fixture.componentInstance.selectedHandIndex.set(0);
      fixture.componentInstance.selectOwnActive();
      expect(mockGameService.executeAction).toHaveBeenCalledWith(
        'game-test',
        jasmine.objectContaining({ type: 'EVOLVE', handIndex: 0, targetBenchIndex: -1 }),
      );
    });

    it('handles selectOwnBench for ENERGY', async () => {
      const fixture = await createComponent();
      fixture.componentInstance.state.set(
        buildGameState({
          currentPlayerId: '42',
          player1: {
            playerId: '42',
            active: null,
            bench: [{ card: { id: 'c1' } }],
          } as any,
        }),
      );
      fixture.componentInstance.gameId.set('game-test');
      fixture.componentInstance.selectedAction.set('ENERGY');
      fixture.componentInstance.selectedHandIndex.set(0);
      fixture.componentInstance.selectOwnBench(0);
      expect(mockGameService.executeAction).toHaveBeenCalledWith(
        'game-test',
        jasmine.objectContaining({ type: 'ATTACH_ENERGY', handIndex: 0, targetBenchIndex: 0 }),
      );
    });
  });

  describe('drag_and_drop_handling', () => {
    it('ignores drag and drop if not my turn', async () => {
      const fixture = await createComponent();
      fixture.componentInstance.state.set(buildGameState({ currentPlayerId: '99' }));
      fixture.componentInstance.dropCardOnActive('card-1');
      expect(mockGameService.executeAction).not.toHaveBeenCalled();
    });

    it('processes dropCardOnActive for Energy', async () => {
      const fixture = await createComponent();
      fixture.componentInstance.gameId.set('game-test');
      fixture.componentInstance.state.set(
        buildGameState({
          currentPlayerId: '42',
          player1: {
            playerId: '42',
            hand: [{ id: 'card-energy', name: 'Energy', supertype: 'Energy' }] as any,
            bench: [],
          } as any,
        }),
      );
      fixture.componentInstance.dropCardOnActive('card-energy');
      expect(mockGameService.executeAction).toHaveBeenCalledWith(
        'game-test',
        jasmine.objectContaining({ type: 'ATTACH_ENERGY', handIndex: 0, targetBenchIndex: -1 }),
      );
    });

    it('processes dropCardOnActive for Pokémon', async () => {
      const fixture = await createComponent();
      fixture.componentInstance.gameId.set('game-test');
      fixture.componentInstance.state.set(
        buildGameState({
          currentPlayerId: '42',
          player1: {
            playerId: '42',
            hand: [
              { id: 'card-poke', name: 'Pikachu', supertype: 'Pokémon', subtypes: ['Basic'] },
            ] as any,
            bench: [],
          } as any,
        }),
      );
      fixture.componentInstance.dropCardOnActive('card-poke');
      expect(mockGameService.executeAction).toHaveBeenCalledWith(
        'game-test',
        jasmine.objectContaining({ type: 'PLAY_BASIC', handIndex: 0 }),
      );
    });

    it('processes dropCardOnActive for Trainer', async () => {
      const fixture = await createComponent();
      fixture.componentInstance.gameId.set('game-test');
      fixture.componentInstance.state.set(
        buildGameState({
          currentPlayerId: '42',
          player1: {
            playerId: '42',
            hand: [{ id: 'card-trainer', name: 'Trainer', supertype: 'Trainer' }] as any,
            bench: [],
          } as any,
        }),
      );
      fixture.componentInstance.dropCardOnActive('card-trainer');
      expect(fixture.componentInstance.actionMessage()).toBe(
        'Las cartas de entrenador se juegan con click.',
      );
    });
  });

  describe('template_helpers', () => {
    it('returns helper statuses correctly', async () => {
      const fixture = await createComponent();
      fixture.componentInstance.selectedAction.set('PLAY');
      expect(fixture.componentInstance.canPlaySelected()).toBeTrue();
      expect(fixture.componentInstance.canAttachSelected()).toBeFalse();

      fixture.componentInstance.selectedAction.set('ENERGY');
      expect(fixture.componentInstance.canPlaySelected()).toBeFalse();
      expect(fixture.componentInstance.canAttachSelected()).toBeTrue();

      fixture.componentInstance.selectedAction.set('EVOLVE');
      expect(fixture.componentInstance.canEvolveSelected()).toBeTrue();

      fixture.componentInstance.state.set(
        buildGameState({
          currentPlayerId: '42',
          turnPhase: 'MAIN',
          player1: {
            playerId: '42',
            active: { card: {} } as any,
            bench: [{ card: {} }] as any,
            turnFlags: { retreatUsedThisTurn: false } as any,
          } as any,
        }),
      );
      expect(fixture.componentInstance.canRetreat()).toBeTrue();

      const activePoke = {
        card: {
          attacks: [{ name: 'Attack 1', damage: '10', cost: [], text: '' }],
          abilities: [{ name: 'Ability 1', text: '' }],
        },
      } as any;
      fixture.componentInstance.state.set(
        buildGameState({
          player1: {
            playerId: '42',
            active: activePoke,
          } as any,
        }),
      );
      expect(fixture.componentInstance.attacksOf(fixture.componentInstance.myView())).toEqual(
        activePoke.card.attacks,
      );
      expect(fixture.componentInstance.pokemonHasAbility(-1)).toBeTrue();
    });
  });

  describe('extra_branch_coverage', () => {
    it('handles events$ and errors$ from WebSocket', async () => {
      const fixture = await createComponent();
      fixture.componentInstance.ngOnInit();

      const mockEvent = { type: 'KNOCKOUT', knockedOutCardId: 'poke-1', timestamp: '123' } as any;
      mockWS._events$.next(mockEvent);
      const logService = TestBed.inject(ActionLogService);
      expect(logService.addEvent).toHaveBeenCalledWith(mockEvent);

      mockWS._errors$.next('WS Error');
      expect(fixture.componentInstance.error()).toBe('WS Error');
    });

    it('sets error when sendAction fails', async () => {
      const fixture = await createComponent();
      fixture.componentInstance.gameId.set('game-test');
      const { throwError } = await import('rxjs');
      mockGameService.executeAction.and.returnValue(
        throwError(() => ({ error: { message: 'Action Failed' } })),
      );

      fixture.componentInstance.selectedHandIndex.set(0);
      fixture.componentInstance.playToBench();
      expect(fixture.componentInstance.error()).toBe('Action Failed');
    });

    it('computes myPendingDecision correctly', async () => {
      const fixture = await createComponent();
      fixture.componentInstance.state.set(
        buildGameState({
          pendingDecision: { playerId: '42', options: ['c1'] } as any,
        }),
      );
      expect(fixture.componentInstance.myPendingDecision()?.playerId).toBe('42');
    });

    it('routes setup/promotion decisions to setupDecision and not myPendingDecision', async () => {
      const fixture = await createComponent();
      fixture.componentInstance.state.set(
        buildGameState({
          pendingDecision: {
            type: 'CHOOSE_FIRST_PLAYER',
            playerId: '42',
            options: ['GO_FIRST', 'GO_SECOND'],
          } as any,
        }),
      );
      expect(fixture.componentInstance.setupDecision()?.type).toBe('CHOOSE_FIRST_PLAYER');
      expect(fixture.componentInstance.myPendingDecision()).toBeNull();
    });

    it('leaves deck-search decisions in myPendingDecision and not setupDecision', async () => {
      const fixture = await createComponent();
      fixture.componentInstance.state.set(
        buildGameState({
          pendingDecision: { type: 'SEARCH_POKEMON', playerId: '42', options: ['c1'] } as any,
        }),
      );
      expect(fixture.componentInstance.myPendingDecision()?.type).toBe('SEARCH_POKEMON');
      expect(fixture.componentInstance.setupDecision()).toBeNull();
    });

    it('processes dropCardOnBench for Energy', async () => {
      const fixture = await createComponent();
      fixture.componentInstance.gameId.set('game-test');
      fixture.componentInstance.state.set(
        buildGameState({
          currentPlayerId: '42',
          player1: {
            playerId: '42',
            hand: [{ id: 'card-energy', name: 'Energy', supertype: 'Energy' }] as any,
            bench: [{ card: { id: 'c1' } }] as any,
          } as any,
        }),
      );
      fixture.componentInstance.dropCardOnBench({ cardId: 'card-energy', index: 0 });
      expect(mockGameService.executeAction).toHaveBeenCalledWith(
        'game-test',
        jasmine.objectContaining({ type: 'ATTACH_ENERGY', handIndex: 0, targetBenchIndex: 0 }),
      );
    });

    it('processes dropCardOnBench for Pokémon', async () => {
      const fixture = await createComponent();
      fixture.componentInstance.gameId.set('game-test');
      fixture.componentInstance.state.set(
        buildGameState({
          currentPlayerId: '42',
          player1: {
            playerId: '42',
            hand: [
              { id: 'card-poke', name: 'Pikachu', supertype: 'Pokémon', subtypes: ['Basic'] },
            ] as any,
            bench: [{ card: { id: 'c1' } }] as any,
          } as any,
        }),
      );
      fixture.componentInstance.dropCardOnBench({ cardId: 'card-poke', index: 1 });
      expect(mockGameService.executeAction).toHaveBeenCalledWith(
        'game-test',
        jasmine.objectContaining({ type: 'PLAY_BASIC', handIndex: 0 }),
      );
    });

    it('selectOwnBench triggers EVOLVE', async () => {
      const fixture = await createComponent();
      fixture.componentInstance.state.set(
        buildGameState({
          currentPlayerId: '42',
          turnPhase: 'MAIN',
          player1: {
            playerId: '42',
            active: { card: { id: 'active-1' } },
            bench: [{ card: { id: 'bench-1' } }],
          } as any,
        }),
      );
      fixture.componentInstance.gameId.set('game-test');
      fixture.componentInstance.selectedAction.set('EVOLVE');
      fixture.componentInstance.selectedHandIndex.set(0);
      fixture.componentInstance.selectOwnBench(0);
      expect(mockGameService.executeAction).toHaveBeenCalledWith(
        'game-test',
        jasmine.objectContaining({ type: 'EVOLVE', handIndex: 0, targetBenchIndex: 0 }),
      );
    });

    it('selectOwnBench triggers Retreat', async () => {
      const fixture = await createComponent();
      fixture.componentInstance.state.set(
        buildGameState({
          currentPlayerId: '42',
          turnPhase: 'MAIN',
          player1: {
            playerId: '42',
            active: { card: { id: 'active-1' } },
            bench: [{ card: { id: 'bench-1' } }],
          } as any,
        }),
      );
      fixture.componentInstance.gameId.set('game-test');
      fixture.componentInstance.selectedAction.set(null);
      fixture.componentInstance.selectOwnBench(0);
      expect(fixture.componentInstance.retreatPendingBenchIndex()).toBe(0);
    });

    it('does NOT trigger retreat when selectedHandIndex is set but selectedAction is null', async () => {
      const fixture = await createComponent();
      fixture.componentInstance.state.set(
        buildGameState({
          currentPlayerId: '42',
          turnPhase: 'MAIN',
          player1: {
            playerId: '42',
            active: { card: { id: 'active-1' } },
            bench: [{ card: { id: 'bench-1' } }],
          } as any,
        }),
      );
      fixture.componentInstance.gameId.set('game-test');
      // Simulates the state left by clicking a first-turn Supporter: index set, action null
      fixture.componentInstance.selectedHandIndex.set(0);
      fixture.componentInstance.selectedAction.set(null);
      fixture.componentInstance.selectOwnBench(0);
      expect(fixture.componentInstance.retreatPendingBenchIndex()).toBeNull();
    });
  });

  // ── T-P1-TEST-01: meIsChoosingFirst signal ────────────────────
  describe('meIsChoosingFirst', () => {
    it('returns true when pendingDecision is CHOOSE_FIRST_PLAYER and belongs to current player', async () => {
      const fixture = await createComponent();
      fixture.componentInstance.state.set(
        buildGameState({
          pendingDecision: {
            type: 'CHOOSE_FIRST_PLAYER',
            playerId: '42',
            options: ['GO_FIRST', 'GO_SECOND'],
          } as any,
        }),
      );
      expect(fixture.componentInstance.meIsChoosingFirst()).toBeTrue();
    });

    it('returns false when pendingDecision is CHOOSE_FIRST_PLAYER but belongs to the opponent', async () => {
      const fixture = await createComponent();
      fixture.componentInstance.state.set(
        buildGameState({
          pendingDecision: {
            type: 'CHOOSE_FIRST_PLAYER',
            playerId: '99',
            options: ['GO_FIRST', 'GO_SECOND'],
          } as any,
        }),
      );
      expect(fixture.componentInstance.meIsChoosingFirst()).toBeFalse();
    });

    it('returns false when there is no pending decision', async () => {
      const fixture = await createComponent();
      fixture.componentInstance.state.set(buildGameState({ pendingDecision: null }));
      expect(fixture.componentInstance.meIsChoosingFirst()).toBeFalse();
    });

    it('returns false when pendingDecision is a different type', async () => {
      const fixture = await createComponent();
      fixture.componentInstance.state.set(
        buildGameState({
          pendingDecision: {
            type: 'CHOOSE_INITIAL_ACTIVE',
            playerId: '42',
            options: ['card-1'],
          } as any,
        }),
      );
      expect(fixture.componentInstance.meIsChoosingFirst()).toBeFalse();
    });
  });

  // ── T-P1-TEST-02: coin flip effect + latch ────────────────────
  describe('coinFlip effect and latch', () => {
    it('sets coinFlipAnimating to true when meIsChoosingFirst becomes true and latch is unset', async () => {
      const wsState = signal<GameStateView | null>(null);
      const fixture = await createComponent({ state: wsState });
      fixture.componentInstance.ngOnInit();

      // Latch starts false
      expect(fixture.componentInstance.coinFlipDone()).toBeFalse();

      wsState.set(
        buildGameState({
          pendingDecision: {
            type: 'CHOOSE_FIRST_PLAYER',
            playerId: '42',
            options: ['GO_FIRST', 'GO_SECOND'],
          } as any,
        }),
      );
      TestBed.flushEffects();

      expect(fixture.componentInstance.coinFlipAnimating()).toBeTrue();
      expect(fixture.componentInstance.coinFlipDone()).toBeTrue();
    });

    it('does NOT reset coinFlipAnimating when same CHOOSE_FIRST_PLAYER state is delivered again (latch prevents double-fire)', async () => {
      const wsState = signal<GameStateView | null>(null);
      const fixture = await createComponent({ state: wsState });
      fixture.componentInstance.ngOnInit();

      const choosingState = buildGameState({
        pendingDecision: {
          type: 'CHOOSE_FIRST_PLAYER',
          playerId: '42',
          options: ['GO_FIRST', 'GO_SECOND'],
        } as any,
      });

      wsState.set(choosingState);
      TestBed.flushEffects();

      // Manually mark animation as done (simulate the setTimeout callback)
      fixture.componentInstance.coinFlipAnimating.set(false);

      // Deliver same state again (duplicate WS message)
      wsState.set({ ...choosingState });
      TestBed.flushEffects();

      // Latch is already set — coinFlipAnimating must NOT be reset to true again
      expect(fixture.componentInstance.coinFlipDone()).toBeTrue();
      expect(fixture.componentInstance.coinFlipAnimating()).toBeFalse();
    });

    it('resets coinFlipDone to false when meIsChoosingFirst and opponentIsChoosingFirst are both false (phase ended)', async () => {
      const wsState = signal<GameStateView | null>(null);
      const fixture = await createComponent({ state: wsState });
      fixture.componentInstance.ngOnInit();

      // Start the choosing phase for this player
      wsState.set(
        buildGameState({
          pendingDecision: {
            type: 'CHOOSE_FIRST_PLAYER',
            playerId: '42',
            options: ['GO_FIRST', 'GO_SECOND'],
          } as any,
        }),
      );
      TestBed.flushEffects();
      expect(fixture.componentInstance.coinFlipDone()).toBeTrue();

      // Phase ends — pendingDecision resolved
      wsState.set(buildGameState({ pendingDecision: null }));
      TestBed.flushEffects();

      expect(fixture.componentInstance.coinFlipDone()).toBeFalse();
    });
  });

  describe('Card Preview / Zoom', () => {
    it('should initialize selectedPreviewCard as null', async () => {
      const fixture = await createComponent();
      expect(fixture.componentInstance.selectedPreviewCard()).toBeNull();
    });

    it('should open card preview when openCardPreview is called', async () => {
      const fixture = await createComponent();
      const mockCard = {
        id: 'c1',
        name: 'Charizard-EX',
        imageUrl: 'https://example.com/charizard.png',
      } as any;
      fixture.componentInstance.openCardPreview(mockCard);
      expect(fixture.componentInstance.selectedPreviewCard()).toBe(mockCard);

      fixture.detectChanges();
      const overlay = fixture.nativeElement.querySelector('.game-card-preview-overlay');
      expect(overlay).toBeTruthy();
      expect(overlay.querySelector('h2').textContent).toContain('Charizard-EX');
      expect(overlay.querySelector('img').getAttribute('src')).toBe(
        'https://example.com/charizard.png',
      );
    });

    it('should close card preview when closeCardPreview is called', async () => {
      const fixture = await createComponent();
      const mockCard = {
        id: 'c1',
        name: 'Charizard-EX',
        imageUrl: 'https://example.com/charizard.png',
      } as any;
      fixture.componentInstance.openCardPreview(mockCard);
      fixture.detectChanges();

      expect(fixture.componentInstance.selectedPreviewCard()).toBe(mockCard);
      fixture.componentInstance.closeCardPreview();
      fixture.detectChanges();

      expect(fixture.componentInstance.selectedPreviewCard()).toBeNull();
      const overlay = fixture.nativeElement.querySelector('.game-card-preview-overlay');
      expect(overlay).toBeFalsy();
    });

    // ── Plan §4.6: indicador visual de fase BETWEEN_TURNS ──────────

    it('betweenTurnsActive is true when turnPhase is BETWEEN_TURNS (plan §4.6)', async () => {
      const fixture = await createComponent();
      fixture.componentInstance.state.set({
        ...fixture.componentInstance.state()!,
        turnPhase: 'BETWEEN_TURNS',
      } as any);
      expect(fixture.componentInstance.betweenTurnsActive()).toBeTrue();
    });

    it('betweenTurnsActive is false when turnPhase is MAIN', async () => {
      const fixture = await createComponent();
      fixture.componentInstance.state.set({
        ...fixture.componentInstance.state()!,
        turnPhase: 'MAIN',
      } as any);
      expect(fixture.componentInstance.betweenTurnsActive()).toBeFalse();
    });

    it('renders the between-turns banner when betweenTurnsActive is true (plan §4.6)', async () => {
      const fixture = await createComponent();
      fixture.detectChanges();
      fixture.componentInstance.state.set(buildGameState({ turnPhase: 'BETWEEN_TURNS' }));
      TestBed.flushEffects();
      fixture.detectChanges();
      const banner = fixture.nativeElement.querySelector('[data-testid="between-turns-banner"]');
      expect(banner).toBeTruthy();
      expect(banner.textContent).toContain('Procesando condiciones de estado');
    });

    it('does NOT render the between-turns banner when turnPhase is MAIN', async () => {
      const fixture = await createComponent();
      fixture.detectChanges();
      const banner = fixture.nativeElement.querySelector('[data-testid="between-turns-banner"]');
      expect(banner).toBeFalsy();
    });
  });
});
