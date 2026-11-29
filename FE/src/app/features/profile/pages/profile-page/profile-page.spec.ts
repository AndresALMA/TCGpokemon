import { ComponentFixture, TestBed } from '@angular/core/testing';
import { CUSTOM_ELEMENTS_SCHEMA, signal, Component } from '@angular/core';
import { provideRouter } from '@angular/router';
import { of } from 'rxjs';
import { ProfilePage } from './profile-page';
import { SessionService } from '../../../../core/services/session.service';
import { GameService } from '../../../../core/services/game.service';
import { DeckService } from '../../../../core/services/deck.service';
import { PlayerService } from '../../../../core/services/player.service';
import { PetService } from '../../../../core/services/pet.service';
import { PetDisplayPreferenceService } from '../../../../core/services/pet-display-preference.service';
import { CardService } from '../../../../core/services/card.service';
import type { GameHistory } from '../../../../shared/models/game.model';

function makeHistory(result: 'WIN' | 'LOSS'): GameHistory {
  return { gameId: '1', result, turn: 10, playedAt: new Date().toISOString(), opponentId: 2 } as GameHistory;
}

describe('ProfilePage', () => {
  let fixture: ComponentFixture<ProfilePage>;
  let comp: ProfilePage;

  function setup(historyData: GameHistory[] = [], player: any = { id: 1, username: 'Ash', email: 'a@b.com', createdAt: '' }) {
    const sessionSpy = { currentPlayer: signal(player) };
    const gameSpy = jasmine.createSpyObj('GameService', ['getHistory']);
    gameSpy.getHistory.and.returnValue(of(historyData));

    const deckSpy = jasmine.createSpyObj('DeckService', ['getAll', 'getByPlayer']);
    deckSpy.getAll.and.returnValue(of([]));
    deckSpy.getByPlayer.and.returnValue(of([]));

    const playerSpy = jasmine.createSpyObj('PlayerService', ['updateAvatar', 'getPlayerBadges', 'getUnlockedCosmetics']);
    playerSpy.updateAvatar.and.returnValue(of({}));
    playerSpy.getPlayerBadges.and.returnValue(of([]));
    playerSpy.getUnlockedCosmetics.and.returnValue(of([]));

    const petSpy = jasmine.createSpyObj('PetService', ['getPlayerPets', 'getCredits']);
    petSpy.getPlayerPets.and.returnValue(of([]));
    petSpy.getCredits.and.returnValue(of({ credits: 0 }));

    const petPrefSpy = { enabled: signal(true), setEnabled: jasmine.createSpy(), toggle: jasmine.createSpy(), preference: signal<'3d' | '2d' | 'sprite'>('sprite') };

    const cardSpy = jasmine.createSpyObj('CardService', ['getAll', 'getById']);
    cardSpy.getAll.and.returnValue(of([]));
    cardSpy.getById.and.returnValue(of(null));

    TestBed.configureTestingModule({
      imports: [ProfilePage],
      schemas: [CUSTOM_ELEMENTS_SCHEMA],
      providers: [
        provideRouter([]),
        { provide: SessionService, useValue: sessionSpy },
        { provide: GameService, useValue: gameSpy },
        { provide: DeckService, useValue: deckSpy },
        { provide: PlayerService, useValue: playerSpy },
        { provide: PetService, useValue: petSpy },
        { provide: PetDisplayPreferenceService, useValue: petPrefSpy },
        { provide: CardService, useValue: cardSpy },
      ],
    })
    .overrideComponent(ProfilePage, {
      remove: { imports: [] },
    })
    .compileComponents();

    fixture = TestBed.createComponent(ProfilePage);
    comp = fixture.componentInstance;
    fixture.detectChanges();
  }

  it('creates the component', () => {
    setup();
    expect(comp).toBeTruthy();
  });

  it('wins() counts WIN results', () => {
    setup([makeHistory('WIN'), makeHistory('WIN'), makeHistory('LOSS')]);
    expect(comp.wins()).toBe(2);
  });

  it('losses() counts LOSS results', () => {
    setup([makeHistory('WIN'), makeHistory('LOSS'), makeHistory('LOSS')]);
    expect(comp.losses()).toBe(2);
  });

  it('winRate() computes percentage', () => {
    setup([makeHistory('WIN'), makeHistory('LOSS')]);
    expect(comp.winRate()).toBe(50);
  });

  it('winRate() returns 0 when no games', () => {
    setup([]);
    expect(comp.winRate()).toBe(0);
  });

  it('levelInfo level is 1 when totalXp is 0', () => {
    setup([]);
    expect(comp.levelInfo().level).toBe(1);
  });

  it('levelInfo advances level with XP', () => {
    setup([makeHistory('WIN'), makeHistory('WIN')]);
    // 2 games * 100 + 2 wins * 150 = 500 XP — should be level > 1
    expect(comp.level()).toBeGreaterThan(1);
  });

  it('totalXp includes game and win XP', () => {
    setup([makeHistory('WIN'), makeHistory('LOSS')]);
    // 2 * 100 (games) + 1 * 150 (win) = 350
    expect(comp.totalXp()).toBeGreaterThanOrEqual(350);
  });

  it('activeTab defaults to "personal"', () => {
    setup();
    expect(comp.activeTab()).toBe('personal');
  });

  it('favoriteCardId is null with no decks', () => {
    setup();
    expect(comp.favoriteCardId()).toBeNull();
  });

  it('hasActivePet is false when no pets', () => {
    setup();
    expect(comp.hasActivePet()).toBe(false);
  });
});
