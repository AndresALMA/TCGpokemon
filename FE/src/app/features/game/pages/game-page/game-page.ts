import {
  ChangeDetectionStrategy,
  Component,
  DestroyRef,
  computed,
  effect,
  inject,
  signal,
  OnInit,
  OnDestroy,
} from '@angular/core';
import { takeUntilDestroyed, toObservable } from '@angular/core/rxjs-interop';
import { filter, pairwise } from 'rxjs';
import { ActivatedRoute, Router } from '@angular/router';
import { JsonPipe } from '@angular/common';
import { Title } from '@angular/platform-browser';
import { ActionLogService } from '../../../../core/services/action-log.service';
import { BackendCard, CardService } from '../../../../core/services/card.service';
import { GameService } from '../../../../core/services/game.service';
import { PetService } from '../../../../core/services/pet.service';
import { PetDisplayPreferenceService } from '../../../../core/services/pet-display-preference.service';
import { SessionService } from '../../../../core/services/session.service';
import { ToastService, ToastType } from '../../../../core/services/toast.service';
import { WebSocketService } from '../../../../core/services/websocket.service';
import { BoosterShopService } from '../../../../core/services/booster-shop.service';
import { PtcglBoardComponent } from '../../components/ptcgl-board/ptcgl-board';
import { ChatComponent } from '../../components/chat';
import { TurnBannerComponent } from '../../components/turn-banner';
import {
  isSetupDecisionType,
  SetupWizardComponent,
} from '../../components/setup-wizard/setup-wizard';

import { ActionLogComponent } from '../../components/action-log';
import { DecisionModalComponent } from '../../components/decision-modal';
import {
  Attack,
  Card,
  GameAction,
  GameEvent,
  GameStateView,
  PlayerView,
  PokemonCard,
  PokemonInPlayView,
} from '../../../../shared/models/game.model';
import { interval } from 'rxjs';
import { canAfford, selectEnergyIndicesForCost, unmetCostUnits } from '../../utils/energy-cost';
import { CardTiltDirective } from '../../../../shared/directives/card-tilt.directive';
import { PetAnimationState } from '../../../../shared/components/pet-viewer/pet-viewer';

@Component({
  selector: 'app-game-page',
  standalone: true,
  changeDetection: ChangeDetectionStrategy.OnPush,
  imports: [
    JsonPipe,
    PtcglBoardComponent,
    ChatComponent,
    TurnBannerComponent,
    SetupWizardComponent,
    ActionLogComponent,
    DecisionModalComponent,
    CardTiltDirective,
  ],
  templateUrl: './game-page.html',
  styleUrls: ['./game-page.css'],
})
export class GamePage implements OnInit, OnDestroy {
  private gameService = inject(GameService);
  private cardService = inject(CardService);
  private petService = inject(PetService);
  private petDisplayPreference = inject(PetDisplayPreferenceService);
  readonly actionLog = inject(ActionLogService);
  private titleService = inject(Title);
  readonly toast = inject(ToastService);
  readonly session = inject(SessionService);
  readonly ws = inject(WebSocketService);
  private shopService = inject(BoosterShopService);
  private route = inject(ActivatedRoute);
  private router = inject(Router);
  private destroyRef = inject(DestroyRef);

  private rewardAwarded = false;

  gameId = signal('');
  state = signal<GameStateView | null>(null);
  loading = signal(true);
  error = signal('');
  showRawState = signal(false);
  selectedPreviewCard = signal<Card | null>(null);

  // UI chrome: debug menu (reload/JSON) collapsed by default; log+chat feed collapsed by default
  readonly debugMenuOpen = signal(false);
  readonly feedOpen = signal(false);

  // Unread opponent chat messages while the Log/Chat panel is closed — drives the toggle badge.
  readonly unreadChat = signal(0);

  // Opponent pet emote, set from WebSocket so the rival's pet plays the same emote in sync.
  readonly opponentEmote = signal<PetAnimationState>('idle');
  private opponentEmoteResetTimer: ReturnType<typeof setTimeout> | null = null;

  // interaction state
  selectedHandIndex = signal<number | null>(null);
  selectedAction = signal<
    'PLAY' | 'ENERGY' | 'ATTACK' | 'EVOLVE' | 'ABILITY' | 'TOOL_TARGET' | null
  >(null);
  actionMessage = signal('');
  selectedCardId = computed(() => {
    const index = this.selectedHandIndex();
    return index === null ? null : (this.myView()?.hand?.[index]?.id ?? null);
  });

  // retreat state
  retreatPendingBenchIndex = signal<number | null>(null);

  // ability source state
  abilitySourceBenchIndex = signal<number | null>(null);

  // highlighted targets
  highlightedTargets = signal<Set<string>>(new Set());

  // concede / surrender modal
  readonly confirmingConcede = signal(false);

  // action debounce — prevents double-submission
  readonly pendingAction = signal(false);

