import { ChangeDetectionStrategy, Component, OnDestroy, OnInit, inject, signal } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { ActivatedRoute, Router } from '@angular/router';
import { catchError, of, timer } from 'rxjs';
import { API } from '../../../../core/constants/api';
import { SessionService } from '../../../../core/services/session.service';
import { CardService } from '../../../../core/services/card.service';
import { ExternalAuthService } from '../../../../core/services/external-auth.service';

/** Minimum time the splash screen stays visible, so it never just flashes. */
const MIN_VISIBLE_MS = 1800;

/**
 * App entry point ('' route). Shows a short animated loading screen while it
 * warms up the backend (GET /ping) and pre-warms the card catalog, then routes
 * to the lobby (if there's an active session) or to the OTP login screen.
 *
 * This does not perform authentication itself — see SessionService / authGuard.
 */
@Component({
  selector: 'app-splash-page',
  templateUrl: './splash-page.html',
  styleUrl: './splash-page.css',
  changeDetection: ChangeDetectionStrategy.OnPush,
})
export class SplashPage implements OnInit, OnDestroy {
  private readonly http = inject(HttpClient);
  private readonly router = inject(Router);
  private readonly route = inject(ActivatedRoute);
  private readonly session = inject(SessionService);
  private readonly cardService = inject(CardService);
  private readonly externalAuth = inject(ExternalAuthService);

  readonly statusText = signal('Conectando con el servidor...');
  readonly progress = signal(0);

  private progressInterval: ReturnType<typeof setInterval> | null = null;
  private loadingComplete = false;

  ngOnDestroy(): void {
    this.clearProgressInterval();
  }

  ngOnInit(): void {
    const started = Date.now();
    const params = this.route.snapshot.queryParamMap;
    this.externalAuth.captureFromQueryParams({
      uid: params.get('uid'),
      token: params.get('token'),
    });

    // Advance 3% every 40ms: reaches 90% in ~1200ms (simulated), then waits for real loading.
    // When loading completes, cap lifts to 100% and bar fills the rest.
    this.progressInterval = setInterval(() => {
      const cap = this.loadingComplete ? 100 : 90;
      const current = this.progress();
      const next = Math.min(cap, current + 3);
      this.progress.set(next);
      if (next >= 100) {
        this.clearProgressInterval();
      }
    }, 40);

    // Best-effort warm-up: failures must not block the splash transition.
    this.http
      .get(API.ping, { responseType: 'text' })
      .pipe(catchError(() => of(null)))
      .subscribe(() => {
        this.statusText.set('Cargando catálogo de cartas...');

        this.cardService.getAll().pipe(
          catchError(() => of([])),
        ).subscribe(() => {
          this.loadingComplete = true;
          this.statusText.set('Listo');
          this.navigateAfterMinDelay(started);
        });
      });
  }

  private navigateAfterMinDelay(started: number): void {
    const elapsed = Date.now() - started;
    const remaining = Math.max(0, MIN_VISIBLE_MS - elapsed);

    timer(remaining).subscribe(() => {
      const target = this.session.currentPlayer() ? '/lobby' : '/auth/login';
      this.router.navigateByUrl(target);
    });
  }

  private clearProgressInterval(): void {
    if (this.progressInterval !== null) {
      clearInterval(this.progressInterval);
      this.progressInterval = null;
    }
  }
}
