import {
  ChangeDetectionStrategy,
  Component,
  computed,
  DestroyRef,
  effect,
  inject,
  signal,
  OnInit,
  OnDestroy,
} from '@angular/core';
import { NgOptimizedImage } from '@angular/common';
import { takeUntilDestroyed } from '@angular/core/rxjs-interop';
import { Router, RouterLink, ActivatedRoute } from '@angular/router';
import { Title } from '@angular/platform-browser';
import { GameService } from '../../../../core/services/game.service';
import { DeckService } from '../../../../core/services/deck.service';
import { BattlePassService } from '../../../../core/services/battle-pass.service';
import { SessionService } from '../../../../core/services/session.service';
import { GameSummary, GameHistory } from '../../../../shared/models/game.model';
import { Deck } from '../../../../shared/models/deck.model';
import { getCustomizationOption } from '../../../deck-builder/data/deck-customization-options';

@Component({
  selector: 'app-lobby-page',
  standalone: true,
  imports: [NgOptimizedImage, RouterLink],
  changeDetection: ChangeDetectionStrategy.OnPush,
  templateUrl: './lobby-page.html',
})
export class LobbyPage implements OnInit, OnDestroy {
  private gameService = inject(GameService);
  private deckService = inject(DeckService);
  readonly battlePass = inject(BattlePassService);
  private title = inject(Title);
  private destroyRef = inject(DestroyRef);
  private route = inject(ActivatedRoute);
  readonly session = inject(SessionService);
  readonly router = inject(Router);

  games = signal<GameSummary[]>([]);
  activeGames = signal<GameSummary[]>([]);
  decks = signal<Deck[]>([]);
  history = signal<GameHistory[]>([]);
  loading = signal(false);
  error = signal('');
  creatingDeck = signal(false);
  deletingDeckId = signal<number | null>(null);
  abandoningGameId = signal<string | null>(null);

  selectedDeckId = signal<number | null>(null);
  selectedDeck = computed(
    () => this.decks().find((d) => Number(d.id) === this.selectedDeckId()) ?? null,
  );
  activeDeckName = computed(() => this.selectedDeck()?.name ?? null);
  activeDeckImageUrl = computed(() => {
    const deck = this.selectedDeck();
    if (!deck) return null;
    const option = getCustomizationOption('deckBox', deck.deckBox ?? '');
    return option?.imageUrl ?? null;
  });
  matchmaking = signal(false);


  // Modal state
  showModal = signal(false);
  joinCodeInput = signal('');
  joiningByCode = signal(false);

  private refreshHandle?: ReturnType<typeof setInterval>;

  /** Auto-dismiss delay for the error banner, mirroring the toast error duration. */
  private static readonly ERROR_DISMISS_MS = 6000;
  private errorDismissHandle?: ReturnType<typeof setTimeout>;

  constructor() {
    // The error banner is transient: whenever a message is shown, schedule its
    // automatic dismissal so it never lingers permanently on screen.
    effect(() => {
      const message = this.error();
      clearTimeout(this.errorDismissHandle);
      if (message) {
        this.errorDismissHandle = setTimeout(
          () => this.error.set(''),
          LobbyPage.ERROR_DISMISS_MS,
        );
      }
    });
  }

  // XP, levels and avatar calculations
  claimedChallenges = signal<string[]>(
    JSON.parse(localStorage.getItem('claimed_challenges') || '[]'),
  );
  challengesList = signal([
    { id: 'play_1', xpReward: 100 },
    { id: 'win_1', xpReward: 150 },
    { id: 'collection_15', xpReward: 150 },
    { id: 'decks_3', xpReward: 200 },
    { id: 'streak_3', xpReward: 300 },
    { id: 'speed_win', xpReward: 300 },
    { id: 'play_10', xpReward: 300 },
    { id: 'win_15', xpReward: 500 },
    { id: 'full_deck', xpReward: 400 },
  ]);

  wins = computed(() => this.history().filter((h) => h.result === 'WIN').length);

  totalXp = computed(() => {
    const gamesPlayed = this.history().length;
    const wins = this.wins();
    let xp = gamesPlayed * 100 + wins * 150;
    const claimed = this.claimedChallenges();
    for (const chId of claimed) {
      const found = this.challengesList().find((c) => c.id === chId);
      if (found) xp += found.xpReward;
    }
    xp += Number(localStorage.getItem('shop_purchased_xp') || '0');
    return xp;
  });

  levelInfo = computed(() => {
    const totalXp = this.totalXp();
    if (totalXp < 10) return { level: 1, xpInLevel: totalXp, pct: (totalXp / 10) * 100 };
    let level = 2;
    let accumulated = 10;
    while (level < 20) {
      const xpRequired = (level - 1) * 100;
      if (totalXp < accumulated + xpRequired) {
        return {
          level,
          xpInLevel: totalXp - accumulated,
          pct: ((totalXp - accumulated) / xpRequired) * 100,
        };
      }
      accumulated += xpRequired;
      level++;
    }
    return { level: 20, xpInLevel: 0, pct: 100 };
  });

