import { ComponentFixture, TestBed } from '@angular/core/testing';
import { FlyingCardLayer } from './flying-card-layer';

describe('FlyingCardLayer', () => {
  let fixture: ComponentFixture<FlyingCardLayer>;

  beforeEach(async () => {
    await TestBed.configureTestingModule({ imports: [FlyingCardLayer] }).compileComponents();
    fixture = TestBed.createComponent(FlyingCardLayer);
    fixture.detectChanges();
  });

  it('creates the component', () => {
    expect(fixture.componentInstance).toBeTruthy();
  });

  it('renders the flying-card-layer section', () => {
    const section = fixture.nativeElement.querySelector('section.flying-card-layer');
    expect(section).not.toBeNull();
  });

  it('has aria-hidden="true"', () => {
    const section = fixture.nativeElement.querySelector('section');
    expect(section.getAttribute('aria-hidden')).toBe('true');
  });
});
