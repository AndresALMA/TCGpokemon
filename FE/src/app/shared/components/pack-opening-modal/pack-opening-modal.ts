import {
  ChangeDetectionStrategy,
  Component,
  DestroyRef,
  effect,
  inject,
  input,
  output,
  signal,
} from '@angular/core';

export interface PackOpeningCard {
  id: string;
  name: string;
  imageUrl: string | null;
  detail?: string;
}

type OpeningStage = 'sealed' | 'requesting' | 'opening' | 'revealed';

@Component({
  selector: 'app-pack-opening-modal',
  templateUrl: './pack-opening-modal.html',
  styleUrl: './pack-opening-modal.css',
  changeDetection: ChangeDetectionStrategy.OnPush,
  host: {
    '(document:keydown.escape)': 'requestClose()',
  },
})
export class PackOpeningModal {
  readonly isOpen = input(false);
  readonly packImage = input.required<string>();
  readonly cards = input<readonly PackOpeningCard[]>([]);
  readonly loading = input(false);
  readonly confirmed = input(false);
  readonly error = input<string | null>(null);

  readonly openRequest = output<void>();
  readonly complete = output<void>();
  readonly close = output<void>();

  readonly stage = signal<OpeningStage>('sealed');
  readonly cutProgress = signal(0);
  readonly particles = Array.from({ length: 18 }, (_, index) => index);

  private readonly destroyRef = inject(DestroyRef);
  private readonly timers = new Set<ReturnType<typeof setTimeout>>();
  private activePointerId: number | null = null;
  private dragStartX = 0;
  private dragWidth = 1;

  constructor() {
    effect(() => {
      if (this.isOpen()) {
        this.reset();
      }
    });

    effect(() => {
      if (this.confirmed() && this.stage() === 'requesting') {
        this.beginOpening();
      }
    });

    effect(() => {
      if (this.error() && !this.loading() && this.stage() === 'requesting') {
        this.stage.set('sealed');
        this.cutProgress.set(0);
      }
    });

    this.destroyRef.onDestroy(() => this.clearTimers());
  }

  onPointerDown(event: PointerEvent): void {
    if (this.stage() !== 'sealed' || event.button !== 0) return;
    const target = event.currentTarget;
    if (!(target instanceof HTMLElement)) return;

    this.activePointerId = event.pointerId;
    this.dragStartX = event.clientX;
    this.dragWidth = Math.max(target.getBoundingClientRect().width, 1);
    target.setPointerCapture(event.pointerId);
    this.cutProgress.set(0);
  }

  onPointerMove(event: PointerEvent): void {
    if (this.activePointerId !== event.pointerId || this.stage() !== 'sealed') return;
    const progress = ((event.clientX - this.dragStartX) / this.dragWidth) * 100;
    this.cutProgress.set(Math.max(0, Math.min(progress, 100)));

    if (progress >= 80) {
      this.confirmCut();
    }
  }

  onPointerUp(event: PointerEvent): void {
    if (this.activePointerId !== event.pointerId) return;
    this.activePointerId = null;
    if (this.cutProgress() < 80) this.cutProgress.set(0);
  }

  openWithKeyboard(): void {
    if (this.stage() !== 'sealed') return;
    this.cutProgress.set(100);
    this.confirmCut();
  }

  retry(): void {
    if (this.stage() !== 'sealed' || this.loading()) return;
    this.stage.set('requesting');
    this.openRequest.emit();
  }

  requestClose(): void {
    if (!this.isOpen() || this.stage() === 'requesting' || this.stage() === 'opening') return;
    this.close.emit();
  }

  finish(): void {
    if (this.stage() !== 'revealed') return;
    this.complete.emit();
  }

  cardFallback(event: Event): void {
    const image = event.currentTarget;
    if (image instanceof HTMLImageElement) {
      image.src = '/img/ptcgl/ptcgl/recursos_base/cardBack.png';
    }
  }

  private confirmCut(): void {
    if (this.stage() !== 'sealed') return;
    this.activePointerId = null;
    this.cutProgress.set(100);
    this.stage.set('requesting');
    this.openRequest.emit();
  }

  private beginOpening(): void {
    this.stage.set('opening');
    this.schedule(() => this.stage.set('revealed'), 900);
  }

  private reset(): void {
    this.clearTimers();
    this.activePointerId = null;
    this.cutProgress.set(0);
    this.stage.set('sealed');
  }

  private schedule(callback: () => void, delay: number): void {
    const timer = setTimeout(() => {
      this.timers.delete(timer);
      callback();
    }, delay);
    this.timers.add(timer);
  }

  private clearTimers(): void {
    for (const timer of this.timers) clearTimeout(timer);
    this.timers.clear();
  }
}
