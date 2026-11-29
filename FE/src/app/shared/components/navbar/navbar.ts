import { Component, computed, inject, signal, OnInit } from '@angular/core';
import { NavigationEnd, Router, RouterLink, RouterLinkActive } from '@angular/router';
import { toSignal } from '@angular/core/rxjs-interop';
import { filter, map } from 'rxjs';
import { SessionService } from '../../../core/services/session.service';
import { PetService } from '../../../core/services/pet.service';
import { BoosterShopService } from '../../../core/services/booster-shop.service';

@Component({
  selector: 'app-navbar',
  standalone: true,
  imports: [RouterLink, RouterLinkActive],
  templateUrl: './navbar.html',
})
export class Navbar implements OnInit {
  readonly session = inject(SessionService);
  readonly shopService = inject(BoosterShopService);
  private router = inject(Router);
  private petService = inject(PetService);
  readonly menuOpen = signal(false);
  readonly dotsMenuOpen = signal(false);
  readonly credits = signal(0);

  toggleDotsMenu(): void {
    this.dotsMenuOpen.update((v) => !v);
  }

  closeDotsMenu(): void {
    this.dotsMenuOpen.set(false);
  }

  private readonly currentUrl = toSignal(
    this.router.events.pipe(
      filter((event) => event instanceof NavigationEnd),
      map((event) => (event as NavigationEnd).urlAfterRedirects),
    ),
    { initialValue: this.router.url },
  );

  readonly showModeSubbar = computed(
    () => this.currentUrl().startsWith('/lobby') || this.currentUrl().startsWith('/info'),
  );

  readonly isLearningSubbar = computed(() => this.currentUrl().startsWith('/info/aprender'));

  ngOnInit(): void {
    const player = this.session.currentPlayer();
    if (player) {
      this.petService.getCredits(player.id).subscribe({
        next: (res) => {
          this.credits.set(res.credits);
          this.shopService.credits.set(res.credits);
        },
        error: () => {},
      });
    }
  }

  toggleMenu(): void {
    this.menuOpen.update((v) => !v);
  }

  closeMenu(): void {
    this.menuOpen.set(false);
  }

  logout(): void {
    this.session.logout().subscribe({
      next: () => {
        this.closeMenu();
        this.closeDotsMenu();
        this.router.navigate(['/auth/login']);
      },
    });
  }
}