  // game over context (reason arrives via GAME_FINISHED event)
  gameOverReason = signal<string | null>(null);
  didIWin = computed(() => {
    const winnerId = this.state()?.winnerId;
    return winnerId != null && winnerId === String(this.session.currentPlayer()?.id);
  });
  winnerName = computed(() => {
    const s = this.state();
    if (!s?.winnerId) return null;
    if (s.player1?.playerId === s.winnerId) return s.player1.playerName;
    if (s.player2?.playerId === s.winnerId) return s.player2.playerName;
    return `Jugador #${s.winnerId}`;
  });
  gameOverReasonLabel = computed(() => {
    const reason = this.gameOverReason()?.toLowerCase();
    switch (reason) {
      case 'knockout':
        return 'Definido por knockout: premios completados o rival sin Pokémon en juego.';
      case 'empty_deck':
        return 'Definido por mazo agotado: no quedaban cartas para robar.';
      case 'concede':
        return 'La partida terminó por rendición.';
      default:
        return null;
    }
  });

  // pets
  private ownPetPathRaw = signal<string | null>(null);
  private opponentPetPathRaw = signal<string | null>(null);
  ownPetPath = computed(() => (this.petDisplayPreference.enabled() ? this.ownPetPathRaw() : null));
  opponentPetPath = computed(() =>
    this.petDisplayPreference.enabled() ? this.opponentPetPathRaw() : null,
  );
  petAnimating = signal(false);

  // pending decision (G7 deck-search) — setup/promotion decisions are handled by the setup wizard
  myPendingDecision = computed(() => {
    const pd = this.state()?.pendingDecision;
    if (!pd || isSetupDecisionType(pd.type)) return null;
    const me = this.session.currentPlayer();
    return pd.playerId === String(me?.id) ? pd : null;
  });

  // setup wizard decision (coin flip, initial active/bench, mulligan draws, active promotion)
  setupDecision = computed(() => {
    const pd = this.state()?.pendingDecision;
    return pd && isSetupDecisionType(pd.type) ? pd : null;
  });

  /** Card details for pending-decision options, resolved lazily by id. */
  decisionCards = signal<ReadonlyMap<string, BackendCard>>(new Map());

  // ── Setup phase signals ───────────────────────────────────

  /** Maps option card IDs → Card objects from the player's hand (for screens 2 & 3). */
  readonly setupCards = computed(() => {
    const pd = this.myPendingDecision();
    const hand = this.myView()?.hand ?? [];
    if (!pd?.options) return new Map<string, Card>();
    const map = new Map<string, Card>();
    for (const id of pd.options) {
      const card = hand.find((c) => c.id === id);
      if (card) map.set(id, card);
    }
    return map;
  });

  /** Parsed draw options for the mulligan screen. */
  readonly mulliganDrawOptions = computed(() => {
    const pd = this.myPendingDecision();
    if (pd?.type !== 'CHOOSE_MULLIGAN_DRAWS') return [];
    return (pd.options ?? []).map((opt) => ({
      label: opt === 'DRAW_0' ? '0' : opt.replace('DRAW_', ''),
      value: opt,
    }));
  });

  /** Bench Pokémon paired with their option IDs for the post-KO promotion screen. */
  readonly promotionOptions = computed(() => {
    const bench = this.myView()?.bench ?? [];
    const pd = this.myPendingDecision();
    if (!pd || pd.type !== 'CHOOSE_ACTIVE_PROMOTION') return [];
    return (pd.options ?? [])
      .filter((opt) => opt.startsWith('BENCH_'))
      .map((opt) => {
        const idx = parseInt(opt.substring('BENCH_'.length), 10);
        return { optionId: opt, pokemon: bench[idx] ?? null };
      })
      .filter(
        (entry): entry is { optionId: string; pokemon: PokemonInPlayView } =>
          entry.pokemon !== null,
      );
  });

  /** True when the player's bench has reached the 5-slot cap. */
  readonly benchIsFull = computed(() => (this.myView()?.bench?.length ?? 0) >= 5);

  /** Flips true for 1.8 s while the bench auto-close animation plays. */
  readonly benchAutoClosePending = signal(false);

  // Coin flip animation signals
  readonly coinFlipAnimating = signal(false);
  readonly coinFlipDone = signal(false);

  readonly opponentIsChoosingFirst = computed(() => {
    const pd = this.state()?.pendingDecision;
    const me = this.session.currentPlayer();
    return pd?.type === 'CHOOSE_FIRST_PLAYER' && pd.playerId !== String(me?.id);
  });

  readonly meIsChoosingFirst = computed(() => {
    const pd = this.state()?.pendingDecision;
    const me = this.session.currentPlayer();
    return pd?.type === 'CHOOSE_FIRST_PLAYER' && pd.playerId === String(me?.id);
  });

  private opponentPetLoaded = false;
  private concedeSent = false;
  private boundConcedeOnClose: (() => void) | null = null;

