import {
  ChangeDetectionStrategy,
  Component,
  computed,
  inject,
  OnDestroy,
  OnInit,
  signal,
} from '@angular/core';
import { Title } from '@angular/platform-browser';
import { BattlePassService } from '../../../../core/services/battle-pass.service';
import { DailyQuest } from '../../../../shared/models/battle-pass.model';
import {
  PackOpeningCard,
  PackOpeningModal,
} from '../../../../shared/components/pack-opening-modal/pack-opening-modal';

type RewardState = 'locked' | 'available' | 'claimed' | 'current';

const PACK_IMAGES = [
  '/img/sobre-corona-astral-transparent.png',
  '/img/sobre2-transparent.png',
  '/img/sobre4-transparent.png',
  '/img/sobre5-transparent.png',
] as const;

const PACK_IMAGE_FALLBACK = PACK_IMAGES[0];

@Component({
  selector: 'app-battle-pass-page',
  changeDetection: ChangeDetectionStrategy.OnPush,
  templateUrl: './battle-pass-page.html',
  styleUrls: ['./battle-pass-page.css'],
  imports: [PackOpeningModal],
})
export class BattlePassPage implements OnInit, OnDestroy {
  readonly bp = inject(BattlePassService);
  readonly pendingPackLevel = signal<number | null>(null);
  readonly packModalOpen = computed(() => this.pendingPackLevel() !== null);
  readonly packClaimConfirmed = computed(() => {
    const level = this.pendingPackLevel();
    return level !== null && this.bp.isClaimed(level);
  });
  readonly packOpeningCards = computed<PackOpeningCard[]>(() =>
    this.bp.lastClaimedCards().map((card) => ({
      id: card.id,
      name: card.name,
      imageUrl: card.imageUrl,
      detail:
        card.duplicateCredits > 0
          ? `Duplicada: +${card.duplicateCredits} créditos`
          : `Cantidad: ${card.quantity}/4`,
    })),
  );
  readonly activePackImage = computed(() => {
    const level = this.pendingPackLevel();
    return level === null ? PACK_IMAGE_FALLBACK : this.packImage(level);
  });
  private title = inject(Title);
  private timerId: ReturnType<typeof setInterval> | null = null;

  ngOnInit(): void {
    this.bp.load();
    this.bp.tickSeasonClock();
    this.timerId = setInterval(() => this.bp.tickSeasonClock(), 1_000);
    this.title.setTitle('Pase de Combate | Pokémon TCG');
  }

  ngOnDestroy(): void {
    if (this.timerId !== null) {
      clearInterval(this.timerId);
    }
  }

  /** Determine visual state of a reward at a given level */
  rewardState(level: number): RewardState {
    if (this.bp.isClaimed(level)) return 'claimed';
    if (this.bp.isLocked(level)) return 'locked';
    // Available = unclaimed AND at or below current level
    if (level === this.bp.currentLevel()) return 'current';
    return 'available';
  }

  /** Claim a reward by level */
  claim(level: number): void {
    const reward = this.bp.rewards().find((item) => item.level === level);
    if (reward?.type === 'BOOSTER' && reward.status === 'AVAILABLE') {
      this.bp.dismissClaimResult();
      this.pendingPackLevel.set(level);
      return;
    }

    this.bp.claimReward(level);
  }

  confirmPackClaim(): void {
    const level = this.pendingPackLevel();
    if (level !== null) this.bp.claimReward(level);
  }

  closePackModal(): void {
    this.pendingPackLevel.set(null);
    this.bp.dismissClaimResult();
  }

  missionDescription(quest: DailyQuest): string {
    return quest.description;
  }

  packImage(level: number): string {
    return PACK_IMAGES[(Math.max(level, 1) - 1) % PACK_IMAGES.length];
  }

  usePackImageFallback(event: Event): void {
    const image = event.currentTarget;

    if (image instanceof HTMLImageElement && image.getAttribute('src') !== PACK_IMAGE_FALLBACK) {
      image.src = PACK_IMAGE_FALLBACK;
    }
  }

  /** TrackBy for reward list */
  trackByLevel(_index: number, reward: { level: number }): number {
    return reward.level;
  }

  /** TrackBy for quests */
  trackById(_index: number, quest: DailyQuest): string {
    return quest.id;
  }

  retry(): void {
    this.bp.load();
  }
}
