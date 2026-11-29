import { Injectable, inject } from '@angular/core';
import { HttpClient, HttpErrorResponse, HttpParams } from '@angular/common/http';
import { Observable, of } from 'rxjs';
import { catchError, map } from 'rxjs/operators';
import { API } from '../constants/api';
import { ChatMessage } from './websocket.service';
import {

  GameEventSchema,
  GameStateViewSchema,
  GameSummarySchema,
  ReconnectResponseSchema,
} from '../../shared/models/zod-schemas';
import {
  GameSummary,
  GameStateView,
  CreateGameRequest,
  JoinByCodeRequest,
  JoinGameRequest,
  GameAction,
  ReconnectResponse,
  GameHistory,
  GameStatus,
  GameEvent,
} from '../../shared/models/game.model';

@Injectable({ providedIn: 'root' })
export class GameService {
  private http = inject(HttpClient);

  getAll(status?: GameStatus): Observable<GameSummary[]> {
    const params = status ? new HttpParams().set('status', status) : undefined;
    return this.http
      .get<unknown>(API.games.base, { params })
      .pipe(map((response) => GameSummarySchema.array().parse(response)));
  }

  getState(gameId: string, viewerId: number): Observable<GameStateView> {
    const params = new HttpParams().set('viewerId', viewerId);
    return this.http
      .get<unknown>(API.games.byId(gameId), { params })
      .pipe(map((response) => GameStateViewSchema.parse(response)));
  }

  create(request: CreateGameRequest): Observable<GameSummary> {
    return this.http
      .post<unknown>(API.games.base, request)
      .pipe(map((response) => GameSummarySchema.parse(response)));
  }

  join(gameId: string, request: JoinGameRequest): Observable<GameStateView> {
    return this.http
      .post<unknown>(API.games.join(gameId), request)
      .pipe(map((response) => GameStateViewSchema.parse(response)));
  }

  executeAction(gameId: string, action: GameAction): Observable<GameStateView> {
    return this.http
      .post<unknown>(API.games.actions(gameId), action)
      .pipe(map((response) => GameStateViewSchema.parse(response)));
  }

  getLog(gameId: string): Observable<GameEvent[]> {
    return this.http.get<unknown>(API.games.log(gameId)).pipe(
      map((response) => GameEventSchema.array().parse(response)),
    );
  }

  /** Persisted chat history of the live match (V71). Empty once the game is finished. */
  getChatHistory(gameId: string): Observable<ChatMessage[]> {
    return this.http.get<ChatMessage[]>(API.games.chat(gameId));
  }

  reconnect(gameId: string, playerId: number, lastSequence = 0): Observable<ReconnectResponse> {
    const params = new HttpParams().set('playerId', playerId).set('lastSequence', lastSequence);
    return this.http
      .get<unknown>(API.games.reconnect(gameId), { params })
      .pipe(map((response) => ReconnectResponseSchema.parse(response)));
  }

  abandon(gameId: string, playerId: number): Observable<void> {
    const params = new HttpParams().set('playerId', playerId);
    return this.http.delete<void>(API.games.byId(gameId), { params });
  }

  quickMatch(playerId: number, deckId: number): Observable<GameStateView> {
    return this.http
      .post<unknown>(API.games.matchmaking, { playerId, deckId })
      .pipe(map((response) => GameStateViewSchema.parse(response)));
  }

  joinByCode(request: JoinByCodeRequest): Observable<GameStateView> {
    return this.http
      .post<unknown>(API.games.joinByCode, request)
      .pipe(map((response) => GameStateViewSchema.parse(response)));
  }

  getHistory(playerId: number): Observable<GameHistory[]> {
    const params = new HttpParams().set('playerId', playerId);
    return this.http.get<GameHistory[]>(API.games.history, { params });
  }

  getActiveGameForPlayer(playerId: number): Observable<GameSummary | null> {
    const params = new HttpParams().set('playerId', playerId);
    return this.http.get<unknown>(API.games.activeForPlayer, { params }).pipe(
      map((response) => GameSummarySchema.parse(response)),
      catchError((err: HttpErrorResponse) => {
        if (err.status === 404) return of(null);
        throw err;
      }),
    );
  }
}
