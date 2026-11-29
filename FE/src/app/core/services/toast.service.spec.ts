import { TestBed, fakeAsync, tick } from '@angular/core/testing';
import { ToastService, Toast, ToastType } from './toast.service';

describe('ToastService', () => {
  let service: ToastService;

  beforeEach(() => {
    TestBed.configureTestingModule({
      providers: [ToastService],
    });
    service = TestBed.inject(ToastService);
  });

  it('starts with empty toasts', () => {
    expect(service.toasts()).toEqual([]);
  });

  it('push() adds a toast to the queue', () => {
    service.push('Hello', 'info');
    expect(service.toasts().length).toBe(1);
    expect(service.toasts()[0].message).toBe('Hello');
    expect(service.toasts()[0].type).toBe('info');
  });

  it('push() assigns sequential ids', () => {
    service.push('First', 'info');
    service.push('Second', 'success');
    const toasts = service.toasts();
    expect(toasts[0].id).toBe(1);
    expect(toasts[1].id).toBe(2);
  });

  it('push() caps visible toasts at 3', () => {
    service.push('A', 'info');
    service.push('B', 'info');
    service.push('C', 'info');
    expect(service.toasts().length).toBe(3);

    service.push('D', 'info');
    expect(service.toasts().length).toBe(3);
  });

  it('push() with max 3 keeps the 3 most recent, drops oldest', () => {
    service.push('A', 'info');
    service.push('B', 'info');
    service.push('C', 'info');
    service.push('D', 'info');

    const messages = service.toasts().map((t: Toast) => t.message);
    expect(messages).toEqual(['B', 'C', 'D']);
  });

  it('dismiss() removes a toast by id', () => {
    service.push('A', 'info');
    service.push('B', 'info');
    const id = service.toasts()[0].id;

    service.dismiss(id);
    expect(service.toasts().length).toBe(1);
    expect(service.toasts()[0].message).toBe('B');
  });

  it('dismiss() with non-existent id does nothing', () => {
    service.push('A', 'info');
    service.dismiss(999);
    expect(service.toasts().length).toBe(1);
  });

  it('supports multiple toast types', () => {
    const types: ToastType[] = ['info', 'success', 'warning', 'error'];
    for (const type of types) {
      service.push(type, type);
    }
    const toasts = service.toasts();
    expect(toasts.length).toBe(3); // capped at 3
    expect(toasts[0].type).toBe('success');
    expect(toasts[1].type).toBe('warning');
    expect(toasts[2].type).toBe('error');
  });

  it('auto-dismisses a toast after default duration', fakeAsync(() => {
    service.push('Auto', 'info');
    expect(service.toasts().length).toBe(1);

    tick(4000);

    expect(service.toasts().length).toBe(0);
  }));

  it('auto-dismisses error toasts after 6 seconds by default', fakeAsync(() => {
    service.push('Invalid action', 'error');
    expect(service.toasts().length).toBe(1);

    tick(4000);
    expect(service.toasts()[0].message).toBe('Invalid action');

    tick(2000);
    expect(service.toasts()).toEqual([]);
  }));

  it('auto-dismiss respects custom durations per toast', fakeAsync(() => {
    service.push('Short', 'info', 1000);
    service.push('Long', 'info', 5000);

    expect(service.toasts().length).toBe(2);

    tick(1500);
    expect(service.toasts().length).toBe(1);
    expect(service.toasts()[0].message).toBe('Long');

    tick(4000);
    expect(service.toasts().length).toBe(0);
  }));

  it('dismiss() cancels auto-dismiss timer', fakeAsync(() => {
    service.push('A', 'info');
    const id = service.toasts()[0].id;

    service.dismiss(id);
    tick(4000);
    expect(service.toasts().length).toBe(0);
  }));
});
