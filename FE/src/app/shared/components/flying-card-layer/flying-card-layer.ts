import { ChangeDetectionStrategy, Component } from '@angular/core';

@Component({
  selector: 'app-flying-card-layer',
  template: `
    <section
      class="flying-card-layer"
      data-animation-layer="flying-card-layer"
      aria-hidden="true"
    ></section>
  `,
  changeDetection: ChangeDetectionStrategy.OnPush,
})
export class FlyingCardLayer {}
