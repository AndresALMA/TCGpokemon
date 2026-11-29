import { ComponentFixture, TestBed } from '@angular/core/testing';
import { FavoriteCardComponent } from './favorite-card.component';

describe('FavoriteCardComponent', () => {
  let fixture: ComponentFixture<FavoriteCardComponent>;
  let comp: FavoriteCardComponent;

  beforeEach(async () => {
    await TestBed.configureTestingModule({ imports: [FavoriteCardComponent] }).compileComponents();
    fixture = TestBed.createComponent(FavoriteCardComponent);
    comp = fixture.componentInstance;
    fixture.componentRef.setInput('activeTheme', 'psychic');
    fixture.detectChanges();
  });

  it('creates the component', () => expect(comp).toBeTruthy());

  it('has null favoriteCardDetails by default', () => {
    expect(comp.favoriteCardDetails()).toBeNull();
  });

  it('accepts favoriteCardDetails input', () => {
    fixture.componentRef.setInput('favoriteCardDetails', { id: 'pika-1', name: 'Pikachu', supertype: 'Pokémon' });
    fixture.detectChanges();
    expect(comp.favoriteCardDetails()?.name).toBe('Pikachu');
  });

  it('accepts activeTheme input', () => {
    fixture.componentRef.setInput('activeTheme', 'fire');
    fixture.detectChanges();
    expect(comp.activeTheme()).toBe('fire');
  });
});
