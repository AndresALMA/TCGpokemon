import { AfterViewInit, ChangeDetectionStrategy, Component, ElementRef, NgZone, OnDestroy, ViewChild, effect, inject, input } from '@angular/core';

class ProfileParticle {
  x: number;
  y: number;
  vx: number;
  vy: number;
  size: number;
  alpha: number;
  color: string;
  angle: number;
  wobbleSpeed: number;
  decay: number;

  constructor(canvasWidth: number, canvasHeight: number, type: string) {
    this.x = Math.random() * canvasWidth;
    if (type === 'fire' || type === 'water') {
      this.y = canvasHeight + Math.random() * 20;
    } else if (type === 'grass') {
      this.y = -Math.random() * 20;
    } else {
      this.y = Math.random() * canvasHeight;
    }

    this.vx = (Math.random() - 0.5) * 1.5;
    this.vy = type === 'fire' ? -(Math.random() * 1.2 + 0.8) :
              type === 'water' ? -(Math.random() * 0.8 + 0.5) :
              type === 'grass' ? (Math.random() * 0.8 + 0.6) :
              (Math.random() - 0.5) * 1.2;

    this.size = type === 'fire' ? Math.random() * 8 + 4 :
                type === 'water' ? Math.random() * 8 + 3 :
                type === 'grass' ? Math.random() * 12 + 6 :
                type === 'electric' ? Math.random() * 4 + 2 :
                Math.random() * 6 + 3;

    this.alpha = type === 'electric' ? Math.random() * 0.9 + 0.1 : Math.random() * 0.4 + 0.15;
    this.color = type === 'fire' ? `rgba(${230 + Math.floor(Math.random() * 25)}, ${70 + Math.floor(Math.random() * 80)}, 20, ` :
                 type === 'water' ? `rgba(56, 189, 248, ` :
                 type === 'grass' ? `rgba(${74 + Math.floor(Math.random() * 60)}, ${180 + Math.floor(Math.random() * 40)}, 80, ` :
                 type === 'electric' ? `rgba(254, 240, 138, ` :
                 `rgba(168, 85, 247, `; // psychic

    this.angle = Math.random() * Math.PI * 2;
    this.wobbleSpeed = Math.random() * 0.05 + 0.02;
    this.decay = Math.random() * 0.005 + 0.002;
  }

  update(canvasWidth: number, canvasHeight: number, mouseX: number | null, mouseY: number | null, type: string): void {
    if (type === 'fire') {
      this.vy -= 0.005;
      this.vx += Math.sin(this.angle) * 0.08;
      this.angle += this.wobbleSpeed;
      this.y += this.vy;
      this.x += this.vx;
      this.alpha -= this.decay;
    } else if (type === 'water') {
      this.vx += Math.sin(this.angle) * 0.06;
      this.angle += this.wobbleSpeed;
      this.y += this.vy;
      this.x += this.vx;
      this.alpha -= this.decay * 0.6;
    } else if (type === 'grass') {
      this.vx = Math.sin(this.angle) * 0.5;
      this.angle += this.wobbleSpeed * 0.5;
      this.y += this.vy;
      this.x += this.vx;
      this.alpha -= this.decay;
    } else if (type === 'electric') {
      if (Math.random() < 0.15) {
        this.vx = (Math.random() - 0.5) * 5;
        this.vy = (Math.random() - 0.5) * 5;
      } else {
        this.vx *= 0.8;
        this.vy *= 0.8;
      }
      this.x += this.vx;
      this.y += this.vy;
      this.alpha -= 0.025;
    } else {
      this.x += Math.cos(this.angle) * 0.4;
      this.y += Math.sin(this.angle) * 0.4;
      this.angle += this.wobbleSpeed;
      this.alpha -= this.decay;
    }

    if (mouseX !== null && mouseY !== null) {
      const dx = this.x - mouseX;
      const dy = this.y - mouseY;
      const dist = Math.sqrt(dx * dx + dy * dy);
      if (dist < 120) {
        const force = (120 - dist) / 120;
        const angle = Math.atan2(dy, dx);
        this.x += Math.cos(angle) * force * 5;
        this.y += Math.sin(angle) * force * 5;
      }
    }

    if (this.y < -30 || this.y > canvasHeight + 30 || this.x < -30 || this.x > canvasWidth + 30 || this.alpha <= 0) {
      this.respawn(canvasWidth, canvasHeight, type);
    }
  }

  respawn(canvasWidth: number, canvasHeight: number, type: string): void {
    this.x = Math.random() * canvasWidth;
    this.alpha = type === 'electric' ? Math.random() * 0.9 + 0.1 : Math.random() * 0.4 + 0.15;
    
    if (type === 'fire' || type === 'water') {
      this.y = canvasHeight + Math.random() * 20;
      this.vy = -(Math.random() * 1.2 + 0.8);
      this.vx = (Math.random() - 0.5) * 1.5;
    } else if (type === 'grass') {
      this.y = -Math.random() * 20;
      this.vy = Math.random() * 0.8 + 0.6;
      this.vx = (Math.random() - 0.5) * 1.5;
    } else {
      this.y = Math.random() * canvasHeight;
      this.vx = (Math.random() - 0.5) * 1.2;
      this.vy = (Math.random() - 0.5) * 1.2;
    }
  }

