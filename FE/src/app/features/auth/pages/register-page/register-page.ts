import { ChangeDetectionStrategy, Component, inject, signal } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { Router, RouterLink } from '@angular/router';
import { Title } from '@angular/platform-browser';
import { switchMap } from 'rxjs/operators';
import { AuthService } from '../../../../core/services/auth.service';
import { PlayerService } from '../../../../core/services/player.service';
import { ToastService } from '../../../../core/services/toast.service';

const EMAIL_REGEX = /^[^\s@]+@[^\s@]+\.[^\s@]+$/;

@Component({
  selector: 'app-register-page',
  standalone: true,
  changeDetection: ChangeDetectionStrategy.OnPush,
  imports: [FormsModule, RouterLink],
  template: `
    <div class="od-glass p-8 space-y-6">
      <!-- Header -->
      <div class="text-center space-y-2">
        <div
          class="w-12 h-12 rounded-xl mx-auto flex items-center justify-center"
          style="background: linear-gradient(135deg, #818cf8, #c084fc);"
        >
          <i class="fi fi-rr-user-add text-white text-xl leading-none"></i>
        </div>
        <h1 class="font-heading font-700 text-xl text-white">Crear cuenta</h1>
        <p class="text-sm text-slate-500 font-body">Completá tus datos para empezar a jugar</p>
      </div>

      <!-- Form -->
      <form (ngSubmit)="submit()" class="space-y-4" novalidate>
        <div class="space-y-1.5">
          <label
            for="username"
            class="block text-xs font-heading font-600 text-slate-400 uppercase tracking-wide"
          >
            Usuario
          </label>
          <input
            id="username"
            type="text"
            [(ngModel)]="username"
            name="username"
            placeholder="entrenador123"
            autocomplete="username"
            maxlength="30"
            class="w-full px-4 py-2.5 rounded-lg text-sm text-white placeholder-slate-600
              bg-white/5 border focus:outline-none transition-colors duration-150 font-body"
            [class.border-red-400]="usernameError()"
            [class.border-white/8]="!usernameError()"
            [class.focus:border-holo-via]="!usernameError()"
            [disabled]="loading()"
          />
          @if (usernameError()) {
            <p class="text-xs text-red-400 font-body mt-1">{{ usernameError() }}</p>
          }
        </div>

        <div class="space-y-1.5">
          <label
            for="email"
            class="block text-xs font-heading font-600 text-slate-400 uppercase tracking-wide"
          >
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
              bg-white/5 border focus:outline-none transition-colors duration-150 font-body"
            [class.border-red-400]="emailError()"
            [class.border-white/8]="!emailError()"
            [class.focus:border-holo-via]="!emailError()"
            [disabled]="loading()"
          />
          @if (emailError()) {
            <p class="text-xs text-red-400 font-body mt-1">{{ emailError() }}</p>
          }
        </div>

        <button
          type="submit"
          class="od-btn-primary w-full flex items-center justify-center gap-2 mt-2"
          [disabled]="loading() || !username.trim() || !email.trim()"
        >
          @if (loading()) {
            <div
              class="w-4 h-4 border-2 border-white/30 border-t-white rounded-full animate-spin"
            ></div>
            <span>Creando cuenta…</span>
          } @else {
            <i class="fi fi-rr-user-add leading-none"></i>
            <span>Crear cuenta</span>
          }
        </button>
      </form>

      <!-- Footer -->
      <p class="text-center text-xs text-slate-600 font-body">
        ¿Ya tenés cuenta?
        <a routerLink="/auth/login" class="od-holo-text hover:opacity-80 transition-opacity ml-1">
          Iniciá sesión
        </a>
      </p>
    </div>
  `,
})
export class RegisterPage {
  private players = inject(PlayerService);
  private auth = inject(AuthService);
  private router = inject(Router);
  private toast = inject(ToastService);
  private title = inject(Title);

  username = '';
  email = '';

  readonly loading = signal(false);
  readonly usernameError = signal('');
  readonly emailError = signal('');

  constructor() {
    this.title.setTitle('Crear cuenta | Pokémon TCG');
  }

  submit(): void {
    if (!this.validate() || this.loading()) return;

    this.loading.set(true);

    this.players
      .create({
        username: this.username.trim(),
        email: this.email.trim(),
      })
      .pipe(switchMap(() => this.auth.requestOtp(this.email.trim())))
      .subscribe({
        next: () => {
          this.toast.push(
            'Cuenta creada. Revisá la consola del servidor para el código OTP.',
            'success',
          );
          this.router.navigate(['/auth/verify'], { queryParams: { email: this.email.trim() } });
        },
        error: (err) => {
          this.loading.set(false);
          const msg: string = err?.error?.message ?? '';
          if (err.status === 400 && msg.toLowerCase().includes('email')) {
            this.emailError.set('Ya existe una cuenta con ese email.');
          } else if (err.status === 400 && msg.toLowerCase().includes('username')) {
            this.usernameError.set('Ese nombre de usuario ya está en uso.');
          } else {
            this.toast.push('No se pudo crear la cuenta. Intentá de nuevo.', 'error');
          }
        },
      });
  }

  private validate(): boolean {
    this.usernameError.set('');
    this.emailError.set('');
    let valid = true;

    const u = this.username.trim();
    if (!u) {
      this.usernameError.set('El nombre de usuario es requerido.');
      valid = false;
    } else if (u.length < 3) {
      this.usernameError.set('Mínimo 3 caracteres.');
      valid = false;
    }

    const e = this.email.trim();
    if (!e) {
      this.emailError.set('El email es requerido.');
      valid = false;
    } else if (!EMAIL_REGEX.test(e)) {
      this.emailError.set('Formato de email inválido.');
      valid = false;
    }

    return valid;
  }
}
