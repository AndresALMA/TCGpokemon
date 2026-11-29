import {
  AfterViewInit,
  Directive,
  ElementRef,
  OnDestroy,
  inject,
  input,
} from '@angular/core';

@Directive({
  selector: '[cardTilt],[appCardMotion]',
  host: {
    class: 'tcg-card',
    '[class.is-dragging]': 'isDragging',
    '[attr.draggable]': '"false"',
    '(pointerdown)': 'onPointerDown($event)',
    '(pointermove)': 'onPointerMove($event)',
    '(pointerup)': 'onPointerEnd($event)',
    '(pointercancel)': 'onPointerEnd($event)',
    '(lostpointercapture)': 'onLostPointerCapture($event)',
    '(contextmenu)': 'onContextMenu($event)',
    '(dragstart)': 'preventNativeInteraction($event)',
    '(selectstart)': 'preventNativeInteraction($event)',
  },
})
export class CardTiltDirective implements AfterViewInit, OnDestroy {
  readonly cardTiltTravel = input(46);

  protected isDragging = false;

  private readonly el = inject(ElementRef<HTMLElement>);
  private pointerId: number | null = null;
  private startX = 0;
  private startY = 0;
  private moved = false;
  private baseTransform = '';
  private cleanupClickBlocker: (() => void) | null = null;
  private resetTimer: ReturnType<typeof setTimeout> | null = null;

  ngAfterViewInit(): void {
    this.disableNativeImageDrag();
    this.resetMotionVars();
  }

  ngOnDestroy(): void {
    this.cleanupClickBlocker?.();
    if (this.resetTimer) clearTimeout(this.resetTimer);
  }

  protected onPointerDown(event: PointerEvent): void {
    if (!event.isPrimary) return;

    event.preventDefault();

    const target = this.el.nativeElement;
    this.cleanupClickBlocker?.();
    if (this.resetTimer) clearTimeout(this.resetTimer);

    this.pointerId = event.pointerId;
    this.startX = event.clientX;
    this.startY = event.clientY;
    this.moved = false;
    this.isDragging = true;
    this.baseTransform = this.currentTransform(target);

    target.style.transition = 'none';
    target.setPointerCapture?.(event.pointerId);
    this.applyMotion(0, 0, event);
  }

  protected onPointerMove(event: PointerEvent): void {
    if (this.pointerId !== event.pointerId) return;

    event.preventDefault();

    const rawX = event.clientX - this.startX;
    const rawY = event.clientY - this.startY;
    const travel = Math.max(0, this.cardTiltTravel());
    const dx = this.clamp(rawX, -travel, travel);
    const dy = this.clamp(rawY, -travel, travel);

    if (Math.hypot(rawX, rawY) > 5) this.moved = true;
    this.applyMotion(dx, dy, event);
  }

  protected onPointerEnd(event: PointerEvent): void {
    if (this.pointerId !== event.pointerId) return;

    const target = this.el.nativeElement;
    if (target.hasPointerCapture?.(event.pointerId)) {
      target.releasePointerCapture(event.pointerId);
    }

    if (this.moved) this.blockNextClick();
    this.finishMotion();
  }

  protected onLostPointerCapture(event: PointerEvent): void {
    if (this.pointerId === event.pointerId) this.finishMotion();
  }

  protected onContextMenu(event: MouseEvent): void {
    event.preventDefault();
  }

  protected preventNativeInteraction(event: Event): void {
    event.preventDefault();
  }

  private finishMotion(): void {
    const target = this.el.nativeElement;
    this.pointerId = null;
    this.isDragging = false;
    this.moved = false;

    target.style.transition = 'transform 620ms cubic-bezier(.16,.86,.22,1), filter 220ms ease, box-shadow 220ms ease';
    target.style.transform = this.composeTransform(0, 0, 0, 0, 1);
    this.resetMotionVars();

    this.resetTimer = setTimeout(() => {
      target.style.removeProperty('transform');
      target.style.removeProperty('transition');
      this.resetTimer = null;
    }, 660);
  }

  private applyMotion(dx: number, dy: number, event: PointerEvent): void {
    const target = this.el.nativeElement;
    const rect = target.getBoundingClientRect();
    const localX = rect.width ? (event.clientX - rect.left) / rect.width : 0.5;
    const localY = rect.height ? (event.clientY - rect.top) / rect.height : 0.5;
    const nx = this.clamp((localX - 0.5) * 2, -1, 1);
    const ny = this.clamp((localY - 0.5) * 2, -1, 1);
    const rx = this.clamp((-ny * 10) + (-dy * 0.05), -14, 14);
    const ry = this.clamp((nx * 10) + (dx * 0.05), -14, 14);

    target.style.setProperty('--rx', `${rx.toFixed(2)}deg`);
    target.style.setProperty('--ry', `${ry.toFixed(2)}deg`);
    target.style.setProperty('--tx', `${dx.toFixed(2)}px`);
    target.style.setProperty('--ty', `${dy.toFixed(2)}px`);
    target.style.setProperty('--scale', '1.03');
    target.style.setProperty('--mx', `${(localX * 100).toFixed(2)}%`);
    target.style.setProperty('--my', `${(localY * 100).toFixed(2)}%`);
    target.style.transform = this.composeTransform(dx, dy, rx, ry, 1.03);
  }

  private composeTransform(dx: number, dy: number, rx: number, ry: number, scale: number): string {
    const base = this.baseTransform && this.baseTransform !== 'none' ? `${this.baseTransform} ` : '';
    return `${base}translate3d(${dx.toFixed(2)}px, ${dy.toFixed(2)}px, 0) rotateX(${rx.toFixed(2)}deg) rotateY(${ry.toFixed(2)}deg) scale(${scale})`;
  }

  private currentTransform(target: HTMLElement): string {
    const inlineTransform = target.style.transform;
    if (inlineTransform && inlineTransform !== 'none') return inlineTransform;
    return getComputedStyle(target).transform;
  }

  private blockNextClick(): void {
    const target = this.el.nativeElement;
    const blocker = (event: MouseEvent) => {
      event.preventDefault();
      event.stopImmediatePropagation();
      this.cleanupClickBlocker?.();
    };

    target.addEventListener('click', blocker, { capture: true, once: true });
    this.cleanupClickBlocker = () => {
      target.removeEventListener('click', blocker, { capture: true });
      this.cleanupClickBlocker = null;
    };
  }

  private disableNativeImageDrag(): void {
    const target = this.el.nativeElement;
    target.setAttribute('draggable', 'false');

    for (const img of target.querySelectorAll('img')) {
      img.setAttribute('draggable', 'false');
    }
  }

  private resetMotionVars(): void {
    const style = this.el.nativeElement.style;
    style.setProperty('--rx', '0deg');
    style.setProperty('--ry', '0deg');
    style.setProperty('--tx', '0px');
    style.setProperty('--ty', '0px');
    style.setProperty('--scale', '1');
    style.setProperty('--mx', '50%');
    style.setProperty('--my', '35%');
  }

  private clamp(value: number, min: number, max: number): number {
    return Math.max(min, Math.min(max, value));
  }
}
