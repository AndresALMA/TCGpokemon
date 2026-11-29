import { ChangeDetectionStrategy, Component, inject } from '@angular/core';
import { ActionLogService } from '../../../core/services/action-log.service';

@Component({
  selector: 'app-action-log',
  standalone: true,
  changeDetection: ChangeDetectionStrategy.OnPush,
  template: `
    <div
      class="flex flex-col gap-1 overflow-y-auto max-h-full"
      data-testid="action-log"
    >
      @for (item of actionLogService.items(); track item.id) {
        <div
          class="flex items-start justify-between gap-2 text-xs"
          data-testid="action-log-item"
        >
          <span class="flex-1">{{ item.message }}</span>
          <span class="shrink-0 font-bold opacity-60">T{{ item.turn }}</span>
        </div>
      }
    </div>
  `,
})
export class ActionLogComponent {
  readonly actionLogService = inject(ActionLogService);
}
