import { ChangeDetectionStrategy, Component, input } from '@angular/core';

@Component({
  selector: 'app-skeleton',
  standalone: true,
  changeDetection: ChangeDetectionStrategy.OnPush,
  template: `
    <div
      class="animate-pulse rounded-lg bg-white/5"
      [style.width]="width()"
      [style.height]="height()">
    </div>
  `,
})
export class SkeletonLoader {
  width  = input('100%');
  height = input('1.25rem');
}
