import { ComponentFixture, TestBed } from '@angular/core/testing';
import { LoadingOverlay } from './loading-overlay';

describe('LoadingOverlay', () => {
  let fixture: ComponentFixture<LoadingOverlay>;
  let el: HTMLElement;

  beforeEach(async () => {
    await TestBed.configureTestingModule({ imports: [LoadingOverlay] }).compileComponents();
    fixture = TestBed.createComponent(LoadingOverlay);
    el = fixture.nativeElement as HTMLElement;
    fixture.detectChanges();
  });

  it('creates the component', () => expect(fixture.componentInstance).toBeTruthy());

  it('does not render overlay when visible is false (default)', () => {
    expect(el.querySelector('[role="status"]')).toBeNull();
  });

  it('renders overlay when visible is true', () => {
    fixture.componentRef.setInput('visible', true);
    fixture.detectChanges();
    expect(el.querySelector('[role="status"]')).toBeTruthy();
  });

  it('shows message when visible and message provided', () => {
    fixture.componentRef.setInput('visible', true);
    fixture.componentRef.setInput('message', 'Cargando datos...');
    fixture.detectChanges();
    expect(el.textContent).toContain('Cargando datos...');
  });

  it('does not show message paragraph when message is empty', () => {
    fixture.componentRef.setInput('visible', true);
    fixture.componentRef.setInput('message', '');
    fixture.detectChanges();
    expect(el.querySelector('p')).toBeNull();
  });
});