  constructor() {
    effect(() => this.loadDecisionCards(this.myPendingDecision()?.options ?? null));

    // Bench auto-close: when bench is full during setup, show badge then send DONE
    effect(() => {
      const pd = this.myPendingDecision();
      if (pd?.type === 'CHOOSE_INITIAL_BENCH' && this.benchIsFull()) {
        this.benchAutoClosePending.set(true);
        setTimeout(() => {
          this.benchAutoClosePending.set(false);
          this.resolveSelection('DONE');
        }, 1800);
      }
    });

    // Coin flip animation: play once when CHOOSE_FIRST_PLAYER arrives (winner or loser)
    effect(() => {
      const isChoosingPhase = this.meIsChoosingFirst() || this.opponentIsChoosingFirst();
      if (isChoosingPhase && !this.coinFlipDone()) {
        this.coinFlipAnimating.set(true);
        this.coinFlipDone.set(true);
        setTimeout(() => this.coinFlipAnimating.set(false), 1600);
      }
      if (!isChoosingPhase) {
        this.coinFlipDone.set(false);
      }
    });
    toObservable(this.ws.state)
      .pipe(filter(Boolean), takeUntilDestroyed(this.destroyRef))
      .subscribe((state) => {
        this.state.set(state);
        this.loading.set(false);
        this.updateTitle(state);
        this.maybeLoadOpponentPet(state);

        // Award credits only to the winner
        if (state.gameOver && !this.rewardAwarded) {
          this.rewardAwarded = true;
          if (this.didIWin()) {
            this.shopService.earnCredits(200);
          }
        }
      });
    toObservable(this.ws.connectionState)
      .pipe(
        filter((state) => state === 'DISCONNECTED'),
        takeUntilDestroyed(this.destroyRef),
      )
      .subscribe(() => {
        if (this.state()?.status === 'ACTIVE' && !this.state()?.gameOver) {
          this.toast.push(
            'Conexión en tiempo real no disponible. Usando actualización manual.',
            'warning',
            6000,
          );
        }
      });
    toObservable(this.ws.connectionState)
      .pipe(
        pairwise(),
        filter(([prev, curr]) => prev === 'RECONNECTING' && curr === 'CONNECTED'),
        takeUntilDestroyed(this.destroyRef),
      )
      .subscribe(() => {
        this.actionLog.catchUp(this.gameId());
      });
  }

  private maybeLoadOpponentPet(state: GameStateView): void {
    if (this.opponentPetLoaded) return;
    const opponent = this.opponentView();
    if (!opponent) return;
    const opponentId = Number(opponent.playerId);
    if (!isNaN(opponentId)) {
      this.opponentPetLoaded = true;
      this.loadOpponentPet(opponentId);
    }
  }

  private triggerPetAttack(): void {
    this.petAnimating.set(true);
    setTimeout(() => this.petAnimating.set(false), 400);
  }

  ngOnInit(): void {
    const id = this.route.snapshot.paramMap.get('id');
    if (!id || !this.session.currentPlayer()) {
      this.router.navigate(['/auth/login']);
      return;
    }
    this.gameId.set(id);
    this.actionLog.clear();
    this.connectRealtime(id);
    this.titleService.setTitle('Partida - Pokemon TCG');
    this.loadState();
    this.loadOwnPet();
    interval(4000)
      .pipe(takeUntilDestroyed(this.destroyRef))
      .subscribe(() => {
        if (
          this.ws.connectionState() !== 'CONNECTED' &&
          this.state()?.status === 'ACTIVE' &&
          !this.state()?.gameOver
        ) {
          this.loadState();
        }
      });

    this.boundConcedeOnClose = () => {
      const s = this.state();
      if (!s || s.status !== 'ACTIVE' || s.gameOver || this.concedeSent) return;
      this.concedeSent = true;
      const gameId = this.gameId();
      const playerId = this.session.currentPlayer()?.id;
      if (!gameId || playerId == null) return;
      fetch(`/api/games/${gameId}?playerId=${playerId}`, {
        method: 'DELETE',
        keepalive: true,
      });
    };
    window.addEventListener('pagehide', this.boundConcedeOnClose);
  }

  ngOnDestroy(): void {
    this.ws.disconnect();
    if (this.boundConcedeOnClose) {
      window.removeEventListener('pagehide', this.boundConcedeOnClose);
    }
  }

  private loadOwnPet(): void {
    const playerId = this.session.currentPlayer()!.id;
    this.petService
      .getActivePet(playerId)
      .pipe(takeUntilDestroyed(this.destroyRef))
      .subscribe({
        next: (pet) => this.ownPetPathRaw.set(pet?.glbAssetPath ?? null),
        error: () => {},
      });
  }

  private loadOpponentPet(opponentId: number): void {
    this.petService
      .getActivePet(opponentId)
      .pipe(takeUntilDestroyed(this.destroyRef))
      .subscribe({
        next: (pet) => this.opponentPetPathRaw.set(pet?.glbAssetPath ?? null),
        error: () => {},
      });
  }

