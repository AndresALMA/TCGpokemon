import { ChangeDetectionStrategy, Component, CUSTOM_ELEMENTS_SCHEMA, input } from '@angular/core';

@Component({
  selector: 'app-avatar-viewer',
  standalone: true,
  changeDetection: ChangeDetectionStrategy.OnPush,
  schemas: [CUSTOM_ELEMENTS_SCHEMA],
  template: `
    <model-viewer
      [attr.src]="src()"
      alt="Avatar del jugador"
      auto-rotate
      camera-controls
      shadow-intensity="1"
      style="width: 100%; height: 100%; background: transparent;">
    </model-viewer>
  `,
})
export class AvatarViewerComponent {
  readonly src = input.required<string>();
}
