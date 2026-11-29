import {
  ChangeDetectionStrategy,
  Component,
  computed,
  DestroyRef,
  inject,
  OnDestroy,
  OnInit,
  signal,
} from '@angular/core';
import { takeUntilDestroyed } from '@angular/core/rxjs-interop';
import { ActivatedRoute, Router } from '@angular/router';
import { timer, Subscription, switchMap, EMPTY } from 'rxjs';
import { GameService } from '../../../../core/services/game.service';
import { SessionService } from '../../../../core/services/session.service';
import { PetService } from '../../../../core/services/pet.service';
import { PlayerService } from '../../../../core/services/player.service';
import { PetDisplayPreferenceService } from '../../../../core/services/pet-display-preference.service';
import { GameStateView } from '../../../../shared/models/game.model';
import { MatchFoundComponent } from '../../components/match-found/match-found';

@Component({
  selector: 'app-waiting-room-page',
  standalone: true,
  imports: [MatchFoundComponent],
  changeDetection: ChangeDetectionStrategy.OnPush,
  templateUrl: './waiting-room-page.html',
})
export class WaitingRoomPage implements OnInit, OnDestroy {
  private route = inject(ActivatedRoute);
  private router = inject(Router);
  private gameService = inject(GameService);
  private petService = inject(PetService);
  private playerService = inject(PlayerService);
  private petDisplayPreference = inject(PetDisplayPreferenceService);
  readonly session = inject(SessionService);
  private destroyRef = inject(DestroyRef);

  gameId = signal('');
  mode = signal<'auto' | 'private'>('auto');
  roomCode = signal('');
  opponentName = signal<string | null>(null);
  myAvatar = signal<string | null>(null);
  private myPetPathRaw = signal<string | null>(null);
  opponentAvatar = signal<string | null>(null);
  private opponentPetPathRaw = signal<string | null>(null);
  myPetPath = computed(() => (this.petDisplayPreference.enabled() ? this.myPetPathRaw() : null));
  opponentPetPath = computed(() =>
    this.petDisplayPreference.enabled() ? this.opponentPetPathRaw() : null,
  );
  countdown = signal<number | null>(null);
  waitSeconds = signal(0);
  error = signal('');
  cancelling = signal(false);

  private pollSub?: Subscription;
  private countdownHandle?: ReturnType<typeof setInterval>;
  private waitHandle?: ReturnType<typeof setInterval>;

  ngOnInit(): void {
    const id = this.route.snapshot.paramMap.get('gameId') ?? '';
    const mode = (this.route.snapshot.queryParamMap.get('mode') ?? 'auto') as 'auto' | 'private';
    const code = this.route.snapshot.queryParamMap.get('code') ?? '';
    this.gameId.set(id);
    this.mode.set(mode);
    this.roomCode.set(code);

    this.waitHandle = setInterval(() => this.waitSeconds.update((s) => s + 1), 1000);
    this.startPolling();
    this.loadOwnAvatarAndPet();
  }

  private loadOwnAvatarAndPet(): void {
    const playerId = Number(this.session.currentPlayer()?.id ?? 0);
    this.myAvatar.set(this.session.currentPlayer()?.avatar ?? null);
    if (!playerId) return;
    this.petService.getActivePet(playerId).subscribe({
      next: (pet) => this.myPetPathRaw.set(pet?.glbAssetPath ?? null),
      error: () => {},
    });
  }

  ngOnDestroy(): void {
    this.pollSub?.unsubscribe();
    if (this.countdownHandle) clearInterval(this.countdownHandle);
    if (this.waitHandle) clearInterval(this.waitHandle);
  }

  private startPolling(): void {
    const playerId = Number(this.session.currentPlayer()?.id ?? 0);
    this.pollSub = timer(0, 3000)
      .pipe(
        takeUntilDestroyed(this.destroyRef),
        switchMap(() => {
          if (this.countdown() !== null) return EMPTY;
          return this.gameService.getState(this.gameId(), playerId);
        }),
      )
      .subscribe({
        next: (state) => this.handleState(state),
        error: () => {},
      });
  }

  private handleState(state: GameStateView): void {
    if (state.status !== 'WAITING') {
      this.pollSub?.unsubscribe();
      const me = String(this.session.currentPlayer()?.id ?? '');
      const opponent = state.player1?.playerId === me ? state.player2 : state.player1;
      this.opponentName.set(opponent?.playerName ?? 'Oponente');
      this.loadOpponentAvatarAndPet(opponent?.playerId);
      this.startCountdown();
    }
  }

  private loadOpponentAvatarAndPet(opponentPlayerId: string | undefined): void {
    const opponentId = Number(opponentPlayerId);
    if (!opponentId) return;
    this.playerService.getById(opponentId).subscribe({
      next: (player) => this.opponentAvatar.set(player.avatar ?? null),
      error: () => {},
    });
    this.petService.getActivePet(opponentId).subscribe({
      next: (pet) => this.opponentPetPathRaw.set(pet?.glbAssetPath ?? null),
      error: () => {},
    });
  }

  private startCountdown(): void {
    this.countdown.set(3);
    if (this.waitHandle) clearInterval(this.waitHandle);
    this.countdownHandle = setInterval(() => {
      const c = this.countdown();
      if (c !== null && c > 1) {
        this.countdown.set(c - 1);
      } else {
        clearInterval(this.countdownHandle);
        this.router.navigate(['/game', this.gameId()]);
      }
    }, 1000);
  }

  copyCode(): void {
    navigator.clipboard.writeText(this.roomCode()).catch(() => {});
  }

  copyLink(): void {
    const url = `${window.location.origin}/lobby?joinCode=${this.roomCode()}`;
    navigator.clipboard.writeText(url).catch(() => {});
  }

  cancel(): void {
    const playerId = Number(this.session.currentPlayer()?.id ?? 0);
    this.cancelling.set(true);
    this.pollSub?.unsubscribe();
    this.gameService.abandon(this.gameId(), playerId).subscribe({
      next: () => this.router.navigate(['/lobby']),
      error: () => this.router.navigate(['/lobby']),
    });
  }

  formatWait(seconds: number): string {
    const m = Math.floor(seconds / 60);
    const s = seconds % 60;
    return m > 0 ? `${m}:${s.toString().padStart(2, '0')} min` : `${s}s`;
  }
}