  level = computed(() => this.levelInfo().level);
  xpInCurrentLevel = computed(() => this.levelInfo().xpInLevel);
  xpPercentage = computed(() => this.levelInfo().pct);

  avatarUrl = computed(
    () =>
      this.session.currentPlayer()?.avatar ||
      '/ptcgl/avatares/thumbnails/avatar/avatar_m_001-001-t.png',
  );


  ngOnInit(): void {
    const player = this.session.currentPlayer();
    if (!player) {
      this.router.navigate(['/auth/login']);
      return;
    }
    this.title.setTitle('Lobby | Pokemon TCG');
    this.loading.set(true);

    // When arriving from an explicit concede or game-over screen, skip the
    // rejoin redirect — the game is already finished or the player chose to leave.
    if ((history.state as Record<string, unknown>)?.['skipRejoin']) {
      this.initLobby();
      return;
    }

    this.gameService
      .getActiveGameForPlayer(Number(player.id))
      .pipe(takeUntilDestroyed(this.destroyRef))
      .subscribe({
        next: (game) => {
          if (game) {
            void this.router.navigate(['/game', game.gameId]);
            return;
          }
          this.initLobby();
        },
        error: () => this.initLobby(),
      });
  }

  private initLobby(): void {
    this.loadData();
    this.refreshHandle = setInterval(() => this.refreshGames(), 5000);
    const joinCode = this.route.snapshot.queryParamMap.get('joinCode');
    if (joinCode) {
      this.joinCodeInput.set(joinCode.toUpperCase());
      this.showModal.set(true);
    }
  }

  ngOnDestroy(): void {
    if (this.refreshHandle) clearInterval(this.refreshHandle);
    clearTimeout(this.errorDismissHandle);
  }

  private refreshGames(): void {
    this.gameService
      .getAll('WAITING')
      .pipe(takeUntilDestroyed(this.destroyRef))
      .subscribe({ next: (g) => this.games.set(g), error: () => {} });
    this.gameService
      .getAll('ACTIVE')
      .pipe(takeUntilDestroyed(this.destroyRef))
      .subscribe({ next: (g) => this.activeGames.set(g), error: () => {} });
  }

  loadData(): void {
    this.loading.set(true);
    this.error.set('');
    const playerId = Number(this.session.currentPlayer()!.id);

    this.gameService
      .getAll('WAITING')
      .pipe(takeUntilDestroyed(this.destroyRef))
      .subscribe({
        next: (games) => this.games.set(games),
        error: () => {},
      });

    this.gameService
      .getAll('ACTIVE')
      .pipe(takeUntilDestroyed(this.destroyRef))
      .subscribe({
        next: (games) => this.activeGames.set(games),
        error: () => {},
      });

    this.gameService
      .getHistory(playerId)
      .pipe(takeUntilDestroyed(this.destroyRef))
      .subscribe({
        next: (history) => this.history.set(history),
        error: () => {},
      });

    this.deckService
      .getByPlayer(playerId)
      .pipe(takeUntilDestroyed(this.destroyRef))
      .subscribe({
        next: (decks) => {
          this.decks.set(decks);
          if (decks.length > 0 && !this.selectedDeckId()) {
            const validIds = decks.map((d) => Number(d.id));
            const stored = Number(localStorage.getItem('pokemon_tcg_active_deck_id'));
            const activeId = stored && validIds.includes(stored) ? stored : Number(decks[0].id);
            this.selectedDeckId.set(activeId);
          }
          this.loading.set(false);
        },
        error: () => {
          this.error.set('No se pudo cargar los mazos.');
          this.loading.set(false);
        },
      });
  }

  createRandomDeck(): void {
    const player = this.session.currentPlayer()!;
    const playerId = Number(player.id);
    this.creatingDeck.set(true);
    this.error.set('');
    this.deckService.createRandom({ name: `Mazo de ${player.username}`, playerId }).subscribe({
      next: (deck) => {
        this.decks.update((d) => [...d, deck]);
        this.selectedDeckId.set(Number(deck.id));
        this.creatingDeck.set(false);
      },
      error: (err) => {
        this.error.set(
          `Error al crear mazo (${err?.status ?? '?'}): ${err?.error?.message ?? 'intenta de nuevo'}`,
        );
        this.creatingDeck.set(false);
      },
    });
  }

  deleteDeck(deckId: number): void {
    this.deletingDeckId.set(deckId);
    this.deckService.delete(deckId).subscribe({
      next: () => {
        this.decks.update((d) => d.filter((deck) => Number(deck.id) !== deckId));
        if (this.selectedDeckId() === deckId) {
          const remaining = this.decks();
          this.selectedDeckId.set(remaining.length > 0 ? Number(remaining[0].id) : null);
        }
        this.deletingDeckId.set(null);
      },
      error: () => {
        this.error.set('No se pudo eliminar el mazo.');
        this.deletingDeckId.set(null);
      },
    });
  }

  openModal(): void {
    if (!this.selectedDeckId()) return;
    this.error.set('');
    this.showModal.set(true);
  }

  closeModal(): void {
    this.showModal.set(false);
    this.joinCodeInput.set('');
  }

