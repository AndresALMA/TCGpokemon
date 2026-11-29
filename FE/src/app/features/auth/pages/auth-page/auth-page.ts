import {
  ChangeDetectionStrategy,
  Component,
  DestroyRef,
  ElementRef,
  OnDestroy,
  QueryList,
  ViewChildren,
  inject,
  signal,
} from '@angular/core';
import { takeUntilDestroyed } from '@angular/core/rxjs-interop';
import { FormsModule } from '@angular/forms';
import { Router } from '@angular/router';
import { Title } from '@angular/platform-browser';
import { interval, Subscription } from 'rxjs';
import { AuthService } from '../../../../core/services/auth.service';
import { PlayerService } from '../../../../core/services/player.service';
import { SessionService } from '../../../../core/services/session.service';
import { ToastService } from '../../../../core/services/toast.service';
import { ExternalAuthService } from '../../../../core/services/external-auth.service';

const EMAIL_RE = /^[^\s@]+@[^\s@]+\.[^\s@]+$/;
const RESEND_SECS = 30;
type Step = 'email' | 'username' | 'otp';

@Component({
  selector: 'app-auth-page',
  standalone: true,
  changeDetection: ChangeDetectionStrategy.OnPush,
  imports: [FormsModule],
  template: `
    <div class="od-glass p-8 space-y-6">
      <!-- ══ STEP: email ══ -->
      @if (step() === 'email') {
        <div class="text-center space-y-2">
          <div
            class="w-12 h-12 rounded-xl mx-auto flex items-center justify-center"
            style="background: linear-gradient(135deg, #818cf8, #c084fc);"
          >
            <i class="fi fi-sr-pokeball text-white text-xl leading-none"></i>
          </div>
          <h1 class="font-heading font-700 text-xl text-white">Pokémon TCG</h1>
          <p class="text-sm text-slate-500 font-body">Ingresá tu email para continuar</p>
        </div>

        <form (ngSubmit)="submitEmail()" class="space-y-4" novalidate>
          <div class="space-y-1.5">
            <label
              class="block text-xs font-heading font-600 text-slate-400 uppercase tracking-wide"
            >
              Email
            </label>
            <input
              type="email"
              [(ngModel)]="email"
              name="email"
              placeholder="tu@email.com"
              autocomplete="email"
              class="w-full px-4 py-2.5 rounded-lg text-sm text-white placeholder-slate-600
                bg-white/5 border focus:outline-none transition-colors duration-150 font-body"
              [class.border-red-400]="emailError()"
              [class.border-white/8]="!emailError()"
              [disabled]="loading()"
            />
            @if (emailError()) {
              <p class="text-xs text-red-400 font-body">{{ emailError() }}</p>
            }
          </div>
          <button
            type="submit"
            class="od-btn-primary w-full flex items-center justify-center gap-2"
            [disabled]="loading() || !email.trim()"
          >
            @if (loading()) {
              <div
                class="w-4 h-4 border-2 border-white/30 border-t-white rounded-full animate-spin"
              ></div>
              <span>Verificando…</span>
            } @else {
              <span>Continuar</span>
              <i class="fi fi-rr-arrow-right leading-none"></i>
            }
          </button>
        </form>
      }

      <!-- ══ STEP: username (cuenta nueva) ══ -->
      @if (step() === 'username') {
        <div class="text-center space-y-2">
          <div
            class="w-12 h-12 rounded-xl mx-auto flex items-center justify-center"
            style="background: linear-gradient(135deg, #818cf8, #c084fc);"
          >
            <i class="fi fi-rr-user-add text-white text-xl leading-none"></i>
          </div>
          <h1 class="font-heading font-700 text-xl text-white">Crear cuenta</h1>
          <p class="text-sm text-slate-500 font-body">{{ email }}</p>
        </div>

        <form (ngSubmit)="submitUsername()" class="space-y-4" novalidate>
          <div class="space-y-1.5">
            <label
              class="block text-xs font-heading font-600 text-slate-400 uppercase tracking-wide"
            >
              Nombre de entrenador
            </label>
            <input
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
              [disabled]="loading()"
            />
            @if (usernameError()) {
              <p class="text-xs text-red-400 font-body">{{ usernameError() }}</p>
            }
          </div>
          <button
            type="submit"
            class="od-btn-primary w-full flex items-center justify-center gap-2"
            [disabled]="loading() || !username.trim()"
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

        <p class="text-center text-xs text-slate-600 font-body">
          <button
            type="button"
            (click)="backToEmail()"
            class="od-holo-text hover:opacity-80 transition-opacity"
          >
            ← Cambiar email
          </button>
        </p>
      }

      <!-- ══ STEP: OTP ══ -->
      @if (step() === 'otp') {
        <div class="text-center space-y-2">
          <div
            class="w-12 h-12 rounded-xl mx-auto flex items-center justify-center"
            style="background: linear-gradient(135deg, #818cf8, #c084fc);"
          >
            <i class="fi fi-rr-shield-check text-white text-xl leading-none"></i>
          </div>
          <h1 class="font-heading font-700 text-xl text-white">Verificar código</h1>
          <p class="text-sm text-slate-500 font-body">
            Código enviado a <strong class="text-slate-300">{{ email }}</strong>
          </p>
        </div>

        <form (ngSubmit)="submitOtp()" class="space-y-5" novalidate>
          <!-- 6 cajas OTP con auto-avance -->
          <div class="flex gap-2 justify-center">
            @for (d of otp(); track $index; let i = $index) {
              <input
                #otpInput
                type="text"
                inputmode="numeric"
                maxlength="1"
                [value]="d"
                (input)="onOtpInput(i, $event)"
                (keydown)="onOtpKeydown(i, $event)"
                (paste)="onOtpPaste($event)"
                class="w-10 h-12 text-center text-2xl font-mono font-700 text-white
                  bg-white/5 border rounded-lg focus:outline-none transition-colors duration-150"
                [class.border-holo-via]="!!otp()[i]"
                [class.border-white/8]="!otp()[i]"
                [disabled]="loading()"
              />
            }
          </div>

          <!-- Countdown / reenviar -->
          <div class="text-center h-5">
            @if (countdown() > 0) {
              <span class="text-xs text-yellow-400 font-body">
                Reenviar en {{ countdown() }}s
              </span>
            } @else {
              <button
                type="button"
                (click)="resendOtp()"
                [disabled]="loading()"
                class="text-xs od-holo-text hover:opacity-70 transition-opacity disabled:opacity-30"
              >
                Reenviar código
              </button>
            }
          </div>

          <button
            type="submit"
            class="od-btn-primary w-full flex items-center justify-center gap-2"
            [disabled]="loading() || !otpFilled"
          >
            @if (loading()) {
              <div
                class="w-4 h-4 border-2 border-white/30 border-t-white rounded-full animate-spin"
              ></div>
              <span>Verificando…</span>
            } @else {
              <i class="fi fi-rr-check leading-none"></i>
              <span>Verificar</span>
            }
          </button>
        </form>

        <p class="text-center text-xs text-slate-600 font-body">
          <button
            type="button"
            (click)="backToEmail()"
            class="flex items-center gap-1 mx-auto hover:text-slate-400 transition-colors"
          >
            <i class="fi fi-rr-arrow-left leading-none"></i>
            Cambiar email
          </button>
        </p>
      }
    </div>
  `,
})
export class AuthPage implements OnDestroy {
  @ViewChildren('otpInput') private otpInputs!: QueryList<ElementRef<HTMLInputElement>>;

