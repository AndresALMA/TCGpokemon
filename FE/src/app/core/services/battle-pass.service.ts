import { HttpClient, HttpErrorResponse } from '@angular/common/http';
import { Injectable, computed, inject, signal } from '@angular/core';
import { finalize } from 'rxjs/operators';
import { API } from '../constants/api';
import {
  BattlePassCardReward,
  BattlePassClaimResponse,
  BattlePassReward,
  BattlePassState,
} from '../../shared/models/battle-pass.model';
import { BoosterShopService } from './booster-shop.service';
import { SessionService } from './session.service';
import { ToastService } from './toast.service';

@Injectable({ providedIn: 'root' })
export class BattlePassService {
  private readonly http = inject(HttpClient);
  private readonly session = inject(SessionService);
  private readonly shop = inject(BoosterShopService);
  private readonly toast = inject(ToastService);
  private readonly clock = signal(Date.now());

  readonly state = signal<BattlePassState | null>(null);
  readonly loading = signal(false);
  readonly claimingLevel = signal<number | null>(null);
  readonly error = signal<string | null>(null);
  readonly lastClaimedCards = signal<BattlePassCardReward[]>([]);

  readonly currentLevel = computed(() => this.state()?.level ?? 1);
  readonly currentXp = computed(() => this.state()?.xp ?? 0);
  readonly xpPerLevel = computed(() => this.state()?.xpRequired ?? 500);
  readonly isPremium = computed(() => this.state()?.premium ?? false);
  readonly quests = computed(() => this.state()?.quests ?? []);
  readonly rewards = computed(() => this.state()?.rewards ?? []);
  readonly totalClaimed = computed(
    () => this.rewards().filter((reward) => reward.status === 'CLAIMED').length,
  );
  readonly xpProgress = computed(() => {
    const required = this.xpPerLevel();
    return required > 0 ? Math.min((this.currentXp() / required) * 100, 100) : 0;
  });
  readonly timeLeft = computed(() => {
    const endsAt = this.state()?.endsAt;
    if (!endsAt) return { expired: false, text: '--' };

    const diff = new Date(endsAt).getTime() - this.clock();
    if (diff <= 0) return { expired: true, text: 'FINALIZADO' };

    const totalMinutes = Math.floor(diff / 60_000);
    const totalHours = Math.floor(totalMinutes / 60);
    const totalDays = Math.floor(totalHours / 24);
    const weeks = Math.floor(totalDays / 7);
    const days = totalDays % 7;
    const hours = totalHours % 24;
    const minutes = totalMinutes % 60;

    if (weeks > 0) return { expired: false, text: `${weeks}SEM ${days}D` };
    if (totalDays > 0) return { expired: false, text: `${totalDays}D ${hours}H` };
    return { expired: false, text: `${hours}H ${minutes}M` };
  });

  constructor() {
    this.load();
  }

  load(): void {
    const playerId = this.session.currentPlayer()?.id;
    if (!playerId || this.loading()) return;

    this.loading.set(true);
    this.error.set(null);
    this.http
      .get<BattlePassState>(API.battlePass.state(playerId))
      .pipe(finalize(() => this.loading.set(false)))
      .subscribe({
        next: (state) => this.applyState(state),
        error: (error: HttpErrorResponse) => {
          const recoveredPlayer = this.recoverInvalidPlayer(error, playerId);
          if (recoveredPlayer !== null) {
            queueMicrotask(() => this.load());
            return;
          }
          this.error.set(this.errorMessage(error, 'No se pudo cargar el Pase de Combate.'));
        },
      });
  }

  claimReward(level: number): void {
    const playerId = this.session.currentPlayer()?.id;
    const reward = this.rewards().find((item) => item.level === level);
    if (!playerId || !reward || reward.status !== 'AVAILABLE' || this.claimingLevel() !== null) {
      return;
    }

    this.claimingLevel.set(level);
    this.error.set(null);
    this.http
      .post<BattlePassClaimResponse>(API.battlePass.claim(level, playerId), {})
      .pipe(finalize(() => this.claimingLevel.set(null)))
      .subscribe({
        next: (response) => {
          this.applyState(response.state);
          this.lastClaimedCards.set(response.cards);
          this.shop.addNewCards(response.cards.filter((card) => card.isNew).map((card) => card.id));
          this.toast.push(`Recompensa de nivel ${level} reclamada.`, 'success');
        },
        error: (error: { error?: { message?: string } }) => {
          const message = error.error?.message ?? 'No se pudo reclamar la recompensa.';
          this.error.set(message);
          this.toast.push(message, 'error');
        },
      });
  }

  tickSeasonClock(): void {
    const wasExpired = this.timeLeft().expired;
    this.clock.set(Date.now());
    if (!wasExpired && this.timeLeft().expired) {
      this.load();
    }
  }

  isLocked(level: number): boolean {
    return this.rewardStatus(level) === 'LOCKED';
  }

  isClaimed(level: number): boolean {
    return this.rewardStatus(level) === 'CLAIMED';
  }

  isClaiming(level: number): boolean {
    return this.claimingLevel() === level;
  }

  dismissClaimResult(): void {
    this.lastClaimedCards.set([]);
  }

  private rewardStatus(level: number): BattlePassReward['status'] | null {
    return this.rewards().find((reward) => reward.level === level)?.status ?? null;
  }

  private applyState(state: BattlePassState): void {
    this.state.set(state);
    this.clock.set(Date.now());
    this.shop.syncServerInventory(state.inventory);
  }

  private recoverInvalidPlayer(error: HttpErrorResponse, failedPlayerId: number): number | null {
    if (error.status !== 404 || !this.backendMessage(error).includes('Player not found')) {
      return null;
    }

    const recovered = this.session.resetInvalidSession();
    if (!recovered || recovered.id === failedPlayerId) {
      return null;
    }
    return recovered.id;
  }

  private errorMessage(error: HttpErrorResponse, fallback: string): string {
    const message = this.backendMessage(error);
    return message ? `${fallback} ${message}` : fallback;
  }

  private backendMessage(error: HttpErrorResponse): string {
    const body = error.error;
    if (typeof body === 'string') return body;
    if (body && typeof body === 'object' && 'message' in body) {
      return String(body.message ?? '');
    }
    return '';
  }
}
