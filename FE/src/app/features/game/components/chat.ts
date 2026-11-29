import {
  ChangeDetectionStrategy,
  Component,
  ElementRef,
  inject,
  input,
  OnDestroy,
  OnInit,
  signal,
  viewChild,
} from '@angular/core';
import { FormsModule } from '@angular/forms';
import { Subscription } from 'rxjs';
import { WebSocketService, ChatMessage } from '../../../core/services/websocket.service';
import { GameService } from '../../../core/services/game.service';

@Component({
  selector: 'app-chat',
  changeDetection: ChangeDetectionStrategy.OnPush,
  imports: [FormsModule],
  template: `
    <div class="od-glass rounded-xl p-3 flex flex-col gap-2">
      <h2 class="text-[10px] uppercase tracking-widest text-slate-500 font-heading font-600">Chat</h2>

      <div class="flex min-h-0 flex-1 flex-col gap-1 overflow-y-auto pr-1" #scrollArea>
        @for (msg of messages(); track msg.sentAt + '-' + msg.playerId) {
          <div class="text-xs rounded-lg px-2 py-1.5 animate-fade-in"
               [class.bg-holo-from\/10]="msg.playerId === viewerId()"
               [class.border]="true"
               [class.border-holo-from\/15]="msg.playerId === viewerId()"
               [class.bg-white\/4]="msg.playerId !== viewerId()"
               [class.border-white\/6]="msg.playerId !== viewerId()">
            <span class="font-heading font-600"
                  [class.text-holo-from]="msg.playerId === viewerId()"
                  [class.text-slate-500]="msg.playerId !== viewerId()">
              {{ msg.username }}:
            </span>
            <span class="text-slate-200 font-body ml-1">{{ msg.text }}</span>
          </div>
        } @empty {
          <p class="text-xs text-slate-600 font-body italic">Sin mensajes aún…</p>
        }
      </div>

      <form (ngSubmit)="send()" class="flex gap-2">
        <input
          [(ngModel)]="draft"
          name="draft"
          type="text"
          maxlength="200"
          placeholder="Escribí algo…"
          class="flex-1 bg-white/5 border border-white/8 rounded-lg px-2.5 py-1.5
            text-xs text-white placeholder-slate-600 font-body outline-none
            focus:border-holo-via transition-colors duration-150"
        />
        <button type="submit"
          [disabled]="!draft.trim()"
          class="od-btn-primary rounded-lg px-3 py-1.5 text-xs font-heading font-600
            disabled:opacity-40 disabled:cursor-not-allowed">
          Enviar
        </button>
      </form>
    </div>
  `,
})
export class ChatComponent implements OnInit, OnDestroy {
  readonly gameId = input.required<string>();
  readonly viewerId = input.required<string>();
  readonly username = input.required<string>();

  protected messages = signal<ChatMessage[]>([]);
  protected draft = '';

  private readonly scrollArea = viewChild<ElementRef<HTMLElement>>('scrollArea');
  private readonly game = inject(GameService);
  private sub?: Subscription;

  constructor(private ws: WebSocketService) {}

  ngOnInit(): void {
    // Persisted history first so reopening the panel (or reconnecting) shows the whole match (V71).
    this.game.getChatHistory(this.gameId()).subscribe({
      next: (history) => {
        this.messages.set(history.slice(-100));
        this.scrollToBottom();
      },
      error: () => {
        // Keep live messages flowing even if history catch-up is briefly unavailable.
      },
    });

    this.sub = this.ws.chat$.subscribe((msg) => {
      this.messages.update((prev) => [...prev, msg].slice(-100));
      this.scrollToBottom();
    });
  }

  ngOnDestroy(): void {
    this.sub?.unsubscribe();
  }

  protected send(): void {
    const text = this.draft.trim();
    if (!text) return;
    this.ws.sendChat(this.gameId(), {
      gameId: this.gameId(),
      playerId: this.viewerId(),
      username: this.username(),
      text,
    });
    this.draft = '';
  }

  /** Pins the view to the newest message so it is visible the instant it arrives. */
  private scrollToBottom(): void {
    // Defer until the new row is in the DOM, then jump to the bottom.
    setTimeout(() => {
      const el = this.scrollArea()?.nativeElement;
      if (el) {
        el.scrollTop = el.scrollHeight;
      }
    });
  }
}
