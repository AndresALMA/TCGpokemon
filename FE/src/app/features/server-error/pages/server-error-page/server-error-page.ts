import { ChangeDetectionStrategy, Component, OnInit, signal } from '@angular/core';
import { Router } from '@angular/router';
import { Title } from '@angular/platform-browser';
import { ParticleBackgroundComponent } from '../../../profile/components/particle-background/particle-background.component';

/**
 * Página 500 — se muestra cuando el backend responde con un error de servidor
 * (5xx) o no responde (status 0). La dispara automáticamente el
 * `serverErrorInterceptor`, que redirige acá ante un fallo de infraestructura.
 *
 * Sigue el mismo patrón que la 404 (standalone, single-file, fondo de partículas
 * + sprite animado de Pokémon Showdown), pero a diferencia de la 404 ofrece un
 * CTA de "Reintentar" porque un error de servidor suele ser transitorio.
 */
@Component({
  selector: 'app-server-error-page',
  standalone: true,
  changeDetection: ChangeDetectionStrategy.OnPush,
  imports: [ParticleBackgroundComponent],
  styles: [`
    :host { display: block; }

    .se-code {
      font-family: 'Press Start 2P', 'Fira Code', monospace;
      line-height: 1;
      background: linear-gradient(180deg, #fff, #fca5a5);
      -webkit-background-clip: text;
      background-clip: text;
      color: transparent;
      text-shadow: 0 0 28px rgba(239, 68, 68, 0.4);
    }

    /* El Pokémon tiembla/se sacude como si estuviera mareado */
    .se-dizzy {
      image-rendering: pixelated;
      animation: se-shake 1.4s ease-in-out infinite;
      transform-origin: bottom center;
      filter: drop-shadow(0 8px 10px rgba(0, 0, 0, 0.45));
    }

    @keyframes se-shake {
      0%, 100% { transform: translateX(0) rotate(-3deg); }
      25%      { transform: translateX(-4px) rotate(2deg); }
      50%      { transform: translateX(4px) rotate(-2deg); }
      75%      { transform: translateX(-3px) rotate(3deg); }
    }

    .se-stage { position: relative; }
    .se-stage::after {
      content: '';
      position: absolute;
      left: 50%;
      bottom: -8px;
      transform: translateX(-50%);
      width: min(60%, 240px);
      height: 14px;
      border-radius: 50%;
      background: radial-gradient(ellipse, rgba(239, 68, 68, 0.35), transparent 70%);
      filter: blur(2px);
    }

    @media (prefers-reduced-motion: reduce) {
      .se-dizzy { animation: none; }
    }
  `],
  template: `
    <div class="od-page-shell relative min-h-screen overflow-hidden flex items-center justify-center px-4 py-12 sm:py-20">
      <app-particle-background theme="fire" />

      <div class="relative z-10 w-full max-w-xl text-center flex flex-col items-center gap-5 sm:gap-7">

        <div class="se-code text-7xl sm:text-9xl font-900 tracking-tight">500</div>

        <!-- Pokémon mareado por el error -->
        <div class="se-stage flex items-end justify-center -mt-2">
          <img
            [src]="spriteUrl(mascot())"
            [alt]="mascot()"
            class="se-dizzy h-24 w-24 sm:h-32 sm:w-32 object-contain"
            loading="eager"
            (error)="onSpriteError($event)" />
        </div>

        <h1 class="font-heading text-2xl sm:text-4xl font-800 text-white tracking-tight px-2">
          El servidor se mareó
        </h1>

        <p class="font-body text-sm sm:text-base text-slate-400 max-w-md px-2">
          Algo salió mal de nuestro lado y el servidor no pudo responder.
          No es culpa tuya — probá de nuevo en unos segundos.
        </p>

        <div class="flex flex-col sm:flex-row items-center gap-3">
          <button
            type="button"
            (click)="retry()"
            class="od-btn-primary inline-flex items-center gap-2 rounded-xl px-6 py-3 font-heading font-700 text-sm uppercase tracking-widest cursor-pointer transition-transform hover:-translate-y-0.5">
            <i class="fi fi-rr-refresh text-sm leading-none"></i>
            Reintentar
          </button>

          <button
            type="button"
            (click)="goHome()"
            class="inline-flex items-center gap-2 rounded-xl px-6 py-3 font-heading font-700 text-sm uppercase tracking-widest
              text-slate-300 border border-white/15 hover:border-white/30 hover:text-white cursor-pointer transition-all">
            <i class="fi fi-rr-home text-sm leading-none"></i>
            Volver al Lobby
          </button>
        </div>
      </div>
    </div>
  `,
})
export class ServerErrorPage implements OnInit {
  /** Pokémon asociados a "algo salió mal" (confundidos / mareados). */
  private static readonly POOL = ['psyduck', 'slowpoke', 'wobbuffet', 'magikarp', 'ditto'];

  /** Mascota elegida al azar al cargar la página. */
  readonly mascot = signal<string>('psyduck');

  constructor(
    private readonly router: Router,
    private readonly title: Title,
  ) {}

  ngOnInit(): void {
    this.title.setTitle('500 — Error del servidor | Pokémon TCG');
    const pool = ServerErrorPage.POOL;
    this.mascot.set(pool[Math.floor(Math.random() * pool.length)]);
  }

  spriteUrl(name: string): string {
    return `https://play.pokemonshowdown.com/sprites/ani/${name}.gif`;
  }

  /** Si un sprite animado no existe, caemos al sprite estático (mismo dominio). */
  onSpriteError(event: Event): void {
    const img = event.target as HTMLImageElement;
    if (img.src.includes('/ani/')) {
      img.src = img.src.replace('/ani/', '/gen5/');
    }
  }

  retry(): void {
    // Vuelve a la pantalla anterior y fuerza una recarga del estado.
    const previous = history.length > 1 ? -1 : 0;
    if (previous) {
      history.back();
    } else {
      this.router.navigate(['/lobby']);
    }
  }

  goHome(): void {
    this.router.navigate(['/lobby']);
  }
}