  private connectRealtime(gameId: string): void {
    this.ws.events$.pipe(takeUntilDestroyed(this.destroyRef)).subscribe((event) => {
      this.actionLog.addEvent(event);

      if (event.type === 'TURN_ENDED') {
        const myId = String(this.session.currentPlayer()?.id);
        if (event.nextPlayerId === myId) {
          this.toast.push('¡Es tu turno!', 'info', 4000);
        } else {
          this.toast.push('Es turno del rival', 'neutral', 3000);
        }
      } else {
        const myId = String(this.session.currentPlayer()?.id);
        const msg = this.actionLog.personalizedMessageForEvent(event, myId);
        if (msg !== null) {
          this.toast.push(msg, this.eventToastType(event), 3000);
        }
      }

      if (
        event.type === 'ATTACKED' &&
        event.playerId === String(this.session.currentPlayer()?.id)
      ) {
        this.triggerPetAttack();
      }
      if (event.type === 'GAME_FINISHED') {
        this.gameOverReason.set(event.reason);
      }
    });
    this.ws.errors$.pipe(takeUntilDestroyed(this.destroyRef)).subscribe((message) => {
      this.error.set(message);
      this.toast.push(message, 'error', 5000);
    });
    this.ws.emotes$.pipe(takeUntilDestroyed(this.destroyRef)).subscribe((emote) => {
      // Only react to the opponent's emote (our own already played locally).
      if (emote.playerId === String(this.session.currentPlayer()?.id)) return;
      this.opponentEmote.set(emote.emote as PetAnimationState);
      if (this.opponentEmoteResetTimer) clearTimeout(this.opponentEmoteResetTimer);
      this.opponentEmoteResetTimer = setTimeout(() => this.opponentEmote.set('idle'), 3500);
    });
    this.ws.chat$.pipe(takeUntilDestroyed(this.destroyRef)).subscribe((msg) => {
      // Notify only for the opponent's messages, and only while the panel is closed.
      const myId = String(this.session.currentPlayer()?.id);
      if (msg.playerId !== myId && !this.feedOpen()) {
        this.unreadChat.update((count) => count + 1);
      }
    });
    const playerId = String(this.session.currentPlayer()!.id);
    this.ws.connect(gameId, playerId);
  }

  /** Toggles the Log/Chat panel; opening it clears the unread-message badge. */
  toggleFeed(): void {
    const opening = !this.feedOpen();
    this.feedOpen.set(opening);
    if (opening) {
      this.unreadChat.set(0);
    }
  }

  /** Broadcasts the player's pet emote so the opponent sees it (board plays it locally). */
  sendPetEmote(state: PetAnimationState): void {
    this.ws.sendEmote(this.gameId(), state);
  }

  loadState(): void {
    const playerId = this.session.currentPlayer()!.id;
    this.gameService
      .getState(this.gameId(), playerId)
      .pipe(takeUntilDestroyed(this.destroyRef))
      .subscribe({
        next: (state) => {
          if (!this.state() || this.ws.connectionState() !== 'CONNECTED') {
            this.state.set(state);
          }
          this.loading.set(false);
          this.updateTitle(state);
        },
        error: () => {
          this.error.set('No se pudo cargar el estado del juego.');
          this.loading.set(false);
        },
      });
  }

  isMyTurn(): boolean {
    const player = this.session.currentPlayer();
    return this.state()?.currentPlayerId === String(player?.id);
  }

  readonly myView = computed((): PlayerView | null => {
    const player = this.session.currentPlayer();
    const s = this.state();
    if (!s || !player) return null;
    if (!s.player1 || !s.player2) return null;
    return s.player1.playerId === String(player.id) ? s.player1 : s.player2;
  });

  readonly opponentView = computed((): PlayerView | null => {
    const player = this.session.currentPlayer();
    const s = this.state();
    if (!s || !player) return null;
    if (!s.player1 || !s.player2) return null;
    return s.player1.playerId === String(player.id) ? s.player2 : s.player1;
  });

  // ── Hand interaction ──────────────────────────────────────

  selectHandCard(index: number): void {
    if (!this.isMyTurn()) return;
    if (this.selectedHandIndex() === index) {
      this.selectedHandIndex.set(null);
      this.selectedAction.set(null);
      this.actionMessage.set('');
      return;
    }
    this.selectedHandIndex.set(index);
    const hand = this.myView()?.hand ?? [];
    const card = hand[index];
    if (!card) return;
    if (card.supertype === 'Pokémon') {
      const isEvolution =
        card.supertype === 'Pokémon' &&
        (card.subtypes?.includes('Stage 1') || card.subtypes?.includes('Stage 2'));
      if (isEvolution) {
        const evoTargets = this.evolutionTargets(card as PokemonCard);
        this.selectedAction.set('EVOLVE');
        this.highlightedTargets.set(evoTargets);
        if (evoTargets.size === 0) {
          const me = this.myView();
          if (me?.firstPlayer && !me.turnFlags?.hasPlayedFirstTurn) {
            this.actionMessage.set('No podés evolucionar en tu primer turno.');
          } else {
            this.actionMessage.set(
              `${card.name} no puede evolucionar ahora — el Pokémon base entró en juego este turno.`,
            );
          }
        } else {
          this.actionMessage.set(`Seleccioná el Pokémon a evolucionar con ${card.name}.`);
        }
      } else {
        this.selectedAction.set('PLAY');
        this.actionMessage.set(`Seleccioná dónde poner a ${card.name}: activo vacío o banca.`);
        this.highlightedTargets.set(this.playTargets());
      }
    } else if (card.supertype === 'Energy') {
      this.selectedAction.set('ENERGY');
      this.actionMessage.set(`Seleccioná el Pokémon al que adjuntar ${card.name}.`);
      this.highlightedTargets.set(this.energyTargets());
    } else {
      const me = this.myView();
      if (
        me?.firstPlayer &&
        !me.turnFlags?.hasPlayedFirstTurn &&
        card.supertype === 'Trainer' &&
        card.subtypes?.includes('Supporter')
      ) {
        this.actionMessage.set('No podés jugar Supporter en tu primer turno.');
        return;
      }
      if (this.isTool(card)) {
        this.selectedAction.set('TOOL_TARGET');
        this.actionMessage.set(`Seleccioná el Pokémon al que adjuntar ${card.name}.`);
        this.highlightedTargets.set(this.toolTargets());
      } else {
        this.playTrainer(index);
      }
    }
  }