  createPrivateRoom(): void {
    const player = this.session.currentPlayer()!;
    const deckId = this.selectedDeckId();
    if (!deckId) return;
    this.loading.set(true);
    this.showModal.set(false);
    this.gameService.create({ player1Id: Number(player.id), deckId1: deckId, isPrivate: true }).subscribe({
      next: (game) => {
        this.router.navigate(['/lobby/waiting', game.gameId], {
          queryParams: { mode: 'private', code: game.roomCode ?? '' },
        });
      },
      error: () => {
        this.error.set('No se pudo crear la sala privada.');
        this.loading.set(false);
      },
    });
  }

  startQuickMatch(): void {
    const player = this.session.currentPlayer()!;
    const deckId = this.selectedDeckId();
    if (!deckId) {
      this.error.set('Necesitás un mazo válido de 60 cartas seleccionado para buscar partida.');
      return;
    }
    this.loading.set(true);
    this.showModal.set(false);
    this.error.set('');
    this.gameService.quickMatch(Number(player.id), deckId).subscribe({
      next: (game) => {
        if (game.status === 'WAITING') {
          this.router.navigate(['/lobby/waiting', game.gameId], {
            queryParams: { mode: 'auto' },
          });
        } else {
          this.router.navigate(['/game', game.gameId]);
        }
      },
      error: (err) => {
        this.error.set(this.matchmakingErrorMessage(err));
        this.loading.set(false);
      },
    });
  }

  quickMatch(): void {
    const player = this.session.currentPlayer()!;
    const deckId = this.selectedDeckId();
    if (!deckId) {
      this.error.set('Necesitás un mazo válido de 60 cartas seleccionado para buscar partida.');
      return;
    }
    this.matchmaking.set(true);
    this.error.set('');
    this.gameService.quickMatch(Number(player.id), deckId)
      .pipe(takeUntilDestroyed(this.destroyRef))
      .subscribe({
        next: (state) => {
          // Si todavía no hay rival, vamos a la sala de espera (que poll-ea el
          // estado y entra a /game cuando el oponente se une). Solo navegamos
          // directo a la partida si ya quedó ACTIVE por emparejamiento.
          if (state.status === 'WAITING') {
            this.router.navigate(['/lobby/waiting', state.gameId], {
              queryParams: { mode: 'auto' },
            });
          } else {
            this.router.navigate(['/game', state.gameId]);
          }
        },
        error: (err) => {
          this.error.set(this.matchmakingErrorMessage(err));
          this.matchmaking.set(false);
        },
      });
  }

  /** Surfaces the backend reason (e.g. deck-not-playable 409) instead of a generic message. */
  private matchmakingErrorMessage(err: unknown): string {
    const backendMessage = (err as { error?: { message?: string } })?.error?.message;
    return backendMessage
      ? `No se pudo buscar partida: ${backendMessage}`
      : 'No se pudo buscar partida. Revisá que tu mazo tenga 60 cartas válidas y certificadas.';
  }

  joinByCode(): void {
    const code = this.joinCodeInput().trim().toUpperCase();
    const player = this.session.currentPlayer()!;
    const deckId = this.selectedDeckId();
    if (!code || !deckId) return;
    this.joiningByCode.set(true);
    this.gameService
      .joinByCode({ roomCode: code, player2Id: Number(player.id), deckId2: deckId })
      .subscribe({
        next: (game) => {
          this.showModal.set(false);
          this.router.navigate(['/game', game.gameId]);
        },
        error: (err) => {
          this.error.set(`Código inválido o sala no disponible (${err?.error?.message ?? ''})`);
          this.joiningByCode.set(false);
        },
      });
  }
  joinGame(gameId: string): void {
    const player = this.session.currentPlayer()!;
    const deckId = this.selectedDeckId();
    if (!deckId) {
      this.error.set('Necesitas un mazo para unirte.');
      return;
    }
    this.loading.set(true);
    this.gameService.join(gameId, { player2Id: Number(player.id), deckId2: deckId }).subscribe({
      next: (game) => this.router.navigate(['/game', game.gameId]),
      error: () => {
        this.error.set('No se pudo unir a la partida.');
        this.loading.set(false);
      },
    });
  }

  abandonGame(gameId: string): void {
    const player = this.session.currentPlayer()!;
    this.abandoningGameId.set(gameId);
    this.gameService.abandon(gameId, Number(player.id)).subscribe({
      next: () => {
        this.activeGames.update((g) => g.filter((x) => x.gameId !== gameId));
        this.games.update((g) => g.filter((x) => x.gameId !== gameId));
        this.abandoningGameId.set(null);
      },
      error: () => {
        this.error.set('No se pudo abandonar la partida.');
        this.abandoningGameId.set(null);
      },
    });
  }

  logout(): void {
    this.session.logout().subscribe({
      next: () => this.router.navigate(['/auth/login']),
    });
  }

  waitingTime(createdAt: string): string {
    const diff = Math.floor((Date.now() - new Date(createdAt).getTime()) / 1000);
    if (diff < 60) return `${diff}s`;
    return `${Math.floor(diff / 60)}min`;
  }

  readonly Number = Number;
}
