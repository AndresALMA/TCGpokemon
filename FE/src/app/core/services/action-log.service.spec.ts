import { TestBed } from '@angular/core/testing';
import { of, throwError } from 'rxjs';
import { ActionLogService } from './action-log.service';
import { GameService } from './game.service';
import { CardPlayedEvent, DamageDealtEvent, GameEvent, StatusAppliedEvent } from '../../shared/models/game.model';

describe('ActionLogService', () => {
  let service: ActionLogService;
  let gameService: jasmine.SpyObj<GameService>;

  beforeEach(() => {
    gameService = jasmine.createSpyObj<GameService>('GameService', ['getLog']);
    TestBed.configureTestingModule({
      providers: [
        ActionLogService,
        { provide: GameService, useValue: gameService },
      ],
    });
    service = TestBed.inject(ActionLogService);
  });

  it('starts with an empty signal-backed event store', () => {
    expect(service.items()).toEqual([]);
  });

  it('pushes live WebSocket events in chronological order with readable Spanish messages', () => {
    service.addEvent(cardPlayedEvent({ turn: 1, cardName: 'Bulbasaur' }));
    service.addEvent(damageDealtEvent({ turn: 2, damageAmount: 30 }));

    expect(service.items().map((item) => item.message)).toEqual([
      'Turno 1: Jugador p1 jugó Bulbasaur',
      'Turno 2: Jugador p1 causó 30 de daño',
    ]);
    expect(service.items().map((item) => item.source)).toEqual(['ws', 'ws']);
  });

  it('keeps only the last 20 pushed events', () => {
    for (let i = 0; i < 25; i++) {
      service.addEvent(cardPlayedEvent({
        turn: i,
        timestamp: `2026-01-01T00:00:${String(i).padStart(2, '0')}Z`,
        cardName: `Card-${i}`,
      }));
    }

    const items = service.items();
    expect(items.length).toBe(20);
    expect(items[0].message).toBe('Turno 5: Jugador p1 jugó Card-5');
    expect(items[19].message).toBe('Turno 24: Jugador p1 jugó Card-24');
  });

  it('replaces the store with the last 20 REST catch-up events on reconnect', () => {
    const restEvents = Array.from({ length: 30 }, (_, index) =>
      cardPlayedEvent({
        turn: index,
        cardName: `Catch-up-${index}`,
        timestamp: `2026-01-01T00:00:${String(index).padStart(2, '0')}Z`,
      }),
    );
    gameService.getLog.and.returnValue(of(restEvents));
    service.addEvent(cardPlayedEvent({ cardName: 'Old live event' }));

    service.catchUp('game-1');

    expect(gameService.getLog).toHaveBeenCalledOnceWith('game-1');
    expect(service.items().length).toBe(20);
    expect(service.items()[0].message).toBe('Turno 10: Jugador p1 jugó Catch-up-10');
    expect(service.items()[19].message).toBe('Turno 29: Jugador p1 jugó Catch-up-29');
    expect(service.items().every((item) => item.source === 'rest')).toBeTrue();
  });

  it('preserves existing live events when REST catch-up fails', () => {
    gameService.getLog.and.returnValue(throwError(() => new Error('Network error')));
    service.addEvent(cardPlayedEvent({ cardName: 'Keep me' }));

    service.catchUp('game-1');

    expect(service.items().map((item) => item.message)).toEqual(['Turno 1: Jugador p1 jugó Keep me']);
  });

  it('clear resets the event store', () => {
    service.addEvent(cardPlayedEvent());
    service.addEvent(damageDealtEvent());

    service.clear();

    expect(service.items()).toEqual([]);
  });

  // ── Plan §4.6: mensajes de condiciones especiales en español ──

  describe('messageForEvent STATUS_APPLIED (plan §4.6 — condiciones especiales)', () => {
    it('shows descriptive Spanish message for POISONED', () => {
      service.addEvent(statusAppliedEvent({ statusName: 'POISONED' }));
      expect(service.items()[0].message).toContain('Envenenado');
      expect(service.items()[0].message).toContain('+10 daño');
    });

    it('shows descriptive Spanish message for BURNED', () => {
      service.addEvent(statusAppliedEvent({ statusName: 'BURNED' }));
      expect(service.items()[0].message).toContain('Quemado');
      expect(service.items()[0].message).toContain('moneda');
    });

    it('shows descriptive Spanish message for ASLEEP', () => {
      service.addEvent(statusAppliedEvent({ statusName: 'ASLEEP' }));
      expect(service.items()[0].message).toContain('Dormido');
    });

    it('shows descriptive Spanish message for CONFUSED', () => {
      service.addEvent(statusAppliedEvent({ statusName: 'CONFUSED' }));
      expect(service.items()[0].message).toContain('Confundido');
    });

    it('shows descriptive Spanish message for PARALYZED', () => {
      service.addEvent(statusAppliedEvent({ statusName: 'PARALYZED' }));
      expect(service.items()[0].message).toContain('Paralizado');
    });

    it('falls back to raw statusName for unknown conditions', () => {
      service.addEvent(statusAppliedEvent({ statusName: 'UNKNOWN_CONDITION' }));
      expect(service.items()[0].message).toContain('UNKNOWN_CONDITION');
    });
  });
});

function cardPlayedEvent(overrides: Partial<CardPlayedEvent> = {}): CardPlayedEvent {
  return {
    type: 'CARD_PLAYED',
    gameId: 'game-1',
    playerId: 'p1',
    turn: 1,
    timestamp: '2026-01-01T00:00:00Z',
    cardId: 'xy1-1',
    cardName: 'Bulbasaur',
    ...overrides,
  };
}

function damageDealtEvent(overrides: Partial<DamageDealtEvent> = {}): GameEvent {
  return {
    type: 'DAMAGE_DEALT',
    gameId: 'game-1',
    playerId: 'p1',
    turn: 1,
    timestamp: '2026-01-01T00:00:01Z',
    targetCardId: 'xy1-2',
    damageAmount: 20,
    totalDamageCounters: 20,
    ...overrides,
  };
}

function statusAppliedEvent(overrides: Partial<StatusAppliedEvent> = {}): StatusAppliedEvent {
  return {
    type: 'STATUS_APPLIED',
    gameId: 'game-1',
    playerId: 'p1',
    turn: 3,
    timestamp: '2026-01-01T00:00:02Z',
    targetCardId: 'xy1-5',
    statusName: 'POISONED',
    ...overrides,
  };
}