  // ── Valid target computation (keys match player-field slots) ──

  private energyTargets(): Set<string> {
    const me = this.myView();
    const targets = new Set<string>();
    if (me?.active) targets.add('active');
    me?.bench.forEach((_, i) => targets.add(String(i)));
    return targets;
  }

  private evolutionTargets(card: PokemonCard): Set<string> {
    const me = this.myView();
    const targets = new Set<string>();
    if (!me) return targets;
    // Rule: no evolution on the first player's opening turn
    if (me.firstPlayer && !me.turnFlags?.hasPlayedFirstTurn) return targets;
    // Rule: cannot evolve a Pokémon that entered play this turn
    if (me.active && me.active.card.name === card.evolvesFrom && me.active.turnsInPlay > 0) {
      targets.add('active');
    }
    me.bench.forEach((p, i) => {
      if (p.card.name === card.evolvesFrom && p.turnsInPlay > 0) targets.add(String(i));
    });
    return targets;
  }

  private playTargets(): Set<string> {
    const me = this.myView();
    const targets = new Set<string>();
    if (!me?.active) targets.add('active');
    const benchSize = me?.bench.length ?? 0;
    for (let i = benchSize; i < 5; i++) targets.add(String(i));
    return targets;
  }

  playToBench(): void {
    const idx = this.selectedHandIndex();
    const playerId = String(this.session.currentPlayer()!.id);
    if (idx === null) return;
    this.sendAction({ type: 'PLAY_BASIC', playerId, handIndex: idx });
    this.clearSelection();
  }

  playToActive(): void {
    const idx = this.selectedHandIndex();
    const playerId = String(this.session.currentPlayer()!.id);
    if (idx === null) return;
    const me = this.myView();
    if (me?.active) {
      this.actionMessage.set('Ya tenés un Pokémon activo. Usá la banca.');
      return;
    }
    this.sendAction({ type: 'PLAY_BASIC', playerId, handIndex: idx });
    this.clearSelection();
  }

  attachEnergyToActive(): void {
    const idx = this.selectedHandIndex();
    const playerId = String(this.session.currentPlayer()!.id);
    if (idx === null) return;
    this.sendAction({ type: 'ATTACH_ENERGY', playerId, handIndex: idx, targetBenchIndex: -1 });
    this.clearSelection();
  }

  attachEnergyToBench(benchIdx: number): void {
    const idx = this.selectedHandIndex();
    const playerId = String(this.session.currentPlayer()!.id);
    if (idx === null) return;
    this.sendAction({
      type: 'ATTACH_ENERGY',
      playerId,
      handIndex: idx,
      targetBenchIndex: benchIdx,
    });
    this.clearSelection();
  }

  private playTrainer(handIndex: number): void {
    const playerId = String(this.session.currentPlayer()!.id);
    this.sendAction({ type: 'PLAY_TRAINER', playerId, handIndex });
    this.clearSelection();
  }

  private isTool(card: Card): boolean {
    return card.subtypes?.some((s) => s === 'Pokémon Tool' || s === 'Pokemon Tool') ?? false;
  }

  private toolTargets(): Set<string> {
    const me = this.myView();
    const targets = new Set<string>();
    if (me?.active) targets.add('active');
    me?.bench.forEach((_, i) => targets.add(String(i)));
    return targets;
  }

  confirmToolPlay(targetBenchIndex: number): void {
    const idx = this.selectedHandIndex();
    const playerId = String(this.session.currentPlayer()!.id);
    if (idx === null) return;
    this.sendAction({ type: 'PLAY_TRAINER', playerId, handIndex: idx, targetBenchIndex });
    this.clearSelection();
  }

  // ── Attacks ──────────────────────────────────────────────

  attack(attackIndex: number): void {
    const playerId = String(this.session.currentPlayer()!.id);
    this.sendAction({ type: 'ATTACK', playerId, attackIndex });
  }

  endTurn(): void {
    const playerId = String(this.session.currentPlayer()!.id);
    this.sendAction({ type: 'END_TURN', playerId });
  }

