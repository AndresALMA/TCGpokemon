import { Injectable, inject } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { Observable } from 'rxjs';
import { map } from 'rxjs/operators';
import { z } from 'zod';
import { API } from '../constants/api';
import { Player, CreatePlayerRequest } from '../../shared/models/player.model';

const PlayerSchema = z.object({
  id: z.number(),
  username: z.string(),
  email: z.string(),
  createdAt: z.string(),
  avatar: z.string().nullable().optional(),
  externalUserId: z.string().nullable().optional(),
});

const PlayerListSchema = z.array(PlayerSchema);

@Injectable({ providedIn: 'root' })
export class PlayerService {
  private http = inject(HttpClient);

  getAll(): Observable<Player[]> {
    return this.http
      .get<Player[]>(API.players.base)
      .pipe(map((data) => PlayerListSchema.parse(data)));
  }

  getById(id: number): Observable<Player> {
    return this.http
      .get<Player>(API.players.byId(id))
      .pipe(map((data) => PlayerSchema.parse(data)));
  }

  create(request: CreatePlayerRequest): Observable<Player> {
    return this.http
      .post<Player>(API.players.base, request)
      .pipe(map((data) => PlayerSchema.parse(data)));
  }

  updateAvatar(id: number, avatarUrl: string): Observable<Player> {
    return this.http
      .put<Player>(`${API.players.byId(id)}/avatar`, { avatarUrl })
      .pipe(map((data) => PlayerSchema.parse(data)));
  }

  getUnlockedCosmetics(id: number): Observable<string[]> {
    return this.http.get<string[]>(API.players.cosmetics(id));
  }

  unlockCosmetic(id: number, cosmeticKey: string, price: number = 250): Observable<void> {
    return this.http.post<void>(
      `${API.players.unlockCosmetic(id)}?cosmeticKey=${cosmeticKey}&price=${price}`,
      {},
    );
  }
}
