import { Component, NgZone } from '@angular/core';
import { ComponentFixture, TestBed, fakeAsync, tick } from '@angular/core/testing';
import { CardTiltDirective } from './card-tilt.directive';

@Component({
  standalone: true,
  imports: [CardTiltDirective],
  template: `<div cardTilt style="width:100px;height:140px;">Card</div>`,
})
class TestHost {}

describe('CardTiltDirective', () => {
  let fixture: ComponentFixture<TestHost>;
  let el: HTMLElement;
  let cardEl: HTMLElement;

  beforeEach(async () => {
    await TestBed.configureTestingModule({ imports: [TestHost] }).compileComponents();
    fixture = TestBed.createComponent(TestHost);
    el = fixture.nativeElement as HTMLElement;
    fixture.detectChanges();
    cardEl = el.querySelector('div')!;
  });

  afterEach(() => {
    fixture.destroy();
  });

  it('creates and applies tcg-card class', () => {
    expect(cardEl.classList.contains('tcg-card')).toBe(true);
  });

  it('sets draggable="false" attribute', () => {
    expect(cardEl.getAttribute('draggable')).toBe('false');
  });

  it('prevents contextmenu default', () => {
    const event = new MouseEvent('contextmenu', { cancelable: true });
    TestBed.inject(NgZone).runOutsideAngular(() => {
      cardEl.dispatchEvent(event);
    });
    expect(event.defaultPrevented).toBe(true);
  });

  it('does not throw on pointerdown for non-primary pointer', fakeAsync(() => {
    const event = new PointerEvent('pointerdown', { isPrimary: false });
    expect(() => cardEl.dispatchEvent(event)).not.toThrow();
    tick(700); // drain any pending timers from finishMotion
  }));

  it('handles pointermove without throwing', fakeAsync(() => {
    const downEvent = new PointerEvent('pointerdown', { isPrimary: true, pointerId: 1 });
    const moveEvent = new PointerEvent('pointermove', { isPrimary: true, pointerId: 1, clientX: 50, clientY: 50 });
    expect(() => {
      cardEl.dispatchEvent(downEvent);
      cardEl.dispatchEvent(moveEvent);
    }).not.toThrow();
    tick(700);
  }));

  it('handles pointerup without throwing', fakeAsync(() => {
    const downEvent = new PointerEvent('pointerdown', { isPrimary: true, pointerId: 1 });
    const upEvent = new PointerEvent('pointerup', { isPrimary: true, pointerId: 1 });
    expect(() => {
      cardEl.dispatchEvent(downEvent);
      cardEl.dispatchEvent(upEvent);
    }).not.toThrow();
    tick(700);
  }));

  it('handles pointercancel without throwing', fakeAsync(() => {
    const downEvent = new PointerEvent('pointerdown', { isPrimary: true, pointerId: 1 });
    const cancelEvent = new PointerEvent('pointercancel', { isPrimary: true, pointerId: 1 });
    cardEl.dispatchEvent(downEvent);
    expect(() => cardEl.dispatchEvent(cancelEvent)).not.toThrow();
    tick(700);
  }));

  it('prevents dragstart', () => {
    const event = new DragEvent('dragstart', { cancelable: true });
    cardEl.dispatchEvent(event);
    expect(event.defaultPrevented).toBe(true);
  });

  it('prevents selectstart', () => {
    const event = new Event('selectstart', { cancelable: true });
    cardEl.dispatchEvent(event);
    expect(event.defaultPrevented).toBe(true);
  });
});
