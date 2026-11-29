import { ChangeDetectionStrategy, Component } from '@angular/core';
import { RouterOutlet } from '@angular/router';

@Component({
  selector: 'app-auth-layout',
  standalone: true,
  changeDetection: ChangeDetectionStrategy.OnPush,
  imports: [RouterOutlet],
  template: `
    <div class="min-h-dvh bg-od-bg flex items-center justify-center p-4 relative overflow-hidden">
      <!-- Ambient glows -->
      <div class="absolute top-1/4 left-1/3 w-96 h-96 rounded-full opacity-[0.07] blur-[120px] pointer-events-none"
        style="background: #818cf8;"></div>
      <div class="absolute bottom-1/3 right-1/4 w-80 h-80 rounded-full opacity-[0.06] blur-[100px] pointer-events-none"
        style="background: #c084fc;"></div>

      <div class="relative z-10 w-full max-w-sm">
        <router-outlet />
      </div>
    </div>
  `,
})
export class AuthLayout {}
