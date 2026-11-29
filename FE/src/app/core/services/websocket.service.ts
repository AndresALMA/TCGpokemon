import { Injectable, signal } from '@angular/core';
import { Client, IFrame, IMessage } from '@stomp/stompjs';
import { Observable, Subject } from 'rxjs';
import SockJS from 'sockjs-client';
import { environment } from '../../../environments/environment';
import { GameEvent, GameStateView } from '../../shared/models/game.model';
import { GameEventSchema, GameStateViewSchema } from '../../shared/models/zod-schemas';

export type ConnectionState = 'CONNECTED' | 'RECONNECTING' | 'DISCONNECTED';

export interface ChatMessage {
  gameId: string;
  playerId: string;
  username: string;
  text: string;
  sentAt: string;
}

export interface EmoteMessage {
  gameId: string;
  playerId: string;
  emote: string;
}

const HEARTBEAT_MS = 10000;
const MAX_RECONNECT_RETRIES = 5;
const MAX_RECONNECT_DELAY_MS = 30000;
const API_BASE = environment.apiBase;

export function calculateReconnectDelay(attempt: number): number {
  return Math.min(1000 * 2 ** Math.max(attempt - 1, 0), MAX_RECONNECT_DELAY_MS);
}

@Injectable({ providedIn: 'root' })
export class WebSocketService {
  readonly connectionState = signal<ConnectionState>('DISCONNECTED');
  readonly state = signal<GameStateView | null>(null);

  readonly events$: Observable<GameEvent>;
  readonly errors$: Observable<string>;
  readonly chat$: Observable<ChatMessage>;
  readonly emotes$: Observable<EmoteMessage>;

  private readonly eventsSubject = new Subject<GameEvent>();
  private readonly errorsSubject = new Subject<string>();
  private readonly chatSubject = new Subject<ChatMessage>();
  private readonly emotesSubject = new Subject<EmoteMessage>();

  private stompClient: Client | null = null;
  private currentGameId: string | null = null;
  private currentPlayerId: string | null = null;
  private currentAuthToken: string | null = null;
  private retryAttempt = 0;
  private intentionalDisconnect = false;

  constructor() {
    this.events$ = this.eventsSubject.asObservable();
    this.errors$ = this.errorsSubject.asObservable();
    this.chat$ = this.chatSubject.asObservable();
    this.emotes$ = this.emotesSubject.asObservable();
  }

  connect(gameId: string, playerId?: string, authToken?: string): void {
    if (this.connectionState() !== 'DISCONNECTED') {
      return;
    }

    this.currentGameId = gameId;
    this.currentPlayerId = playerId ?? null;
    this.currentAuthToken = authToken ?? null;
    this.retryAttempt = 0;
    this.intentionalDisconnect = false;
    this.connectionState.set('RECONNECTING');

    this.stompClient = this.createClient(authToken);
    this.configureClientCallbacks(this.stompClient);
    this.stompClient.activate();
  }

  disconnect(): void {
    this.intentionalDisconnect = true;
    this.connectionState.set('DISCONNECTED');
    this.retryAttempt = 0;
    this.currentGameId = null;
    this.currentAuthToken = null;

    const client = this.stompClient;
    this.stompClient = null;
    void client?.deactivate();
  }

  sendChat(gameId: string, message: Omit<ChatMessage, 'sentAt'>): void {
    if (!this.stompClient?.connected) {
      return;
    }

    this.stompClient.publish({
      destination: `/app/game/${gameId}/chat`,
      body: JSON.stringify(message),
    });
  }

  /** Broadcasts a cosmetic pet emote to the other player (identity is set server-side). */
  sendEmote(gameId: string, emote: string): void {
    if (!this.stompClient?.connected) {
      return;
    }
    this.stompClient.publish({
      destination: `/app/game/${gameId}/emote`,
      body: JSON.stringify({ gameId, emote }),
    });
  }

  protected createClient(authToken?: string): Client {
    const params = new URLSearchParams();
    if (this.currentGameId) params.set('gameId', this.currentGameId);
    if (this.currentPlayerId) params.set('playerId', this.currentPlayerId);
    const query = params.size > 0 ? `?${params.toString()}` : '';
    return new Client({
      webSocketFactory: () => new SockJS(`${API_BASE}/ws${query}`),
      connectHeaders: authToken ? { Authorization: `Bearer ${authToken}` } : {},
      heartbeatOutgoing: HEARTBEAT_MS,
      heartbeatIncoming: HEARTBEAT_MS,
      reconnectDelay: 0,
    });
  }

