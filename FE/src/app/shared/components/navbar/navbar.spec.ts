import { ComponentFixture, TestBed } from '@angular/core/testing';
import { provideRouter, Router } from '@angular/router';
import { signal } from '@angular/core';
import { of } from 'rxjs';
import { Navbar } from './navbar';
import { SessionService } from '../../../core/services/session.service';
import { PetService } from '../../../core/services/pet.service';
import { BoosterShopService } from '../../../core/services/booster-shop.service';
import type { Player } from '../../../shared/models/player.model';

function makePlayer(): Player {
  return { id: 1, username: 'Ash', email: 'ash@pokemon.com', createdAt: '' };
}

describe('Navbar', () => {
  let fixture: ComponentFixture<Navbar>;
  let comp: Navbar;
  let sessionSpy: any;
  let petSpy: jasmine.SpyObj<PetService>;
  let shopSpy: any;
  let router: Router;

  function setup(player: Player | null = null) {
    sessionSpy = {
      currentPlayer: signal(player),
      logout: jasmine.createSpy('logout').and.returnValue(of(void 0)),
    };
    petSpy = jasmine.createSpyObj('PetService', ['getCredits']);
    petSpy.getCredits.and.returnValue(of({ credits: 100 }));
    shopSpy = { credits: signal(0) };

    TestBed.configureTestingModule({
      imports: [Navbar],
      providers: [
        provideRouter([]),
        { provide: SessionService, useValue: sessionSpy },
        { provide: PetService, useValue: petSpy },
        { provide: BoosterShopService, useValue: shopSpy },
      ],
    }).compileComponents();

    fixture = TestBed.createComponent(Navbar);
    comp = fixture.componentInstance;
    router = TestBed.inject(Router);
    fixture.detectChanges();
  }

  it('creates the component', () => {
    setup();
    expect(comp).toBeTruthy();
  });

  it('starts with menuOpen false', () => {
    setup();
    expect(comp.menuOpen()).toBe(false);
  });

  it('starts with dotsMenuOpen false', () => {
    setup();
    expect(comp.dotsMenuOpen()).toBe(false);
  });

  it('toggleMenu() opens the menu', () => {
    setup();
    comp.toggleMenu();
    expect(comp.menuOpen()).toBe(true);
  });

  it('closeMenu() closes the menu', () => {
    setup();
    comp.toggleMenu();
    comp.closeMenu();
    expect(comp.menuOpen()).toBe(false);
  });

  it('toggleDotsMenu() toggles dotsMenuOpen', () => {
    setup();
    comp.toggleDotsMenu();
    expect(comp.dotsMenuOpen()).toBe(true);
    comp.toggleDotsMenu();
    expect(comp.dotsMenuOpen()).toBe(false);
  });

  it('closeDotsMenu() closes dots menu', () => {
    setup();
    comp.toggleDotsMenu();
    comp.closeDotsMenu();
    expect(comp.dotsMenuOpen()).toBe(false);
  });

  it('logout() calls session.logout and navigates to /auth/login', () => {
    setup(makePlayer());
    const spy = spyOn(router, 'navigate');
    comp.logout();
    expect(sessionSpy.logout).toHaveBeenCalled();
    expect(spy).toHaveBeenCalledWith(['/auth/login']);
  });

  it('ngOnInit fetches coins when player exists', () => {
    setup(makePlayer());
    expect(petSpy.getCredits).toHaveBeenCalledWith(1);
    expect(comp.credits()).toBe(100);
  });

  it('ngOnInit does not fetch coins when no player', () => {
    setup(null);
    expect(petSpy.getCredits).not.toHaveBeenCalled();
  });
});
