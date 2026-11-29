import {
  AfterViewInit,
  ChangeDetectionStrategy,
  Component,
  ElementRef,
  NgZone,
  OnDestroy,
  inject,
  input,
  signal,
} from '@angular/core';
import { CosmeticItem } from '../../../core/services/cosmetics.service';

/**
 * Mascota Pokémon que deambula libremente DENTRO de su contenedor padre
 * (pensada para vivir en el `.elemental-overlay-container` de la tarjeta de
 * entrenador). Camina hacia puntos aleatorios, se frena cada tanto para tirar
 * un comentario, y al hacerle click revela el easter egg en consola.
 *
 * El componente se posiciona en absoluto y mide su `offsetParent` en runtime,
 * por eso queda confinado al recuadro del overlay y nunca se sale.
 */
@Component({
  selector: 'app-roaming-pet',
  standalone: true,
  changeDetection: ChangeDetectionStrategy.OnPush,
  styles: [`
    :host {
      position: absolute;
      left: 0;
      top: 0;
      width: var(--pet-size, 52px);
      height: var(--pet-size, 52px);
      z-index: 2;
      pointer-events: none; /* el contenedor no captura; sólo la mascota */
      will-change: transform;
      transition: transform var(--pet-walk, 2.4s) cubic-bezier(0.45, 0, 0.55, 1);
    }

    .pet-sprite {
      width: 100%;
      height: 100%;
      object-fit: contain;
      image-rendering: pixelated;
      cursor: pointer;
      pointer-events: auto;
      filter: drop-shadow(0 4px 5px rgba(0, 0, 0, 0.5));
      animation: pet-bob 0.85s ease-in-out infinite;
      transition: transform 0.15s ease;
    }
    .pet-sprite:hover { transform: scale(1.12); }
    .pet-sprite.facing-left { transform: scaleX(-1); }
    .pet-sprite.facing-left:hover { transform: scaleX(-1) scale(1.12); }

    @keyframes pet-bob {
      0%, 100% { translate: 0 0; }
      50%      { translate: 0 -4px; }
    }

    /* Globo de diálogo */
    .pet-bubble {
      position: absolute;
      bottom: calc(100% + 6px);
      left: 50%;
      transform: translateX(-50%);
      white-space: nowrap;
      max-width: 160px;
      padding: 5px 9px;
      border-radius: 10px;
      background: rgba(10, 10, 18, 0.92);
      border: 1px solid rgba(255, 255, 255, 0.14);
      box-shadow: 0 6px 16px rgba(0, 0, 0, 0.45);
      color: #e2e8f0;
      font-size: 10px;
      font-weight: 600;
      letter-spacing: 0.01em;
      pointer-events: none;
      animation: bubble-pop 0.25s cubic-bezier(0.34, 1.56, 0.64, 1);
    }
    .pet-bubble::after {
      content: '';
      position: absolute;
      top: 100%;
      left: 50%;
      transform: translateX(-50%);
      border: 5px solid transparent;
      border-top-color: rgba(10, 10, 18, 0.92);
    }
    @keyframes bubble-pop {
      from { opacity: 0; transform: translateX(-50%) translateY(4px) scale(0.85); }
      to   { opacity: 1; transform: translateX(-50%) translateY(0) scale(1); }
    }

    @media (prefers-reduced-motion: reduce) {
      :host { transition: none; }
      .pet-sprite { animation: none; }
    }
  `],
  template: `
    @if (bubble()) {
      <div class="pet-bubble">{{ bubble() }}</div>
    }
    <img
      class="pet-sprite"
      [class.facing-left]="facingLeft()"
      [src]="pet().sprite"
      [alt]="pet().name"
      (click)="onPetClick()"
      (error)="onSpriteError($event)" />
  `,
})
export class RoamingPetComponent implements AfterViewInit, OnDestroy {
  /** Mascota equipada a renderizar. */
  readonly pet = input.required<CosmeticItem>();