  private configureClientCallbacks(client: Client): void {
    client.onConnect = () => this.onConnected();
    client.onWebSocketClose = () => this.onWebSocketClose();
    client.onStompError = (frame: IFrame) =>
      this.emitError(frame.headers['message'] ?? 'STOMP error');
  }

  private onConnected(): void {
    this.connectionState.set('CONNECTED');
    this.retryAttempt = 0;
    this.subscribeToGameSession();
  }

  private subscribeToGameSession(): void {
    if (!this.stompClient || !this.currentGameId) {
      return;
    }

    // A player subscribes ONLY to their own filtered topic. The base /state topic is the
    // spectator view (viewerId=null → options null, hands hidden); if a player also listened
    // to it, that spectator message could overwrite their filtered view and null out
    // owner-only data like a pending decision's options — leaving setup/mulligan stuck.
    if (this.currentPlayerId) {
      this.stompClient.subscribe(
        `/topic/game/${this.currentGameId}/state/${this.currentPlayerId}`,
        (message) => {
          const parsed = this.parseJsonMessage(message, GameStateViewSchema, 'state');
          if (parsed) {
            this.state.set(parsed);
          }
        },
      );
    } else {
      this.stompClient.subscribe(`/topic/game/${this.currentGameId}/state`, (message) => {
        const parsed = this.parseJsonMessage(message, GameStateViewSchema, 'state');
        if (parsed) {
          this.state.set(parsed);
        }
      });
    }

    this.stompClient.subscribe(`/topic/game/${this.currentGameId}/events`, (message) => {
      const parsed = this.parseJsonMessage(message, GameEventSchema, 'event');
      if (parsed) {
        this.eventsSubject.next(parsed);
      }
    });

    this.stompClient.subscribe(`/topic/game/${this.currentGameId}/chat`, (message) => {
      try {
        const parsed = JSON.parse(message.body) as ChatMessage;
        if (parsed?.text) {
          this.chatSubject.next(parsed);
        }
      } catch {
        // Ignore malformed chat payloads.
      }
    });

    this.stompClient.subscribe(`/topic/game/${this.currentGameId}/emote`, (message) => {
      try {
        const parsed = JSON.parse(message.body) as EmoteMessage;
        if (parsed?.playerId && parsed?.emote) {
          this.emotesSubject.next(parsed);
        }
      } catch {
        // Ignore malformed emote payloads (cosmetic, non-critical).
      }
    });

    this.stompClient.subscribe('/user/queue/errors', (message) => {
      this.emitError(this.parseErrorMessage(message.body));
    });
  }

  private parseJsonMessage<T>(
    message: IMessage,
    schema: { parse: (value: unknown) => T },
    label: string,
  ): T | null {
    try {
      return schema.parse(JSON.parse(message.body));
    } catch (error) {
      console.warn(`Invalid WebSocket ${label} message discarded`, error);
      return null;
    }
  }

  private parseErrorMessage(body: string): string {
    try {
      const parsed = JSON.parse(body) as { error?: unknown; message?: unknown };
      if (typeof parsed.error === 'string') {
        return parsed.error;
      }
      if (typeof parsed.message === 'string') {
        return parsed.message;
      }
      return body;
    } catch {
      return body;
    }
  }

  private emitError(message: string): void {
    this.errorsSubject.next(message);
  }

  private onWebSocketClose(): void {
    if (this.intentionalDisconnect || this.connectionState() === 'DISCONNECTED') {
      this.intentionalDisconnect = false;
      return;
    }

    this.connectionState.set('RECONNECTING');
    this.scheduleReconnect();
  }

  private scheduleReconnect(): void {
    this.retryAttempt++;

    if (this.retryAttempt > MAX_RECONNECT_RETRIES) {
      this.connectionState.set('DISCONNECTED');
      return;
    }

    window.setTimeout(() => {
      this.stompClient?.activate();
    }, calculateReconnectDelay(this.retryAttempt));
  }
}
