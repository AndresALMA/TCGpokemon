import { ComponentFixture, TestBed } from '@angular/core/testing';
import { provideRouter } from '@angular/router';
import { AuthLayout } from './auth-layout';

describe('AuthLayout', () => {
  let fixture: ComponentFixture<AuthLayout>;
  let el: HTMLElement;

  beforeEach(async () => {
    await TestBed.configureTestingModule({
      imports: [AuthLayout],
      providers: [provideRouter([])],
    }).compileComponents();
    fixture = TestBed.createComponent(AuthLayout);
    el = fixture.nativeElement as HTMLElement;
    fixture.detectChanges();
  });

  it('creates the component', () => expect(fixture.componentInstance).toBeTruthy());

  it('renders a min-h-dvh container', () => {
    expect(el.querySelector('.min-h-dvh')).toBeTruthy();
  });

  it('renders a router-outlet', () => {
    expect(el.querySelector('router-outlet')).toBeTruthy();
  });
});