  private auth = inject(AuthService);
  private players = inject(PlayerService);
  private externalAuth = inject(ExternalAuthService);
  private session = inject(SessionService);
  private router = inject(Router);
  private toast = inject(ToastService);
  private title = inject(Title);
  private destroyRef = inject(DestroyRef);

  readonly step = signal<Step>('email');
  readonly loading = signal(false);
  readonly emailError = signal('');
  readonly usernameError = signal('');
  readonly otp = signal<string[]>(['', '', '', '', '', '']);
  readonly countdown = signal(0);

  email = '';
  username = '';

  private countdownSub?: Subscription;

  constructor() {
    this.title.setTitle('Ingresar | Pokémon TCG');
  }

  ngOnDestroy(): void {
    this.countdownSub?.unsubscribe();
  }

  get otpFilled(): boolean {
    return this.otp().every((d) => d.length === 1);
  }

  // ── email step ──────────────────────────────────────────────────

  submitEmail(): void {
    const trimmed = this.email.trim();
    this.emailError.set('');
    if (!trimmed) {
      this.emailError.set('El email es requerido.');
      return;
    }
    if (!EMAIL_RE.test(trimmed)) {
      this.emailError.set('Formato de email inválido.');
      return;
    }
    if (this.loading()) return;

    this.loading.set(true);
    this.auth
      .checkEmail(trimmed)
      .pipe(takeUntilDestroyed(this.destroyRef))
      .subscribe({
        next: ({ exists }) => {
          this.loading.set(false);
          if (exists) {
            this.sendOtpAndEnterOtp(trimmed);
          } else {
            this.step.set('username');
          }
        },
        error: () => {
          this.loading.set(false);
          this.toast.push('No se pudo conectar. Intentá de nuevo.', 'error');
        },
      });
  }

  // ── username step ────────────────────────────────────────────────