  private readonly host = inject(ElementRef<HTMLElement>);
  private readonly zone = inject(NgZone);

  readonly facingLeft = signal(false);
  readonly bubble = signal<string | null>(null);

  private timer: ReturnType<typeof setTimeout> | null = null;
  private bubbleTimer: ReturnType<typeof setTimeout> | null = null;
  private alive = true;

  private static readonly COMMENTS = [
    '¿Buscás algo? 👀',
    '¡Hola, entrenador!',
    'Hace frío acá arriba ❄️',
    'Linda colección 😎',
    'Pst... apretame 👆',
    '¡A entrenar! 💪',
    '¿Jugamos una?',
    'Zzz... 😴',
    'Hoy me siento legendario ✨',
    '¡Atrápalos a todos!',
  ];

  ngAfterViewInit(): void {
    // Posición inicial aleatoria y arranque del paseo fuera de Angular.
    this.zone.runOutsideAngular(() => {
      this.placeRandom();
      this.scheduleNextStep(600);
    });
  }

  ngOnDestroy(): void {
    this.alive = false;
    if (this.timer) clearTimeout(this.timer);
    if (this.bubbleTimer) clearTimeout(this.bubbleTimer);
  }

  onPetClick(): void {
    // El easter egg pedido — visible en la consola del navegador.
    console.log('Easter Egg, Santoro aprobame');
    this.zone.run(() => this.say('¡Easter Egg! 🥚'));
  }

  onSpriteError(event: Event): void {
    const img = event.target as HTMLImageElement;
    if (img.src.includes('/ani/')) {
      img.src = img.src.replace('/ani/', '/gen5/');
    }
  }

  private bounds(): { w: number; h: number } {
    const parent = (this.host.nativeElement.offsetParent as HTMLElement) ?? this.host.nativeElement.parentElement;
    const size = this.host.nativeElement.offsetWidth || 52;
    return {
      w: Math.max(0, (parent?.clientWidth ?? 200) - size),
      h: Math.max(0, (parent?.clientHeight ?? 200) - size),
    };
  }

  private placeRandom(): void {
    const { w, h } = this.bounds();
    const x = Math.random() * w;
    const y = Math.random() * h;
    this.host.nativeElement.style.transition = 'none';
    this.host.nativeElement.style.transform = `translate(${x}px, ${y}px)`;
    this.lastX = x;
  }

  private lastX = 0;

  private scheduleNextStep(delay: number): void {
    this.timer = setTimeout(() => this.step(), delay);
  }

  private step(): void {
    if (!this.alive) return;

    const { w, h } = this.bounds();
    const targetX = Math.random() * w;
    const targetY = Math.random() * h;

    // Mira hacia donde camina.
    const goingLeft = targetX < this.lastX;
    this.lastX = targetX;
    this.zone.run(() => this.facingLeft.set(goingLeft));

    const el = this.host.nativeElement;
    el.style.transition = `transform var(--pet-walk, 2.4s) cubic-bezier(0.45, 0, 0.55, 1)`;
    el.style.transform = `translate(${targetX}px, ${targetY}px)`;

    // Al llegar: pausa, y a veces un comentario, antes de seguir.
    const walkMs = 2400;
    const pauseMs = 700 + Math.random() * 1800;
    this.timer = setTimeout(() => {
      if (!this.alive) return;
      if (Math.random() < 0.4) {
        const msg = RoamingPetComponent.COMMENTS[
          Math.floor(Math.random() * RoamingPetComponent.COMMENTS.length)
        ];
        this.zone.run(() => this.say(msg));
      }
      this.scheduleNextStep(pauseMs);
    }, walkMs);
  }

  private say(message: string): void {
    this.bubble.set(message);
    if (this.bubbleTimer) clearTimeout(this.bubbleTimer);
    this.bubbleTimer = setTimeout(() => this.zone.run(() => this.bubble.set(null)), 2600);
  }
}
