import {
  ChangeDetectionStrategy,
  Component,
  CUSTOM_ELEMENTS_SCHEMA,
  ElementRef,
  input,
  viewChild,
  effect,
} from '@angular/core';

/** Estados de animación soportados por los GLB animados (hoy solo Mewtwo). */
export type PetAnimationState = 'idle' | 'greet' | 'victory';

@Component({
  selector: 'app-pet-viewer',
  standalone: true,
  changeDetection: ChangeDetectionStrategy.OnPush,
  schemas: [CUSTOM_ELEMENTS_SCHEMA],
  template: `
    @if (glbPath()) {
      <model-viewer
        #viewer
        [attr.src]="glbPath()"
        alt="Mascota Pokémon"
        [attr.orientation]="orientation()"
        [attr.auto-rotate]="autoRotate() && !hasAnimations() ? '' : null"
        [attr.animation-name]="animationState() === 'idle' ? idleClip() : null"
        [attr.autoplay]="hasAnimations() ? '' : null"
        shadow-intensity="0.6"
        [attr.camera-controls]="cameraControls() ? '' : null"
        style="width: 100%; height: 100%; background: transparent;"
        [class]="animating() ? 'pet-attacking' : ''"
      ></model-viewer>
    } @else {
      <div class="pet-silhouette">
        <svg
          viewBox="0 0 64 64"
          fill="none"
          xmlns="http://www.w3.org/2000/svg"
          class="w-full h-full opacity-20"
        >
          <circle cx="32" cy="32" r="28" stroke="currentColor" stroke-width="2" />
          <path
            d="M32 8 Q48 20 48 32 Q48 44 32 56 Q16 44 16 32 Q16 20 32 8Z"
            fill="currentColor"
            opacity="0.3"
          />
          <circle cx="32" cy="32" r="6" fill="currentColor" opacity="0.5" />
          <line x1="4" y1="32" x2="26" y2="32" stroke="currentColor" stroke-width="2" />
          <line x1="38" y1="32" x2="60" y2="32" stroke="currentColor" stroke-width="2" />
        </svg>
      </div>
    }
  `,
  host: {
    '[class]': '"pet-viewer-host size-" + size()',
  },
})
export class PetViewerComponent {
  readonly glbPath = input<string | null>(null);
  readonly size = input<'sm' | 'md' | 'lg'>('md');
  readonly animating = input(false);
  readonly cameraControls = input(false);
  /** Auto-rotate static models (no effect on animated GLBs). Disable for manual-only inspection. */
  readonly autoRotate = input(true);
  /** model-viewer "roll pitch yaw" to fix the model's facing (e.g. turn it toward the board). */
  readonly orientation = input<string | null>(null);

  /** Si el GLB trae clips nombrados (hoy solo Mewtwo); desactiva auto-rotate y usa el clip idle en loop. */
  readonly hasAnimations = input(false);
  /** Estado deseado: idle = loop; greet/victory = clip one-shot que vuelve a idle al terminar. */
  readonly animationState = input<PetAnimationState>('idle');
  readonly idleClip = input('idle');
  readonly greetClip = input('greet');
  readonly victoryClip = input('victory');

  private readonly viewerRef = viewChild<ElementRef<HTMLElement>>('viewer');

  constructor() {
    effect(() => {
      const state = this.animationState();
      const el = this.viewerRef()?.nativeElement as
        | (HTMLElement & {
            loaded?: boolean;
            animationName?: string;
            play?: (opts?: { repetitions?: number }) => void;
          })
        | undefined;
      if (!el || !this.hasAnimations() || state === 'idle') return;

      const clip = state === 'greet' ? this.greetClip() : this.victoryClip();
      const playOnce = () => {
        el.animationName = clip;
        el.play?.({ repetitions: 1 });
      };
      const revertToIdle = () => {
        el.animationName = this.idleClip();
        el.play?.({ repetitions: Infinity });
      };

      if (el.loaded) playOnce();
      else el.addEventListener('load', playOnce, { once: true });
      el.addEventListener('finished', revertToIdle, { once: true });
    });
  }
}
