import { ChangeDetectionStrategy, Component, computed, input } from '@angular/core';
import { StatusEffectSet } from '../../../shared/models/game.model';

interface StatusIcon {
  key: string;
  icon: string;
  label: string;
}

@Component({
  selector: 'app-status-badge',
  changeDetection: ChangeDetectionStrategy.OnPush,
  template: `
    <span role="status" class="inline-flex gap-0.5">
      @for (s of activeStatuses(); track s.key) {
        <span [attr.aria-label]="s.label" class="text-sm" [title]="s.label">{{ s.icon }}</span>
      }
    </span>
  `,
})
export class StatusBadgeComponent {
  readonly statusConditions = input.required<StatusEffectSet>();

  protected readonly activeStatuses = computed<StatusIcon[]>(() => {
    const sc = this.statusConditions();
    const result: StatusIcon[] = [];

    if (sc.burned) result.push({ key: 'burned', icon: '🔥', label: 'Quemado' });
    if (sc.poisoned) result.push({ key: 'poisoned', icon: '☠️', label: 'Envenenado' });
    if (sc.exclusiveCondition === 'ASLEEP') result.push({ key: 'asleep', icon: '💤', label: 'Dormido' });
    if (sc.exclusiveCondition === 'CONFUSED') result.push({ key: 'confused', icon: '😵', label: 'Confuso' });
    if (sc.exclusiveCondition === 'PARALYZED') result.push({ key: 'paralyzed', icon: '⚡', label: 'Paralizado' });

    return result;
  });
}