  // ── Evolve ────────────────────────────────────────────────

  evolve(handIndex: number, targetBenchIndex: number): void {
    const playerId = String(this.session.currentPlayer()!.id);
    this.sendAction({ type: 'EVOLVE', playerId, handIndex, targetBenchIndex });
    this.clearSelection();
  }

  // ── Retreat ───────────────────────────────────────────────

  selectRetreatTarget(benchIndex: number): void {
    this.retreatPendingBenchIndex.set(benchIndex);
    this.actionMessage.set(`Confirmar retiro: mover a banca #${benchIndex + 1}`);
  }

  confirmRetreat(): void {
    const playerId = String(this.session.currentPlayer()!.id);
    const targetBenchIndex = this.retreatPendingBenchIndex();
    if (targetBenchIndex === null) return;
    const me = this.myView();
    const energyIndicesToDiscard = selectEnergyIndicesForCost(
      me?.active?.attachedEnergies,
      this.effectiveRetreatCost(),
    );
    if (energyIndicesToDiscard === null) {
      this.actionMessage.set('Energía insuficiente para pagar el costo de retirada.');
      return;
    }
    this.sendAction({ type: 'RETREAT', playerId, targetBenchIndex, energyIndicesToDiscard });
    this.retreatPendingBenchIndex.set(null);
    this.clearSelection();
  }

  // Mirrors BE RuleValidator.effectiveRetreatCost: Fairy Garden (xy1-117)
  // grants free retreat when the active has any Fairy Energy attached.
  private effectiveRetreatCost(): string[] {
    const active = this.myView()?.active;
    if (!active) return [];
    const fairyGarden = this.state()?.stadium?.id === 'xy1-117';
    const hasFairy = active.attachedEnergies?.some((e) => e.name?.includes('Fairy')) ?? false;
    if (fairyGarden && hasFairy) return [];
    return active.card.retreatCost ?? [];
  }

  // Plan §4.3: retreat blocked while ASLEEP or PARALYZED (BE RuleValidator.canRetreat).
  retreatBlockReason(): string | null {
    const me = this.myView();
    if (!this.isMyTurn() || this.state()?.turnPhase !== 'MAIN') return null;
    if (!me?.active || me.bench.length === 0) return null;
    if (me.turnFlags.retreatUsedThisTurn) return 'Ya retiraste este turno.';
    const condition = me.active.statusConditions?.exclusiveCondition;
    if (condition === 'ASLEEP') return 'No podés retirar: tu activo está Dormido.';
    if (condition === 'PARALYZED') return 'No podés retirar: tu activo está Paralizado.';
    if (
      selectEnergyIndicesForCost(me.active.attachedEnergies, this.effectiveRetreatCost()) === null
    ) {
      return 'Energía insuficiente para el costo de retirada.';
    }
    return null;
  }

  cancelRetreat(): void {
    this.retreatPendingBenchIndex.set(null);
    this.clearSelection();
  }

  // ── Use Ability ───────────────────────────────────────────

  useAbility(sourceBenchIndex: number, abilityName: string, targetBenchIndex?: number): void {
    const playerId = String(this.session.currentPlayer()!.id);
    this.sendAction({
      type: 'USE_ABILITY',
      playerId,
      sourceBenchIndex,
      abilityName,
      targetBenchIndex,
    });
    this.abilitySourceBenchIndex.set(null);
    this.clearSelection();
  }

  // ── Pending decision (G7 deck-search) ────────────────────

  resolveSelection(cardId: string): void {
    const playerId = String(this.session.currentPlayer()!.id);
    this.sendAction({ type: 'RESOLVE_SELECTION', playerId, selectedCardId: cardId });
  }

  resolveMultiSelection(ids: string[]): void {
    const playerId = String(this.session.currentPlayer()!.id);
    this.sendAction({ type: 'RESOLVE_SELECTION', playerId, selectedIds: ids });
  }

  private loadDecisionCards(options: string[] | null): void {
    if (!options?.length) return;
    for (const id of new Set(options)) {
      if (this.decisionCards().has(id)) continue;
      this.cardService
        .getById(id)
        .pipe(takeUntilDestroyed(this.destroyRef))
        .subscribe({
          next: (card) => this.decisionCards.update((m) => new Map(m).set(id, card)),
          error: () => {},
        });
    }
  }

  // ── Core action sender ────────────────────────────────────

  private sendAction(action: GameAction): void {
    if (this.pendingAction()) return;
    this.pendingAction.set(true);
    setTimeout(() => this.pendingAction.set(false), 8000);
    this.error.set('');
    this.gameService
      .executeAction(this.gameId(), action)
      .pipe(takeUntilDestroyed(this.destroyRef))
      .subscribe({
        next: (state) => {
          this.pendingAction.set(false);
          this.state.set(state);
          this.clearSelection();
          this.updateTitle(state);
        },
        error: (err) => {
          this.pendingAction.set(false);
          this.error.set(err?.error?.message ?? 'Acción inválida o no es tu turno.');
        },
      });
  }

