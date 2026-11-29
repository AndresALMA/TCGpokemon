import { ComponentFixture, TestBed } from '@angular/core/testing';
import { signal } from '@angular/core';
import { ToastComponent } from './toast';
import { ToastService, ToastType } from '../../../core/services/toast.service';

describe('ToastComponent', () => {
  let fixture: ComponentFixture<ToastComponent>;
  let comp: ToastComponent;
  let el: HTMLElement;
  let fakeService: jasmine.SpyObj<ToastService> & { toasts: ReturnType<typeof signal> };

  beforeEach(async () => {
    const toastsSignal = signal<any[]>([]);
    fakeService = {
      toasts: toastsSignal,
      dismiss: jasmine.createSpy('dismiss'),
    } as any;

    await TestBed.configureTestingModule({
      imports: [ToastComponent],
      providers: [{ provide: ToastService, useValue: fakeService }],
    }).compileComponents();

    fixture = TestBed.createComponent(ToastComponent);
    comp = fixture.componentInstance;
    el = fixture.nativeElement as HTMLElement;
    fixture.detectChanges();
  });

  it('creates the component', () => expect(comp).toBeTruthy());

  it('renders no toasts when list is empty', () => {
    expect(el.querySelectorAll('[role="alert"]').length).toBe(0);
  });

  it('renders one toast per item', () => {
    fakeService.toasts.set([
      { id: 1, message: 'Test msg', type: 'info' as ToastType },
    ]);
    fixture.detectChanges();
    expect(el.querySelectorAll('[role="alert"]').length).toBe(1);
    expect(el.textContent).toContain('Test msg');
  });

  describe('borderColor()', () => {
    it('returns indigo for info', () => expect(comp.borderColor('info')).toBe('#818cf8'));
    it('returns green for success', () => expect(comp.borderColor('success')).toBe('#10b981'));
    it('returns yellow for warning', () => expect(comp.borderColor('warning')).toBe('#fbbf24'));
    it('returns red for error', () => expect(comp.borderColor('error')).toBe('#ef4444'));
  });

  describe('icon()', () => {
    it('returns info icon', () => expect(comp.icon('info')).toContain('fi-rr-info'));
    it('returns check icon for success', () => expect(comp.icon('success')).toContain('fi-rr-check'));
    it('returns warning icon', () => expect(comp.icon('warning')).toContain('fi-rr-triangle-warning'));
    it('returns error icon', () => expect(comp.icon('error')).toContain('fi-rr-cross-circle'));
  });

  it('calls service.dismiss when close button clicked', () => {
    fakeService.toasts.set([{ id: 42, message: 'bye', type: 'info' as ToastType }]);
    fixture.detectChanges();
    const btn = el.querySelector('button[aria-label="Cerrar"]') as HTMLElement;
    btn.click();
    expect(fakeService.dismiss).toHaveBeenCalledWith(42);
  });
});
