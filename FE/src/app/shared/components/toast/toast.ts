import { ChangeDetectionStrategy, Component, inject } from '@angular/core';
import { ToastService, ToastType } from '../../../core/services/toast.service';

@Component({
  selector: 'app-toast',
  standalone: true,
  changeDetection: ChangeDetectionStrategy.OnPush,
  imports: [],
  template: `
    <div class="fixed bottom-4 right-4 z-[9999] flex flex-col gap-2 pointer-events-none" aria-live="polite">
      @for (toast of service.toasts(); track toast.id) {
        <div
          class="pointer-events-auto flex items-start gap-3 px-4 py-3 rounded-xl min-w-[280px] max-w-[360px] animate-fade-in
            bg-[rgba(19,19,31,0.92)] backdrop-blur-[12px] border border-white/8 border-l-4 shadow-glass"
          [style.border-left-color]="borderColor(toast.type)"
          role="alert">
          <i class="leading-none mt-0.5 flex-shrink-0 text-sm" [class]="icon(toast.type)"
            [style.color]="borderColor(toast.type)"></i>
          <p class="text-sm text-slate-200 flex-1 font-body leading-snug">{{ toast.message }}</p>
          <button (click)="service.dismiss(toast.id)" aria-label="Cerrar"
            class="text-slate-500 hover:text-white transition-colors duration-150 flex-shrink-0 -mr-1">
            <i class="fi fi-rr-cross text-xs leading-none"></i>
          </button>
        </div>
      }
    </div>
  `,
})
export class ToastComponent {
  readonly service = inject(ToastService);

  borderColor(type: ToastType): string {
    const map: Record<ToastType, string> = {
      info:    '#818cf8',
      success: '#10b981',
      warning: '#fbbf24',
      error:   '#ef4444',
      neutral: '#6b7280',
    };
    return map[type];
  }

  icon(type: ToastType): string {
    const map: Record<ToastType, string> = {
      info:    'fi fi-rr-info',
      success: 'fi fi-rr-check',
      warning: 'fi fi-rr-triangle-warning',
      error:   'fi fi-rr-cross-circle',
      neutral: 'fi fi-rr-circle',
    };
    return map[type];
  }
}
