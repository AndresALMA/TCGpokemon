import { fakeAsync, TestBed, tick } from '@angular/core/testing';
import { PackOpeningModal } from './pack-opening-modal';

describe('PackOpeningModal', () => {
  function createComponent() {
    const fixture = TestBed.createComponent(PackOpeningModal);
    fixture.componentRef.setInput('packImage', '/img/sobre2-transparent.png');
    fixture.componentRef.setInput('isOpen', true);
    fixture.detectChanges();
    return { fixture, component: fixture.componentInstance };
  }

  beforeEach(() => {
    TestBed.configureTestingModule({ imports: [PackOpeningModal] });
  });

  it('keeps the pack sealed when a pointer drag does not reach the threshold', () => {
    const { fixture, component } = createComponent();
    const interaction = fixture.nativeElement.querySelector('.pack-interaction') as HTMLElement;
    spyOn(interaction, 'getBoundingClientRect').and.returnValue({ width: 200 } as DOMRect);
    interaction.setPointerCapture = jasmine.createSpy('setPointerCapture');

    component.onPointerDown({
      button: 0,
      pointerId: 1,
      clientX: 10,
      currentTarget: interaction,
    } as unknown as PointerEvent);
    component.onPointerMove({ pointerId: 1, clientX: 110 } as PointerEvent);
    component.onPointerUp({ pointerId: 1 } as PointerEvent);

    expect(component.stage()).toBe('sealed');
    expect(component.cutProgress()).toBe(0);
  });

  it('requests confirmation once the horizontal cut reaches 80 percent', () => {
    const { fixture, component } = createComponent();
    const interaction = fixture.nativeElement.querySelector('.pack-interaction') as HTMLElement;
    spyOn(interaction, 'getBoundingClientRect').and.returnValue({ width: 200 } as DOMRect);
    interaction.setPointerCapture = jasmine.createSpy('setPointerCapture');
    spyOn(component.openRequest, 'emit');

    component.onPointerDown({
      button: 0,
      pointerId: 2,
      clientX: 10,
      currentTarget: interaction,
    } as unknown as PointerEvent);
    component.onPointerMove({ pointerId: 2, clientX: 175 } as PointerEvent);

    expect(component.cutProgress()).toBe(100);
    expect(component.stage()).toBe('requesting');
    expect(component.openRequest.emit).toHaveBeenCalledTimes(1);
  });

  it('plays the opening stage only after the parent confirms the claim', fakeAsync(() => {
    const { fixture, component } = createComponent();
    component.openWithKeyboard();
    expect(component.stage()).toBe('requesting');

    fixture.componentRef.setInput('confirmed', true);
    fixture.detectChanges();
    TestBed.tick();
    expect(component.stage()).toBe('opening');

    tick(900);
    expect(component.stage()).toBe('revealed');
  }));

  it('requestClose emits close when stage is sealed and isOpen is true', () => {
    const { fixture, component } = createComponent();
    spyOn(component.close, 'emit');
    component.requestClose();
    expect(component.close.emit).toHaveBeenCalled();
  });

  it('requestClose does nothing when stage is requesting', () => {
    const { component } = createComponent();
    spyOn(component.close, 'emit');
    component['stage'].set('requesting');
    component.requestClose();
    expect(component.close.emit).not.toHaveBeenCalled();
  });

  it('requestClose does nothing when stage is opening', () => {
    const { component } = createComponent();
    spyOn(component.close, 'emit');
    component['stage'].set('opening');
    component.requestClose();
    expect(component.close.emit).not.toHaveBeenCalled();
  });

  it('finish emits complete when stage is revealed', () => {
    const { component } = createComponent();
    spyOn(component.complete, 'emit');
    component['stage'].set('revealed');
    component.finish();
    expect(component.complete.emit).toHaveBeenCalled();
  });

  it('finish does nothing when stage is not revealed', () => {
    const { component } = createComponent();
    spyOn(component.complete, 'emit');
    component.finish();
    expect(component.complete.emit).not.toHaveBeenCalled();
  });

  it('retry sets stage to requesting and emits openRequest', () => {
    const { component } = createComponent();
    spyOn(component.openRequest, 'emit');
    component.retry();
    expect(component.stage()).toBe('requesting');
    expect(component.openRequest.emit).toHaveBeenCalled();
  });

  it('retry does nothing when not sealed', () => {
    const { component } = createComponent();
    spyOn(component.openRequest, 'emit');
    component['stage'].set('requesting');
    component.retry();
    expect(component.openRequest.emit).not.toHaveBeenCalled();
  });

  it('onPointerDown does nothing for non-zero button', () => {
    const { fixture, component } = createComponent();
    const interaction = fixture.nativeElement.querySelector('.pack-interaction') as HTMLElement;
    interaction.setPointerCapture = jasmine.createSpy();
    component.onPointerDown({ button: 2, pointerId: 1, clientX: 10, currentTarget: interaction } as unknown as PointerEvent);
    expect(interaction.setPointerCapture).not.toHaveBeenCalled();
  });

  it('onPointerMove does nothing for wrong pointerId', () => {
    const { fixture, component } = createComponent();
    const interaction = fixture.nativeElement.querySelector('.pack-interaction') as HTMLElement;
    spyOn(interaction, 'getBoundingClientRect').and.returnValue({ width: 200 } as DOMRect);
    interaction.setPointerCapture = jasmine.createSpy();

    component.onPointerDown({ button: 0, pointerId: 1, clientX: 10, currentTarget: interaction } as unknown as PointerEvent);
    component.onPointerMove({ pointerId: 99, clientX: 100 } as PointerEvent); // wrong id
    expect(component.cutProgress()).toBe(0);
  });

  it('error input resets stage to sealed when requesting', () => {
    const { fixture, component } = createComponent();
    component['stage'].set('requesting');
    fixture.componentRef.setInput('error', 'some error');
    fixture.detectChanges();
    TestBed.tick();
    expect(component.stage()).toBe('sealed');
  });

  it('openWithKeyboard does nothing when stage is not sealed', () => {
    const { component } = createComponent();
    component['stage'].set('requesting');
    component.openWithKeyboard();
    expect(component.stage()).toBe('requesting');
  });

  it('cardFallback sets img src to fallback path', () => {
    const { component } = createComponent();
    const img = document.createElement('img');
    component.cardFallback({ currentTarget: img } as unknown as Event);
    expect(img.src).toContain('cardBack.png');
  });
});
