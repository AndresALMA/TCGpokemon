import { ComponentFixture, TestBed, fakeAsync, tick } from '@angular/core/testing';
import { WaitingRoomPage } from './waiting-room-page';
import { provideRouter, Router, ActivatedRoute } from '@angular/router';
import { GameService } from '../../../../core/services/game.service';
import { SessionService } from '../../../../core/services/session.service';
import { PetService } from '../../../../core/services/pet.service';
import { PlayerService } from '../../../../core/services/player.service';
import { of, throwError } from 'rxjs';
import { signal } from '@angular/core';
import { GameStateView } from '../../../../shared/models/game.model';

describe('WaitingRoomPage', () => {
  let component: WaitingRoomPage;
  let fixture: ComponentFixture<WaitingRoomPage>;
  let mockGameService: jasmine.SpyObj<GameService>;
  let mockSessionService: jasmine.SpyObj<SessionService>;
  let mockPetService: jasmine.SpyObj<PetService>;
  let mockPlayerService: jasmine.SpyObj<PlayerService>;
  let router: Router;

  const samplePlayer = { id: '42', username: 'AshKetchum', email: 'ash@pallet.com' };

  beforeEach(async () => {
    mockGameService = jasmine.createSpyObj('GameService', ['getState', 'abandon']);
    mockSessionService = jasmine.createSpyObj('SessionService', [], {
      currentPlayer: signal(samplePlayer),
    });
    mockPetService = jasmine.createSpyObj('PetService', ['getActivePet']);
    mockPlayerService = jasmine.createSpyObj('PlayerService', ['getById']);

    mockGameService.getState.and.returnValue(of({ status: 'WAITING' } as GameStateView));
    mockGameService.abandon.and.returnValue(of(void 0));
    mockPetService.getActivePet.and.returnValue(of(null));
    mockPlayerService.getById.and.returnValue(
      of({
        id: 99,
        username: 'Gary',
        email: 'gary@pallet.com',
        createdAt: '',
        avatar: null,
      } as any),
    );

    const mockActivatedRoute = {
      snapshot: {
        paramMap: {
          get: (key: string) => (key === 'gameId' ? 'game-123' : null),
        },
        queryParamMap: {
          get: (key: string) => {
            if (key === 'mode') return 'private';
            if (key === 'code') return 'XYZ123';
            return null;
          },
        },
      },
    };

    await TestBed.configureTestingModule({
      imports: [WaitingRoomPage],
      providers: [
        { provide: GameService, useValue: mockGameService },
        { provide: SessionService, useValue: mockSessionService },
        { provide: PetService, useValue: mockPetService },
        { provide: PlayerService, useValue: mockPlayerService },
        // provideRouter must come BEFORE the ActivatedRoute override, otherwise
        // its own root ActivatedRoute wins DI resolution and the mock params are lost.
        provideRouter([]),
        { provide: ActivatedRoute, useValue: mockActivatedRoute },
      ],
    }).compileComponents();

    router = TestBed.inject(Router);
    spyOn(router, 'navigate');

    fixture = TestBed.createComponent(WaitingRoomPage);
    component = fixture.componentInstance;
    fixture.detectChanges();
  });

  it('should create the waiting room component', () => {
    expect(component).toBeTruthy();
  });

  it('should initialize game parameters from active route on init', () => {
    expect(component.gameId()).toBe('game-123');
    expect(component.mode()).toBe('private');
    expect(component.roomCode()).toBe('XYZ123');
  });

  it('should format wait time in seconds/minutes correctly', () => {
    expect(component.formatWait(45)).toBe('45s');
    expect(component.formatWait(75)).toBe('1:15 min');
    expect(component.formatWait(125)).toBe('2:05 min');
  });

  it('should increment waitSeconds by 1 every second', fakeAsync(() => {
    // beforeEach started the timer in the real zone; re-init inside fakeAsync so tick() controls it.
    component.ngOnDestroy();
    component.waitSeconds.set(0);
    component.ngOnInit();

    expect(component.waitSeconds()).toBe(0);
    tick(1000);
    expect(component.waitSeconds()).toBe(1);
    tick(2000);
    expect(component.waitSeconds()).toBe(3);
    component.ngOnDestroy(); // clean timers
  }));

  it('should redirect to game screen when game status transitions from WAITING to ACTIVE', fakeAsync(() => {
    const activeState: GameStateView = {
      gameId: 'game-123',
      status: 'ACTIVE',
      player1: {
        playerId: '42',
        playerName: 'AshKetchum',
        prizesRemaining: 6,
        handSize: 0,
        deckSize: 0,
      },
      player2: { playerId: '99', playerName: 'Gary', prizesRemaining: 6, handSize: 0, deckSize: 0 },
    } as any;

    mockGameService.getState.and.returnValue(of(activeState));

    // Re-trigger polling
    component.ngOnInit();
    tick(0); // instant timer run

    expect(component.opponentName()).toBe('Gary');
    expect(component.countdown()).toBe(3);

    // simulate countdown ticking
    tick(1000);
    expect(component.countdown()).toBe(2);
    tick(1000);
    expect(component.countdown()).toBe(1);
    tick(1000);

    expect(router.navigate).toHaveBeenCalledWith(['/game', 'game-123']);
    component.ngOnDestroy();
  }));

  it('should navigate back to lobby upon calling cancel', () => {
    component.cancel();
    expect(mockGameService.abandon).toHaveBeenCalledWith('game-123', 42);
    expect(router.navigate).toHaveBeenCalledWith(['/lobby']);
  });
});
