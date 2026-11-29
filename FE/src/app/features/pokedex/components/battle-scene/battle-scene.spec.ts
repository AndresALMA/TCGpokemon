import { ComponentFixture, TestBed } from '@angular/core/testing';
import { of, throwError } from 'rxjs';
import { BattleScene } from './battle-scene';
import { CardService } from '../../../../core/services/card.service';

function makeCard(id: string, hp = 100): any {
  return { id, name: 'Pikachu', hp, imageUrl: '/img/pika.png', supertype: 'Pokémon', types: ['Lightning'] };
}

describe('BattleScene', () => {
  let fixture: ComponentFixture<BattleScene>;
  let comp: BattleScene;
  let cardSpy: jasmine.SpyObj<CardService>;

  function setup(result: any) {
    cardSpy = jasmine.createSpyObj('CardService', ['getAll']);
    cardSpy.getAll.and.returnValue(result);

    TestBed.configureTestingModule({
      imports: [BattleScene],
      providers: [{ provide: CardService, useValue: cardSpy }],
    }).compileComponents();

    fixture = TestBed.createComponent(BattleScene);
    comp = fixture.componentInstance;
    fixture.detectChanges();
  }

  it('creates the component', () => {
    setup(of([]));
    expect(comp).toBeTruthy();
  });

  it('loads two pokemon from the card pool', () => {
    const cards = [makeCard('c1'), makeCard('c2'), makeCard('c3')];
    setup(of(cards));
    expect(comp.pokemon1()).not.toBeNull();
    expect(comp.pokemon2()).not.toBeNull();
    expect(comp.loading()).toBe(false);
  });

  it('leaves pokemon null when pool has no valid cards', () => {
    setup(of([]));
    expect(comp.pokemon1()).toBeNull();
    expect(comp.loading()).toBe(false);
  });

  it('sets error on failure', () => {
    setup(throwError(() => new Error('fail')));
    expect(comp.error()).toContain('fail');
    expect(comp.loading()).toBe(false);
  });

  it('goBack() calls history.back()', () => {
    setup(of([]));
    const spy = spyOn(window.history, 'back');
    comp.goBack();
    expect(spy).toHaveBeenCalled();
  });
});
