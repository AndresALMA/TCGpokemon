import { Injectable, inject, signal } from '@angular/core';
import { GameEvent } from '../../shared/models/game.model';
import { GameService } from './game.service';

const MAX_ITEMS = 20;

export interface ActionLogItem {
  id: string;
  turn: number;
  playerId: string;
  type: GameEvent['type'];
  message: string;
  timestamp: string;
  source: 'rest' | 'ws';
}

@Injectable({ providedIn: 'root' })
export class ActionLogService {
  readonly items = signal<ActionLogItem[]>([]);

  private readonly gameService = inject(GameService);

  addEvent(event: GameEvent): void {
    this.append(this.fromEvent(event, 'ws'));
  }

  catchUp(gameId: string): void {
    this.gameService.getLog(gameId).subscribe({
      next: (events) => this.items.set(events.slice(-MAX_ITEMS).map((event) => this.fromEvent(event, 'rest'))),
      error: () => {
        // Keep live WS events visible when REST catch-up is temporarily unavailable.
      },
    });
  }

  clear(): void {
    this.items.set([]);
  }

  /**
   * Returns a personalized message for toast notifications.
   * Uses FIRST person ("Jugaste X") when `event.playerId === currentPlayerId`,
   * THIRD person ("El enemigo jugó X") otherwise.
   * Returns `null` for events that should not produce a toast (e.g. TURN_ENDED).
   */
  personalizedMessageForEvent(event: GameEvent, currentPlayerId: string): string | null {
    const isMe = event.playerId === currentPlayerId;

    switch (event.type) {
      case 'CARD_PLAYED':
        return isMe ? `Jugaste ${event.cardName}` : `El enemigo jugó ${event.cardName}`;
      case 'ENERGY_ATTACHED':
        return isMe ? 'Uniste una energía' : 'El enemigo unió una energía';
      case 'EVOLVED':
        return isMe ? `Evolucionaste ${event.toCardId}` : `El enemigo evolucionó ${event.fromCardId}`;
      case 'ATTACKED':
        return isMe ? `Usaste ${event.attackName}` : `El enemigo usó ${event.attackName}`;
      case 'DAMAGE_DEALT':
        return isMe ? `Causaste ${event.damageAmount} de daño` : `El enemigo causó ${event.damageAmount} de daño`;
      case 'KNOCKOUT':
        return isMe ? `¡Debilitaste a ${event.knockedOutCardId}!` : `¡El enemigo debilitó a ${event.knockedOutCardId}!`;
      case 'PRIZE_TAKEN':
        return isMe ? `Tomaste ${event.prizesTaken} premio(s)` : `El enemigo tomó ${event.prizesTaken} premio(s)`;
      case 'STATUS_APPLIED': {
        const statusLabels: Record<string, string> = {
          POISONED: 'Envenenado — +10 daño al final del turno',
          BURNED: 'Quemado — 20 daño + moneda al final del turno',
          ASLEEP: 'Dormido — no puede atacar ni retirar',
          CONFUSED: 'Confundido — puede atacarse a sí mismo (50%)',
          PARALYZED: 'Paralizado — no puede atacar ni retirar',
        };
        return statusLabels[event.statusName] ?? event.statusName;
      }
      case 'TURN_ENDED':
        return null;
      case 'GAME_FINISHED':
        return isMe ? 'Partida terminada. Ganaste' : `Partida terminada. Ganó ${event.winnerId}`;
      case 'MULLIGAN_DECLARED':
        return isMe ? `Mulligan: ${event.mulliganCount} vez/veces` : 'El enemigo declaró mulligan';
      case 'OPPONENT_DREW_EXTRA_CARD':
        return null;
      case 'SUDDEN_DEATH_STARTED':
        return '¡Muerte súbita!';
    }
  }

  messageForEvent(event: GameEvent): string {
    const prefix = `Turno ${event.turn}: `;

    switch (event.type) {
      case 'CARD_PLAYED':
        return `${prefix}Jugador ${event.playerId} jugó ${event.cardName}`;
      case 'ENERGY_ATTACHED':
        return `${prefix}Jugador ${event.playerId} unió una energía`;
      case 'EVOLVED':
        return `${prefix}Jugador ${event.playerId} evolucionó ${event.fromCardId} a ${event.toCardId}`;
      case 'ATTACKED':
        return `${prefix}Jugador ${event.playerId} usó ${event.attackName}`;
      case 'DAMAGE_DEALT':
        return `${prefix}Jugador ${event.playerId} causó ${event.damageAmount} de daño`;
      case 'KNOCKOUT':
        return `${prefix}¡${event.knockedOutCardId} fue debilitado!`;
      case 'PRIZE_TAKEN':
        return `${prefix}Jugador ${event.playerId} tomó ${event.prizesTaken} premio(s)`;
      case 'STATUS_APPLIED': {
        const statusLabels: Record<string, string> = {
          POISONED: 'Envenenado — +10 daño al final del turno',
          BURNED: 'Quemado — 20 daño + moneda al final del turno',
          ASLEEP: 'Dormido — no puede atacar ni retirar',
          CONFUSED: 'Confundido — puede atacarse a sí mismo (50%)',
          PARALYZED: 'Paralizado — no puede atacar ni retirar',
        };
        const label = statusLabels[event.statusName] ?? event.statusName;
        return `${prefix}Jugador ${event.playerId}: ${label}`;
      }
      case 'TURN_ENDED':
        return `${prefix}Turno terminado. Sigue ${event.nextPlayerId}`;
      case 'GAME_FINISHED':
        return `${prefix}Partida terminada. Ganó ${event.winnerId}`;
      case 'MULLIGAN_DECLARED':
        return `${prefix}Mulligan declarado por ${event.playerId}`;
      case 'OPPONENT_DREW_EXTRA_CARD':
        return `${prefix}El rival robó ${event.extraCardsDrawn} carta(s) extra`;
      case 'SUDDEN_DEATH_STARTED':
        return `${prefix}Muerte súbita iniciada`;
    }
  }

  private append(item: ActionLogItem): void {
    this.items.update((current) => {
      const next = [...current, item];
      return next.length > MAX_ITEMS ? next.slice(-MAX_ITEMS) : next;
    });
  }

  private fromEvent(event: GameEvent, source: ActionLogItem['source']): ActionLogItem {
    return {
      id: `${source}-${event.timestamp}-${event.type}`,
      turn: event.turn,
      playerId: event.playerId,
      type: event.type,
      message: this.messageForEvent(event),
      timestamp: event.timestamp,
      source,
    };
  }
}
