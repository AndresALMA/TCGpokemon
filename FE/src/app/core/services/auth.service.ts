import { Injectable, inject } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { Observable } from 'rxjs';
import { Player } from '../../shared/models/player.model';
import { API } from '../constants/api';

export interface AuthResponse {
  player: Player;
}

@Injectable({ providedIn: 'root' })
export class AuthService {
  private http = inject(HttpClient);

  checkEmail(email: string): Observable<{ exists: boolean }> {
    return this.http.post<{ exists: boolean }>(API.auth.checkEmail, { email });
  }

  requestOtp(email: string): Observable<void> {
    return this.http.post<void>(API.auth.requestOtp, { email });
  }

  verifyOtp(email: string, code: string): Observable<AuthResponse> {
    return this.http.post<AuthResponse>(API.auth.verifyOtp, { email, code });
  }

  /** Resolves the player bound to the current pokemon_session cookie, or 401 if there is none. */
  me(): Observable<AuthResponse> {
    return this.http.get<AuthResponse>(API.auth.me);
  }

  logout(): Observable<void> {
    return this.http.post<void>(API.auth.logout, {});
  }
}
