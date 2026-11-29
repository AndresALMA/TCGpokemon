import { ChangeDetectionStrategy, Component, DestroyRef, OnInit, inject, signal } from '@angular/core';
import { takeUntilDestroyed } from '@angular/core/rxjs-interop';
import { FormsModule } from '@angular/forms';
import { ActivatedRoute, Router, RouterLink } from '@angular/router';
import { Title } from '@angular/platform-browser';
import { AuthService } from '../../../../core/services/auth.service';
import { SessionService } from '../../../../core/services/session.service';
import { ToastService } from '../../../../core/services/toast.service';

@Component({
  selector: 'app-verify-page',
  standalone: true,
  changeDetection: ChangeDetectionStrategy.OnPush,
  imports: [FormsModule, RouterLink],
  template: `
    <div class="od-glass p-8 space-y-6">
      <!-- Header -->
      <div class="text-center space-y-2">
        <div class="w-12 h-12 rounded-xl mx-auto flex items-center justify-center"
          style="background: linear-gradient(135deg, #818cf8, #c084fc);">
          <i class="fi fi-rr-shield-check text-white text-xl leading-none"></i>
        </div>
        <h1 class="font-heading font-700 text-xl text-white">Verificar código</h1>
        <p class="text-sm text-slate-500 font-body">
          Ingresá el código de 6 dígitos<br>
          @if (email()) {
            <span class="text-slate-400">enviado a <strong class="text-white">{{ email() }}</strong></span>
          }
        </p>
        <p class="text-xs text-holo-via font-body">Revisá tu email o la consola del servidor</p>
      </div>

      <!-- Form -->
      <form (ngSubmit)="submit()" class="space-y-4" novalidate>
        <div class="space-y-1.5">
          <label for="code" class="block text-xs font-heading font-600 text-slate-400 uppercase tracking-wide">
            Código OTP
          </label>
          <input
            id="code"
            type="text"
            [(ngModel)]="code"
            name="code"
            placeholder="000000"
            maxlength="6"
            inputmode="numeric"
            autocomplete="one-time-code"
            class="w-full px-4 py-2.5 rounded-lg text-center text-2xl font-mono tracking-[0.5em] text-white
              placeholder-slate-700 bg-white/5 border border-white/8 focus:border-holo-via
              focus:outline-none transition-colors duration-150"
            [disabled]="loading()">
        </div>

        <button
          type="submit"
          class="od-btn-primary w-full flex items-center justify-center gap-2"
          [disabled]="loading() || code.length !== 6">
          @if (loading()) {
            <div class="w-4 h-4 border-2 border-white/30 border-t-white rounded-full animate-spin"></div>
            <span>Verificando…</span>
          } @else {
            <i class="fi fi-rr-check leading-none"></i>
            <span>Verificar</span>
          }
        </button>
      </form>

      <!-- Footer -->
      <div class="flex items-center justify-between text-xs text-slate-600 font-body">
        <a routerLink="/auth/login" class="hover:text-slate-400 transition-colors flex items-center gap-1">
          <i class="fi fi-rr-arrow-left leading-none"></i>
          Volver
        </a>
        <button type="button" (click)="resend()" [disabled]="loading()"
          class="od-holo-text hover:opacity-70 transition-opacity disabled:opacity-30">
          Reenviar código
        </button>
      </div>
    </div>
  `,
})
export class VerifyPage implements OnInit {
  private auth       = inject(AuthService);
  private session    = inject(SessionService);
  private router     = inject(Router);
  private route      = inject(ActivatedRoute);
  private toast      = inject(ToastService);
  private title      = inject(Title);
  private destroyRef = inject(DestroyRef);

  email   = signal('');
  code    = '';
  readonly loading = signal(false);

  ngOnInit(): void {
    this.title.setTitle('Verificar código | Pokémon TCG');
    const e = this.route.snapshot.queryParamMap.get('email') ?? '';
    if (!e) {
      this.router.navigate(['/auth/login']);
      return;
    }
    this.email.set(e);
  }

  submit(): void {
    if (this.code.length !== 6 || this.loading()) return;

    this.loading.set(true);
    this.auth.verifyOtp(this.email(), this.code).pipe(takeUntilDestroyed(this.destroyRef)).subscribe({
      next: ({ player }) => {
        this.session.setPlayer(player);
        this.toast.push(`¡Bienvenido, ${player.username}!`, 'success');
        this.router.navigate(['/lobby']);
      },
      error: (err) => {
        this.loading.set(false);
        const msg = err.status === 400
          ? (err.error?.message ?? 'Código incorrecto o expirado')
          : 'Error al verificar. Intentá de nuevo.';
        this.toast.push(msg, 'error');
      },
    });
  }

  resend(): void {
    if (this.loading()) return;
    this.loading.set(true);
    this.auth.requestOtp(this.email()).pipe(takeUntilDestroyed(this.destroyRef)).subscribe({
      next: () => {
        this.loading.set(false);
        this.toast.push('Nuevo código enviado a la consola del servidor.', 'info');
      },
      error: () => {
        this.loading.set(false);
        this.toast.push('No se pudo reenviar el código.', 'error');
      },
    });
  }
}