  clearSelection(): void {
    this.selectedHandIndex.set(null);
    this.selectedAction.set(null);
    this.actionMessage.set('');
    this.retreatPendingBenchIndex.set(null);
    this.abilitySourceBenchIndex.set(null);
    this.highlightedTargets.set(new Set());
  }

  concede(): void {
    const playerId = this.session.currentPlayer()!.id;
    this.gameService
      .abandon(this.gameId(), playerId)
      .pipe(takeUntilDestroyed(this.destroyRef))
      .subscribe({
        next: () => {
          this.confirmingConcede.set(false);
          void this.router.navigate(['/lobby'], { state: { skipRejoin: true } });
        },
        error: () => {
          this.confirmingConcede.set(false);
          this.toast.push('No se pudo confirmar la rendición, volviendo al lobby.', 'error', 3000);
          void this.router.navigate(['/lobby'], { state: { skipRejoin: true } });
        },
      });
  }

  goToLobby(): void {
    void this.router.navigate(['/lobby'], { state: { skipRejoin: true } });
  }

  goToDeckBuilder(): void {
    this.router.navigate(['/deck-builder']);
  }

  selectHandCardById(cardId: string): void {
    const index = this.myView()?.hand?.findIndex((card) => card.id === cardId) ?? -1;
    if (index >= 0) {
      this.selectHandCard(index);
    }
  }

  selectOwnActive(): void {
    if (this.selectedAction() === 'TOOL_TARGET') {
      this.confirmToolPlay(-1);
      return;
    }
    if (this.canAttachSelected()) {
      this.attachEnergyToActive();
      return;
    }
    if (this.selectedAction() === 'EVOLVE') {
      const idx = this.selectedHandIndex();
      if (idx !== null) this.evolve(idx, -1);
      return;
    }
    if (this.retreatPendingBenchIndex() !== null) return;
    if (this.canPlaySelected() && !this.myView()?.active) {
      this.playToActive();
      return;
    }
    const active = this.myView()?.active;
    if (active) {
      this.openCardPreview(active.card);
    }
  }

  selectOwnBench(index: number): void {
    const benchSize = this.myView()?.bench.length ?? 0;
    if (this.selectedAction() === 'TOOL_TARGET' && index < benchSize) {
      this.confirmToolPlay(index);
      return;
    }
    if (this.canAttachSelected() && index < benchSize) {
      this.attachEnergyToBench(index);
      return;
    }
    if (this.selectedAction() === 'EVOLVE' && index < benchSize) {
      const idx = this.selectedHandIndex();
      if (idx !== null) this.evolve(idx, index);
      return;
    }
    if (
      this.retreatPendingBenchIndex() === null &&
      this.selectedHandIndex() === null &&
      this.isMyTurn() &&
      this.state()?.turnPhase === 'MAIN' &&
      this.myView()?.active &&
      index < benchSize &&
      this.selectedAction() === null
    ) {
      this.selectRetreatTarget(index);
      return;
    }
    if (this.canPlaySelected() && index >= benchSize) {
      this.playToBench();
      return;
    }
    if (index < benchSize) {
      const benchPokemon = this.myView()?.bench[index];
      if (benchPokemon) {
        this.openCardPreview(benchPokemon.card);
      }
    }
  }

  dropCardOnActive(cardId: string): void {
    this.playDroppedCard(cardId, 'active');
  }

  dropCardOnBench(drop: { cardId: string; index: number }): void {
    this.playDroppedCard(drop.cardId, 'bench', drop.index);
  }

  private playDroppedCard(cardId: string, target: 'active' | 'bench', benchIndex?: number): void {
    if (!this.isMyTurn()) return;

    const handIndex = this.handIndexForCard(cardId);
    const card = handIndex === null ? null : this.myView()?.hand?.[handIndex];
    if (handIndex === null || !card) return;

    const playerId = String(this.session.currentPlayer()!.id);
    const benchSize = this.myView()?.bench.length ?? 0;

    if (card.supertype === 'Energy') {
      if (target === 'active') {
        this.sendAction({ type: 'ATTACH_ENERGY', playerId, handIndex, targetBenchIndex: -1 });
      } else if (benchIndex !== undefined && benchIndex < benchSize) {
        this.sendAction({
          type: 'ATTACH_ENERGY',
          playerId,
          handIndex,
          targetBenchIndex: benchIndex,
        });
      }
      return;
    }

    if (card.supertype === 'Pokémon') {
      if (target === 'active' && !this.myView()?.active) {
        this.sendAction({ type: 'PLAY_BASIC', playerId, handIndex });
      } else if (target === 'bench' && benchIndex !== undefined && benchIndex >= benchSize) {
        this.sendAction({ type: 'PLAY_BASIC', playerId, handIndex });
      } else {
        this.actionMessage.set('Arrastra Pokemon a un espacio vacio.');
      }
      return;
    }

    this.actionMessage.set('Las cartas de entrenador se juegan con click.');
  }

  private handIndexForCard(cardId: string): number | null {
    const index = this.myView()?.hand?.findIndex((card) => card.id === cardId) ?? -1;
    return index >= 0 ? index : null;
  }

