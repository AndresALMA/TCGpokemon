import { Component } from '@angular/core';
import { ComponentFixture, TestBed } from '@angular/core/testing';
import { HoloTiltDirective } from './holo-tilt.directive';

@Component({
  standalone: true,
  imports: [HoloTiltDirective],
  template: `<div holoTilt style="width:200px;height:280px;"></div>`,
})
class TestHost {}

describe('HoloTiltDirective', () => {
  let fixture: ComponentFixture<TestHost>;
  let hostEl: HTMLElement;

  beforeEach(async () => {
    await TestBed.configureTestingModule({ imports: [TestHost] }).compileComponents();
    fixture = TestBed.createComponent(TestHost);
    fixture.detectChanges();
    hostEl = fixture.nativeElement.querySelector('div') as HTMLElement;
  });

  afterEach(() => fixture.destroy());

  it('creates host with directive applied', () => {
    expect(hostEl).not.toBeNull();
  });

  it('onMouseMove sets CSS custom properties', () => {
    spyOn(hostEl, 'getBoundingClientRect').and.returnValue({
      left: 0, top: 0, width: 200, height: 280, right: 200, bottom: 280, x: 0, y: 0, toJSON: () => {},
    } as DOMRect);
    hostEl.dispatchEvent(new MouseEvent('mousemove', { clientX: 100, clientY: 140, bubbles: true }));
    expect(hostEl.style.getPropertyValue('--rx')).toBeDefined();
    expect(hostEl.style.getPropertyValue('--ry')).toBeDefined();
  });

  it('onMouseLeave resets CSS custom properties to default', () => {
    hostEl.dispatchEvent(new MouseEvent('mouseleave', { bubbles: true }));
    expect(hostEl.style.getPropertyValue('--rx')).toBe('0deg');
    expect(hostEl.style.getPropertyValue('--ry')).toBe('0deg');
    expect(hostEl.style.getPropertyValue('--mx')).toBe('150%');
    expect(hostEl.style.getPropertyValue('--my')).toBe('50%');
  });
});
