import { ChangeDetectionStrategy, Component, OnInit, signal } from '@angular/core';
import { Router } from '@angular/router';
import { Title } from '@angular/platform-browser';
import { ParticleBackgroundComponent } from '../../../profile/components/particle-background/particle-background.component';

/**
 * Página 404 — se muestra cuando el usuario navega a una ruta inexistente.
 *
 * Inspirada en el patrón "8bit not-found" (retro), portada a Angular standalone:
 * en vez del personaje fijo muestra Pokémon aleatorios "bailando" usando los
 * sprites animados de Pokémon Showdown, reforzados con una animación CSS propia.
 * El CTA devuelve al usuario al lobby (página principal).
 */
@Component({
  selector: 'app-not-found-page',
  standalone: true,
  changeDetection: ChangeDetectionStrategy.OnPush,
  imports: [ParticleBackgroundComponent],
  styles: [`
    :host { display: block; }

    .nf-code {
      font-family: 'Press Start 2P', 'Fira Code', monospace;
      line-height: 1;
      background: linear-gradient(180deg, #fff, #94a3b8);
      -webkit-background-clip: text;
      background-clip: text;
      color: transparent;
      text-shadow: 0 0 28px rgba(139, 92, 246, 0.35);
    }

    /* Cada Pokémon baila con un offset distinto para que no vayan sincronizados */
    .nf-dancer {
      image-rendering: pixelated;
      animation: nf-dance 0.9s ease-in-out infinite;
      transform-origin: bottom center;
      filter: drop-shadow(0 8px 10px rgba(0, 0, 0, 0.45));
    }
    .nf-dancer:nth-child(2) { animation-delay: 0.15s; animation-duration: 1.05s; }
    .nf-dancer:nth-child(3) { animation-delay: 0.3s;  animation-duration: 0.8s; }

    @keyframes nf-dance {
      0%   { transform: translateY(0) rotate(-5deg) scaleY(0.98); }
      25%  { transform: translateY(-10px) rotate(0deg) scaleY(1.03); }
      50%  { transform: translateY(0) rotate(5deg) scaleY(0.98); }
      75%  { transform: translateY(-10px) rotate(0deg) scaleY(1.03); }
      100% { transform: translateY(0) rotate(-5deg) scaleY(0.98); }
    }

    .nf-stage {
      position: relative;
    }
    /* Sombra/escenario debajo de los bailarines */
    .nf-stage::after {
      content: '';
      position: absolute;
      left: 50%;
      bottom: -8px;
      transform: translateX(-50%);
      width: min(72%, 320px);
      height: 14px;
      border-radius: 50%;
      background: radial-gradient(ellipse, rgba(139, 92, 246, 0.35), transparent 70%);
      filter: blur(2px);
    }

    @media (prefers-reduced-motion: reduce) {
      .nf-dancer { animation: none; }
    }
  `],
  template: `
    <div class="od-page-shell relative min-h-screen overflow-hidden flex items-center justify-center px-4 py-12 sm:py-20">
      <app-particle-background theme="psychic" />

      <div class="relative z-10 w-full max-w-xl text-center flex flex-col items-center gap-5 sm:gap-7">

        <div class="nf-code text-7xl sm:text-9xl font-900 tracking-tight">404</div>

        <!-- Pokémon aleatorios bailando -->
        <div class="nf-stage flex items-end justify-center gap-3 sm:gap-6 -mt-2">
          @for (poke of dancers(); track poke) {
            <img
              [src]="spriteUrl(poke)"
              [alt]="poke"
              class="nf-dancer h-20 w-20 sm:h-28 sm:w-28 object-contain"
              loading="eager"
              (error)="onSpriteError($event)" />
          }
        </div>

        <h1 class="font-heading text-2xl sm:text-4xl font-800 text-white tracking-tight px-2">
          ¡Te perdiste en la hierba alta!
        </h1>

        <p class="font-body text-sm sm:text-base text-slate-400 max-w-md px-2">
          Esta página no existe en la Cartadex. Volvé al lobby antes de que aparezca
          un Pokémon salvaje.
        </p>

        <button
          type="button"
          (click)="goHome()"
          class="od-btn-primary inline-flex items-center gap-2 rounded-xl px-6 py-3 font-heading font-700 text-sm uppercase tracking-widest cursor-pointer transition-transform hover:-translate-y-0.5">
          <i class="fi fi-rr-home text-sm leading-none"></i>
          Volver al Lobby
        </button>
      </div>
    </div>
  `,
})
export class NotFoundPage implements OnInit {
  /** Lista curada de Pokémon con sprite animado disponible en Pokémon Showdown. */
  private static readonly POOL = [
    'pikachu', 'charizard', 'gengar', 'snorlax', 'jigglypuff', 'eevee',
    'bulbasaur', 'squirtle', 'psyduck', 'mew', 'lucario', 'dragonite',
    'magikarp', 'sylveon', 'togepi', 'wobbuffet', 'cubone', 'ditto',
    'piplup', 'mimikyu', 'gardevoir', 'umbreon', 'scyther', 'lapras',
  ];

  /** Tres Pokémon aleatorios distintos elegidos al cargar la página. */
  readonly dancers = signal<string[]>([]);

  constructor(
    private readonly router: Router,
    private readonly title: Title,
  ) {}

  ngOnInit(): void {
    this.title.setTitle('404 — Página no encontrada | Pokémon TCG');
    this.dancers.set(this.pickRandom(3));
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

  goHome(): void {
    this.router.navigate(['/lobby']);
  }

  private pickRandom(count: number): string[] {
    const pool = [...NotFoundPage.POOL];
    const picked: string[] = [];
    for (let i = 0; i < count && pool.length; i++) {
      const idx = Math.floor(Math.random() * pool.length);
      picked.push(pool.splice(idx, 1)[0]);
    }
    return picked;
  }
}
