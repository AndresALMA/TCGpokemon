import { Injectable, inject, signal } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { Observable, of } from 'rxjs';
import { catchError, map, tap } from 'rxjs/operators';
import { Player } from '../../shared/models/player.model';
import { API } from '../constants/api';
import { AuthService } from './auth.service';
import { BoosterShopService } from './booster-shop.service';

const SESSION_KEY = 'pokemon_tcg_player';
const TEMP_AUTH_BYPASS = false;
const TEMP_PLAYER: Player = {
  id: 1,
  username: 'Entrenador',
  email: 'local@pokemon.test',
  createdAt: new Date(0).toISOString(),
  avatar: null,
};

@Injectable({ providedIn: 'root' })
export class SessionService {
  private http = inject(HttpClient);
  private auth = inject(AuthService);
  private boosterShop = inject(BoosterShopService);

  readonly currentPlayer = signal<Player | null>(this.loadFromStorage());

  setPlayer(player: Player): void {
    this.currentPlayer.set(player);
    localStorage.setItem(SESSION_KEY, JSON.stringify(player));
    this.boosterShop.grantStarterForPlayer(player.id);
  }

  clearPlayer(): void {
    this.currentPlayer.set(null);
    localStorage.removeItem(SESSION_KEY);
  }

  resetInvalidSession(): Player | null {
    if (!TEMP_AUTH_BYPASS) {
      this.clearPlayer();
      return null;
    }
    this.setPlayer(TEMP_PLAYER);
    return TEMP_PLAYER;
  }

  /** Closes the server-side session when possible and always clears local session state. */
  logout(): Observable<void> {
    return this.auth.logout().pipe(
      catchError(() => of(undefined)),
      tap(() => this.clearPlayer()),
      map(() => undefined),
    );
  }

  /** Called at app init — validates that the stored JWT is still accepted by the backend.
   *  On 401 the jwtInterceptor handles clearPlayer() + redirect to /auth/login. */
  validateSession(): Observable<void> {
    const player = this.currentPlayer();
    if (!player) return of(undefined);
    return this.http.get<Player>(API.players.byId(player.id)).pipe(
      tap((p) => this.setPlayer(p)),
      map(() => undefined),
      catchError(() => {
        this.resetInvalidSession();
        return of(undefined);
      }),
    );
  }

  private loadFromStorage(): Player | null {
    const raw = localStorage.getItem(SESSION_KEY);
    if (!raw) return TEMP_AUTH_BYPASS ? TEMP_PLAYER : null;
    try {
      const p = JSON.parse(raw) as Player;
      p.id = Number(p.id);
      return p;
    } catch {
      return TEMP_AUTH_BYPASS ? TEMP_PLAYER : null;
    }
  }
}