  submitUsername(): void {
    const u = this.username.trim();
    this.usernameError.set('');
    if (!u) {
      this.usernameError.set('El nombre es requerido.');
      return;
    }
    if (u.length < 3) {
      this.usernameError.set('Mínimo 3 caracteres.');
      return;
    }
    if (this.loading()) return;

    this.loading.set(true);
    this.players
      .create({
        username: u,
        email: this.email.trim(),
        externalUserId: this.externalAuth.getExternalUid(),
      })
      .pipe(takeUntilDestroyed(this.destroyRef))
      .subscribe({
        next: () => this.sendOtpAndEnterOtp(this.email.trim()),
        error: (err) => {
          const msg: string = err?.error?.message ?? '';
          if (err.status === 400 && msg.toLowerCase().includes('username')) {
            this.loading.set(false);
            this.usernameError.set('Ese nombre ya está en uso.');
          } else if (err.status === 400 || err.status === 409) {
            // Player already existed (retry case) — skip creation, send OTP directly
            this.sendOtpAndEnterOtp(this.email.trim());
          } else {
            this.loading.set(false);
            this.toast.push('No se pudo crear la cuenta. Intentá de nuevo.', 'error');
          }
        },
      });
  }

  // ── OTP step ─────────────────────────────────────────────────────

  private sendOtpAndEnterOtp(email: string): void {
    this.loading.set(true);
    this.auth
      .requestOtp(email)
      .pipe(takeUntilDestroyed(this.destroyRef))
      .subscribe({
        next: () => {
          this.loading.set(false);
          this.enterOtpStep();
        },
        error: () => {
          this.loading.set(false);
          this.toast.push('No se pudo enviar el código. Intentá de nuevo.', 'error');
        },
      });
  }

  private enterOtpStep(): void {
    this.otp.set(['', '', '', '', '', '']);
    this.step.set('otp');
    this.startCountdown();
    setTimeout(() => this.focusBox(0), 50);
  }

  onOtpInput(i: number, event: Event): void {
    const val = (event.target as HTMLInputElement).value.replace(/\D/g, '').slice(-1);
    const next = [...this.otp()];
    next[i] = val;
    this.otp.set(next);
    if (val && i < 5) this.focusBox(i + 1);
  }

  onOtpKeydown(i: number, event: KeyboardEvent): void {
    if (event.key === 'Backspace' && !this.otp()[i] && i > 0) this.focusBox(i - 1);
  }

  onOtpPaste(event: ClipboardEvent): void {
    const digits = event.clipboardData?.getData('text').replace(/\D/g, '').slice(0, 6) ?? '';
    if (!digits) return;
    event.preventDefault();
    const next = Array(6).fill('');
    digits.split('').forEach((d, idx) => {
      next[idx] = d;
    });
    this.otp.set(next);
    setTimeout(() => this.focusBox(Math.min(digits.length, 5)), 0);
  }

  submitOtp(): void {
    if (!this.otpFilled || this.loading()) return;
    this.loading.set(true);
    this.auth
      .verifyOtp(this.email.trim(), this.otp().join(''))
      .pipe(takeUntilDestroyed(this.destroyRef))
      .subscribe({
        next: ({ player }) => {
          this.session.setPlayer(player);
          this.toast.push(`¡Bienvenido, ${player.username}!`, 'success');
          this.router.navigate(['/lobby']);
        },
        error: (err) => {
          this.loading.set(false);
          const msg =
            err.status === 400
              ? (err.error?.message ?? 'Código incorrecto o expirado')
              : 'Error al verificar. Intentá de nuevo.';
          this.toast.push(msg, 'error');
        },
      });
  }

  resendOtp(): void {
    if (this.countdown() > 0 || this.loading()) return;
    this.loading.set(true);
    this.auth
      .requestOtp(this.email.trim())
      .pipe(takeUntilDestroyed(this.destroyRef))
      .subscribe({
        next: () => {
          this.loading.set(false);
          this.startCountdown();
          this.toast.push('Código reenviado.', 'success');
        },
        error: () => {
          this.loading.set(false);
          this.toast.push('No se pudo reenviar.', 'error');
        },
      });
  }

  private startCountdown(): void {
    this.countdownSub?.unsubscribe();
    this.countdown.set(RESEND_SECS);
    this.countdownSub = interval(1000).subscribe(() => {
      const next = this.countdown() - 1;
      this.countdown.set(next);
      if (next <= 0) this.countdownSub?.unsubscribe();
    });
  }

  private focusBox(i: number): void {
    this.otpInputs?.get(i)?.nativeElement.focus();
  }

  backToEmail(): void {
    this.step.set('email');
    this.emailError.set('');
    this.usernameError.set('');
    this.countdownSub?.unsubscribe();
    this.countdown.set(0);
  }
}
