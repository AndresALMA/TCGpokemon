import { ComponentFixture, TestBed } from '@angular/core/testing';
import { GymBadgesComponent } from './gym-badges.component';

describe('GymBadgesComponent', () => {
  let fixture: ComponentFixture<GymBadgesComponent>;
  let comp: GymBadgesComponent;

  beforeEach(async () => {
    await TestBed.configureTestingModule({ imports: [GymBadgesComponent] }).compileComponents();
    fixture = TestBed.createComponent(GymBadgesComponent);
    comp = fixture.componentInstance;
    fixture.componentRef.setInput('badges', []);
    fixture.componentRef.setInput('wins', 0);
    fixture.detectChanges();
  });

  it('creates the component', () => expect(comp).toBeTruthy());

  it('showAllBadges starts as false', () => expect(comp.showAllBadges()).toBe(false));

  it('accepts wins input', () => {
    fixture.componentRef.setInput('wins', 10);
    fixture.detectChanges();
    expect(comp.wins()).toBe(10);
  });

  it('accepts badges input array', () => {
    fixture.componentRef.setInput('badges', [{ id: 1, name: 'Boulder Badge' }]);
    fixture.detectChanges();
    expect(comp.badges().length).toBe(1);
  });
});
