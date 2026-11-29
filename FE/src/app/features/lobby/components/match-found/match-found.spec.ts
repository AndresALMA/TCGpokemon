import { ComponentFixture, TestBed } from '@angular/core/testing';
import { CUSTOM_ELEMENTS_SCHEMA } from '@angular/core';
import { MatchFoundComponent } from './match-found';

describe('MatchFoundComponent', () => {
  let fixture: ComponentFixture<MatchFoundComponent>;
  let comp: MatchFoundComponent;

  beforeEach(async () => {
    await TestBed.configureTestingModule({
      imports: [MatchFoundComponent],
      schemas: [CUSTOM_ELEMENTS_SCHEMA],
    }).compileComponents();

    fixture = TestBed.createComponent(MatchFoundComponent);
    comp = fixture.componentInstance;
    fixture.componentRef.setInput('myName', 'Ash');
    fixture.componentRef.setInput('opponentName', 'Gary');
    fixture.detectChanges();
  });

  it('creates the component', () => expect(comp).toBeTruthy());

  it('myName input is set correctly', () => {
    expect(comp.myName()).toBe('Ash');
  });

  it('opponentName input is set correctly', () => {
    expect(comp.opponentName()).toBe('Gary');
  });

  it('countdown defaults to null', () => {
    expect(comp.countdown()).toBeNull();
  });

  it('myAvatar defaults to null', () => {
    expect(comp.myAvatar()).toBeNull();
  });

  it('myPetPath defaults to null', () => {
    expect(comp.myPetPath()).toBeNull();
  });

  it('accepts countdown input', () => {
    fixture.componentRef.setInput('countdown', 5);
    fixture.detectChanges();
    expect(comp.countdown()).toBe(5);
  });
});
