import { ComponentFixture, TestBed } from '@angular/core/testing';
import { SkeletonLoader } from './skeleton-loader';

describe('SkeletonLoader', () => {
  let fixture: ComponentFixture<SkeletonLoader>;
  let el: HTMLElement;

  beforeEach(async () => {
    await TestBed.configureTestingModule({ imports: [SkeletonLoader] }).compileComponents();
    fixture = TestBed.createComponent(SkeletonLoader);
    el = fixture.nativeElement as HTMLElement;
    fixture.detectChanges();
  });

  it('creates the component', () => expect(fixture.componentInstance).toBeTruthy());

  it('renders a div with animate-pulse class', () => {
    expect(el.querySelector('.animate-pulse')).toBeTruthy();
  });

  it('uses default width of 100%', () => {
    const div = el.querySelector('div') as HTMLElement;
    expect(div.style.width).toBe('100%');
  });

  it('uses default height of 1.25rem', () => {
    const div = el.querySelector('div') as HTMLElement;
    expect(div.style.height).toBe('1.25rem');
  });

  it('respects custom width input', () => {
    fixture.componentRef.setInput('width', '200px');
    fixture.detectChanges();
    const div = el.querySelector('div') as HTMLElement;
    expect(div.style.width).toBe('200px');
  });

  it('respects custom height input', () => {
    fixture.componentRef.setInput('height', '3rem');
    fixture.detectChanges();
    const div = el.querySelector('div') as HTMLElement;
    expect(div.style.height).toBe('3rem');
  });
});
