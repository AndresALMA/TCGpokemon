import { Component, inject, computed } from '@angular/core';
import { Router, RouterOutlet, NavigationEnd } from '@angular/router';
import { Navbar } from './shared/components/navbar/navbar';
import { ToastComponent } from './shared/components/toast/toast';
import { toSignal } from '@angular/core/rxjs-interop';
import { filter, map } from 'rxjs';

const FULLSCREEN_ROUTES = ['/game', '/auth'];

@Component({
  selector: 'app-root',
  standalone: true,
  imports: [RouterOutlet, Navbar, ToastComponent],
  template: `
    @if (!isFullscreen()) {
      <app-navbar />
    }
    <router-outlet />
    <app-toast />
  `,
})
export class App {
  private router = inject(Router);

  private currentUrl = toSignal(
    this.router.events.pipe(
      filter((e) => e instanceof NavigationEnd),
      map((e) => (e as NavigationEnd).urlAfterRedirects),
    ),
    { initialValue: this.router.url },
  );

  readonly isFullscreen = computed(
    () =>
      this.currentUrl() === '/' || FULLSCREEN_ROUTES.some((r) => this.currentUrl().startsWith(r)),
  );
}
