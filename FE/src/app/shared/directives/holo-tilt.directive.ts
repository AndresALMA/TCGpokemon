import { Directive, ElementRef, HostListener, inject } from '@angular/core';

@Directive({
  selector: '[holoTilt]',
  standalone: true,
})
export class HoloTiltDirective {
  private el = inject(ElementRef<HTMLElement>);

  @HostListener('mousemove', ['$event'])
  onMouseMove(event: MouseEvent): void {
    const rect = this.el.nativeElement.getBoundingClientRect();
    const x = (event.clientX - rect.left) / rect.width;
    const y = (event.clientY - rect.top) / rect.height;
    const rx = (y - 0.5) * -10;
    const ry = (x - 0.5) * 10;
    const style = this.el.nativeElement.style;
    style.setProperty('--rx', `${rx}deg`);
    style.setProperty('--ry', `${ry}deg`);
    style.setProperty('--mx', `${x * 100}%`);
    style.setProperty('--my', `${y * 100}%`);
  }

  @HostListener('mouseleave')
  onMouseLeave(): void {
    const style = this.el.nativeElement.style;
    style.setProperty('--rx', '0deg');
    style.setProperty('--ry', '0deg');
    style.setProperty('--mx', '150%');
    style.setProperty('--my', '50%');
  }
}