  private updateTitle(state: GameStateView): void {
    this.titleService.setTitle(
      state.gameOver
        ? 'Juego terminado - Pokemon TCG'
        : state.status === 'ACTIVE'
          ? `Turno ${state.turn} - Pokemon TCG`
          : 'Esperando rival - Pokemon TCG',
    );
  }

  private eventToastType(event: GameEvent): ToastType {
    if (event.type === 'GAME_FINISHED') return 'success';
    if (event.type === 'KNOCKOUT' || event.type === 'PRIZE_TAKEN') return 'warning';
    return 'info';
  }

  // ── Helpers for template ──────────────────────────────────

  canPlaySelected(): boolean {
    return this.selectedAction() === 'PLAY';
  }

  canAttachSelected(): boolean {
    return this.selectedAction() === 'ENERGY';
  }

  canEvolveSelected(): boolean {
    return this.selectedAction() === 'EVOLVE';
  }

  canRetreat(): boolean {
    const me = this.myView();
    return (
      this.isMyTurn() &&
      this.state()?.turnPhase === 'MAIN' &&
      !!me?.active &&
      me.bench.length > 0 &&
      this.retreatBlockReason() === null
    );
  }

  pokemonHasAbility(benchIndex: number): boolean {
    const me = this.myView();
    const pokemon = benchIndex < 0 ? me?.active : me?.bench[benchIndex];
    if (!pokemon) return false;
    return pokemon.card.abilities?.length > 0;
  }

  attacksOf(view: PlayerView | null): Attack[] {
    return view?.active?.card.attacks ?? [];
  }

  // Mirrors BE RuleValidator.canAttack: phase MAIN/ATTACK, first-player
  // first-turn restriction, and energy cost via EnergyCostMatcher.
  canUseAttack(attackIndex: number): boolean {
    return this.attackBlockReason(attackIndex) === null;
  }

  attackBlockReason(attackIndex: number): string | null {
    if (!this.isMyTurn()) return 'No es tu turno.';
    const phase = this.state()?.turnPhase;
    if (phase !== 'MAIN' && phase !== 'ATTACK') return 'Solo se ataca en fase MAIN o ATTACK.';
    const me = this.myView();
    if (me?.firstPlayer && !me.turnFlags.hasPlayedFirstTurn) {
      return 'El primer jugador no puede atacar en su primer turno.';
    }
    const active = me?.active;
    const attack = active?.card.attacks?.[attackIndex];
    if (!active || !attack) return 'Sin Pokémon activo o ataque inválido.';
    const cond = active.statusConditions?.exclusiveCondition;
    if (cond === 'PARALYZED') return 'No podés atacar: tu activo está Paralizado.';
    if (cond === 'ASLEEP') return 'No podés atacar: tu activo está Dormido.';
    if (!canAfford(active.attachedEnergies, attack.cost)) {
      const missing = this.formatMissingEnergy(
        unmetCostUnits(active.attachedEnergies, attack.cost),
      );
      return missing ? `Falta energía: ${missing}.` : `Energía insuficiente para ${attack.name}.`;
    }
    return null;
  }

  /** "Fighting","Colorless","Colorless" -> "1 Fighting, 2 Incolora". */
  private formatMissingEnergy(units: string[]): string {
    if (!units.length) return '';
    const labels: Record<string, string> = {
      Fire: 'Fuego',
      Water: 'Agua',
      Grass: 'Planta',
      Lightning: 'Rayo',
      Psychic: 'Psíquica',
      Fighting: 'Lucha',
      Darkness: 'Oscura',
      Metal: 'Metálica',
      Fairy: 'Hada',
      Dragon: 'Dragón',
      Colorless: 'Incolora',
    };
    const counts = new Map<string, number>();
    for (const u of units) counts.set(u, (counts.get(u) ?? 0) + 1);
    return [...counts.entries()].map(([type, n]) => `${n} ${labels[type] ?? type}`).join(', ');
  }

  readonly attackBlockReasons = computed<(string | null)[]>(() =>
    (this.myView()?.active?.card.attacks ?? []).map((_, i) => this.attackBlockReason(i)),
  );

  /** True while the BE is processing end-of-turn status effects (plan §4.6). */
  readonly betweenTurnsActive = computed(() => this.state()?.turnPhase === 'BETWEEN_TURNS');

  previewHandCard(cardId: string): void {
    const card = this.findCardInHand(cardId);
    if (card) this.openCardPreview(card);
  }

  openCardPreview(card: Card): void {
    this.selectedPreviewCard.set(card);
  }

  closeCardPreview(): void {
    this.selectedPreviewCard.set(null);
  }

  findCardInHand(cardId: string): Card | null {
    const me = this.myView();
    return me?.hand?.find((c) => c.id === cardId) ?? null;
  }

  /** Returns an array of `n` indices — used to render empty bench slots in the template. */
  dummyRange(n: number): number[] {
    return Array.from({ length: Math.max(0, n) }, (_, i) => i);
  }
}