  draw(ctx: CanvasRenderingContext2D, type: string): void {
    ctx.save();
    ctx.globalAlpha = Math.max(0, this.alpha);

    if (type === 'fire') {
      ctx.beginPath();
      ctx.arc(this.x, this.y, this.size, 0, Math.PI * 2);
      ctx.fillStyle = this.color + '1)';
      ctx.fill();
    } else if (type === 'water') {
      ctx.beginPath();
      ctx.arc(this.x, this.y, this.size, 0, Math.PI * 2);
      ctx.strokeStyle = 'rgba(56, 189, 248, 0.4)';
      ctx.lineWidth = 1;
      ctx.stroke();
      
      ctx.beginPath();
      ctx.arc(this.x - this.size * 0.3, this.y - this.size * 0.3, this.size * 0.2, 0, Math.PI * 2);
      ctx.fillStyle = 'rgba(255, 255, 255, 0.5)';
      ctx.fill();
    } else if (type === 'grass') {
      ctx.translate(this.x, this.y);
      ctx.rotate(this.angle);
      ctx.beginPath();
      ctx.ellipse(0, 0, this.size, this.size * 0.5, 0, 0, Math.PI * 2);
      ctx.fillStyle = this.color + '1)';
      ctx.fill();
    } else if (type === 'electric') {
      ctx.beginPath();
      ctx.moveTo(this.x, this.y);
      ctx.lineTo(this.x + this.vx * 2, this.y + this.vy * 2);
      ctx.strokeStyle = 'rgba(254, 240, 138, 0.9)';
      ctx.lineWidth = Math.random() * 2 + 1;
      ctx.stroke();
    } else {
      ctx.beginPath();
      ctx.arc(this.x, this.y, this.size, 0, Math.PI * 2);
      ctx.fillStyle = 'rgba(168, 85, 247, 0.8)';
      ctx.fill();
      
      ctx.beginPath();
      ctx.arc(this.x, this.y, this.size * 0.4, 0, Math.PI * 2);
      ctx.fillStyle = 'white';
      ctx.fill();
    }

    ctx.restore();
  }
}

@Component({
  selector: 'app-particle-background',
  standalone: true,
  changeDetection: ChangeDetectionStrategy.OnPush,
  template: `
    <canvas #particleCanvas class="absolute inset-0 w-full h-full pointer-events-none z-0"></canvas>
  `,
})
export class ParticleBackgroundComponent implements AfterViewInit, OnDestroy {
  readonly theme = input.required<string>();

  private ngZone = inject(NgZone);

  @ViewChild('particleCanvas') canvasRef!: ElementRef<HTMLCanvasElement>;
  private animationFrameId?: number;
  private particles: ProfileParticle[] = [];

  private mouseX: number | null = null;
  private mouseY: number | null = null;
  private canvasRect: DOMRect | null = null;

  constructor() {
    effect(() => {
      // Access theme inside effect to subscribe to its changes
      const currentTheme = this.theme();
      this.initParticles();
    });
  }

  ngAfterViewInit(): void {
    this.ngZone.runOutsideAngular(() => {
      this.initCanvas();
      this.tick();
    });
  }

  ngOnDestroy(): void {
    if (this.animationFrameId) {
      cancelAnimationFrame(this.animationFrameId);
    }
    window.removeEventListener('resize', this.onResizeBound);
    window.removeEventListener('mousemove', this.onMouseMoveBound);
    window.removeEventListener('scroll', this.onScrollBound);
  }

  private initCanvas(): void {
    const canvas = this.canvasRef?.nativeElement;
    if (!canvas) return;

    this.resizeCanvas();
    window.addEventListener('resize', this.onResizeBound);
    window.addEventListener('mousemove', this.onMouseMoveBound);
    window.addEventListener('scroll', this.onScrollBound);
  }

  private onResizeBound = () => this.resizeCanvas();
  private onScrollBound = () => {
    this.canvasRect = null;
  };
  private onMouseMoveBound = (e: MouseEvent) => {
    if (!this.canvasRect) {
      const canvas = this.canvasRef?.nativeElement;
      if (!canvas) return;
      this.canvasRect = canvas.getBoundingClientRect();
    }
    this.mouseX = e.clientX - this.canvasRect.left;
    this.mouseY = e.clientY - this.canvasRect.top;
  };

  private resizeCanvas(): void {
    const canvas = this.canvasRef?.nativeElement;
    if (!canvas) return;

    const parent = canvas.parentElement;
    canvas.width = parent?.clientWidth || window.innerWidth;
    canvas.height = parent?.clientHeight || window.innerHeight;
    this.canvasRect = canvas.getBoundingClientRect();

    this.initParticles();
  }

  private initParticles(): void {
    const canvas = this.canvasRef?.nativeElement;
    if (!canvas) return;

    this.particles = [];
    const count = 40;
    const type = this.theme();
    for (let i = 0; i < count; i++) {
      this.particles.push(new ProfileParticle(canvas.width, canvas.height, type));
    }
  }

  private tick = () => {
    const canvas = this.canvasRef?.nativeElement;
    if (!canvas) {
      this.animationFrameId = requestAnimationFrame(this.tick);
      return;
    }

    const ctx = canvas.getContext('2d');
    if (!ctx) {
      this.animationFrameId = requestAnimationFrame(this.tick);
      return;
    }

    ctx.clearRect(0, 0, canvas.width, canvas.height);

    const type = this.theme();

    this.particles.forEach(p => {
      p.update(canvas.width, canvas.height, this.mouseX, this.mouseY, type);
      p.draw(ctx, type);
    });

    this.animationFrameId = requestAnimationFrame(this.tick);
  };
}
