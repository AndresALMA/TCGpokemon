import { ChangeDetectionStrategy, Component, DestroyRef, inject, signal } from '@angular/core';
import { takeUntilDestroyed } from '@angular/core/rxjs-interop';
import { FormsModule } from '@angular/forms';
import { Router, RouterLink } from '@angular/router';
import { Title } from '@angular/platform-browser';
import { AuthService } from '../../../../core/services/auth.service';
import { ToastService } from '../../../../core/services/toast.service';

@Component({
  selector: 'app-login-page',
  standalone: true,
  changeDetection: ChangeDetectionStrategy.OnPush,
  imports: [FormsModule, RouterLink],
  template: `
    <div class="od-glass p-8 space-y-6">
      <!-- Header -->
      <div class="text-center space-y-2">
        <div class="w-12 h-12 rounded-xl mx-auto flex items-center justify-center"
          style="background: linear-gradient(135deg, #818cf8, #c084fc);">
          <i class="fi fi-sr-pokeball text-white text-xl leading-none"></i>
        </div>
        <h1 class="font-heading font-700 text-xl text-white">Pokémon TCG</h1>
        <p class="text-sm text-slate-500 font-body">Ingresá tu email para continuar</p>
      </div>

      <!-- Form -->
      <form (ngSubmit)="submit()" class="space-y-4" novalidate>
        <div class="space-y-1.5">
          <label for="email" class="block text-xs font-heading font-600 text-slate-400 uppercase tracking-wide">
            Email
          </label>
          <input
            id="email"
            type="email"
            [(ngModel)]="email"
            name="email"
            placeholder="tu@email.com"
            autocomplete="email"
            class="w-full px-4 py-2.5 rounded-lg text-sm text-white placeholder-slate-600
              bg-white/5 border border-white/8 focus:border-holo-via focus:outline-none
              transition-colors duration-150 font-body"
            [disabled]="loading()">
        </div>

        <button
          type="submit"
          class="od-btn-primary w-full flex items-center justify-center gap-2"
          [disabled]="loading() || !email.trim()">
          @if (loading()) {
            <div class="w-4 h-4 border-2 border-white/30 border-t-white rounded-full animate-spin"></div>
            <span>Enviando código…</span>
          } @else {
            <i class="fi fi-rr-paper-plane leading-none"></i>
            <span>Enviar código OTP</span>
          }
        </button>
      </form>

      <!-- Footer -->
      <p class="text-center text-xs text-slate-600 font-body">
        ¿No tenés cuenta?
        <a routerLink="/auth/register" class="od-holo-text hover:opacity-80 transition-opacity ml-1">
          Creá una cuenta
        </a>
      </p>
    </div>
  `,
})
export class LoginPage {
  private auth       = inject(AuthService);
  private router     = inject(Router);
  private toast      = inject(ToastService);
  private title      = inject(Title);
  private destroyRef = inject(DestroyRef);

  email   = '';
  readonly loading = signal(false);

  constructor() { this.title.setTitle('Login | Pokémon TCG'); }

  submit(): void {
    const trimmed = this.email.trim();
    if (!trimmed || this.loading()) return;

    this.loading.set(true);
    this.auth.requestOtp(trimmed).pipe(takeUntilDestroyed(this.destroyRef)).subscribe({
      next: () => {
        this.router.navigate(['/auth/verify'], { queryParams: { email: trimmed } });
      },
      error: (err) => {
        this.loading.set(false);
        if (err.status === 404) {
          this.toast.push('No existe un jugador con ese email. Creá uno primero.', 'error');
        } else {
          this.toast.push('No se pudo enviar el código. Intentá de nuevo.', 'error');
        }
      },
    });
  }
}
