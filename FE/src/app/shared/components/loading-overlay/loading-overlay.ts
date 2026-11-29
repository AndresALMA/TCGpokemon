import { ChangeDetectionStrategy, Component, input } from '@angular/core';

@Component({
  selector: 'app-loading-overlay',
  standalone: true,
  changeDetection: ChangeDetectionStrategy.OnPush,
  template: `
    @if (visible()) {
      <div class="fixed inset-0 z-[9998] flex items-center justify-center
        bg-od-bg/70 backdrop-blur-[6px]" role="status" aria-label="Cargando…">
        <div class="flex flex-col items-center gap-4">
          <div class="w-10 h-10 rounded-full border-2 border-holo-via border-t-transparent animate-spin"></div>
          @if (message()) {
            <p class="text-sm text-slate-400 font-body">{{ message() }}</p>
          }
        </div>
      </div>
    }
  `,
})
export class LoadingOverlay {
  visible = input(false);
  message = input('');
}
