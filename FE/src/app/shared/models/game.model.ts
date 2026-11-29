// ────────────────────────────────────────────────────────────
// Game model types — mirrors BE DTOs (C5 §5.5)
// Discriminated union for Card, Zod-validated at WS boundary.
// ────────────────────────────────────────────────────────────

// ── Enums ───────────────────────────────────────────────────

export type GameStatus = 'WAITING' | 'SETUP' | 'ACTIVE' | 'FINISHED';
export type TurnPhase = 'DRAW' | 'MAIN' | 'ATTACK' | 'BETWEEN_TURNS';
export type PendingDecisionType =
  | 'CHOOSE_FIRST_PLAYER'
  | 'CHOOSE_INITIAL_ACTIVE'
  | 'CHOOSE_INITIAL_BENCH'
  | 'CHOOSE_MULLIGAN_DRAWS'
  | 'CHOOSE_ACTIVE_PROMOTION'
  | 'SEARCH_POKEMON'
  | 'EVOLVE_FROM_DECK'
  | 'REVIVE_POKEMON'
  | 'SEARCH_SUPPORTER'
  | 'SEARCH_DECK_ANY_CARD'
  | 'SEARCH_STAGE2_TO_BENCH'
  | 'REORDER_TOP_DECK'
  | 'OPPONENT_TOP_REVEAL'
  | 'ATTACH_FROM_DISCARD_TO_BENCH'
  | 'GRABBER_TO_BOTTOM'
  | 'ERIKA_INVITATION'
  | 'CHOOSE_PRIZE_CARD'
  | 'PEEK_PRIZE'
  | 'REVEAL_PRIZE'
  | 'SWAP_PRIZE'
  | 'PLAY_FROM_PRIZE'
  | 'CHOOSE_BENCH_DISCARD';
export type PendingDecisionSelectionKind = 'CARD' | 'TARGET' | 'VALUE' | 'ORDER';

export type CardStage = 'BASIC' | 'STAGE_1' | 'STAGE_2' | 'MEGA';
export type TrainerType = 'ITEM' | 'ITEM_ACE_SPEC' | 'SUPPORTER' | 'STADIUM' | 'POKEMON_TOOL';
export type EnergyType = 'BASIC' | 'SPECIAL';
export type ExclusiveStatusCondition = 'ASLEEP' | 'CONFUSED' | 'PARALYZED';

// ── Card discriminated union ────────────────────────────────

/** Polymorphic base — Jackson discriminator is `supertype`. */
export interface CardBase {
  id: string;
  name: string;
  supertype: string;
  rarity: string;
  setName: string;
  setCode: string;
  artist: string;
  imageUrl: string;
}

export interface PokemonCard extends CardBase {
  supertype: 'Pokémon';
  hp: number | null;
  types: string[];
  evolvesFrom: string;
  subtypes: string[];
  retreatCost: string[];
  weaknesses: WeaknessResistance[];
  resistances: WeaknessResistance[];
  abilities: Ability[];
  attacks: Attack[];
  stage: CardStage | null;
  ex: boolean;
}

export interface TrainerCard extends CardBase {
  supertype: 'Trainer';
  subtypes: string[];
  rules: string[];
  trainerType: TrainerType | null;
}

export interface EnergyCard extends CardBase {
  supertype: 'Energy';
  subtypes: string[];
  rules: string[];
  energyType: EnergyType | null;
}

/** Discriminated union — narrowed by `supertype`. */
export type Card = PokemonCard | TrainerCard | EnergyCard;

// ── Supporting types ────────────────────────────────────────

export interface WeaknessResistance {
  type: string;
  value: string;
}

export interface Ability {
  name: string;
  text: string;
  type: string;
}

export interface Attack {
  name: string;
  damage: string;
  cost: string[];
  text: string;
}

export interface StatusEffectSet {
  burned: boolean;
  poisoned: boolean;
  exclusiveCondition: ExclusiveStatusCondition | null;
  exclusiveConditionAppliedTurn: number | null;
}

// ── View DTOs (game-state projections) ──────────────────────

export interface PokemonInPlayView {
  card: PokemonCard;
  hp: number | null;
  damageCounters: number;
  attachedEnergies: Card[];
  attachedTool: TrainerCard | null;
  statusConditions: StatusEffectSet;
  turnsInPlay: number;
}

export interface TurnFlagsView {
  usedSupporterThisTurn: boolean;
  attachedEnergyThisTurn: boolean;
  retreatUsedThisTurn: boolean;
  hasPlayedFirstTurn: boolean;
}

/** A prize card entry with its index in the prize zone. */
export interface RevealedPrize {
  index: number;
  card: Card;
}

export interface PlayerView {
  playerId: string;
  playerName: string;
  firstPlayer: boolean;
  handCount: number;
  /** Full hand — present only for the owning viewer; null for opponents. */
  hand: Card[] | null;
  deckCount: number;
  prizeCount: number;
  discardPile: Card[];
  active: PokemonInPlayView | null;
  bench: PokemonInPlayView[];
  lostZone?: Card[];
  turnFlags: TurnFlagsView;
  /** Publicly revealed prize cards (visible to all players). Absent when none are revealed. */
  revealedPrizes?: RevealedPrize[];
  /** Privately peeked prize cards — only present for the owning viewer. */
  peekedPrizes?: RevealedPrize[];
}

interface PendingDecisionBase<T extends PendingDecisionType> {
  type: T;
  playerId: string;
  /** Owning player options. Null for non-owning viewers. */
  options: string[] | null;
  minSelections: number | null;
  maxSelections: number | null;
  allowedValues: string[] | null;
  allowedActions: string[];
  selectionKind: PendingDecisionSelectionKind;
  may: boolean;
}

export type PendingDecision =
  | PendingDecisionBase<'CHOOSE_FIRST_PLAYER'>
  | PendingDecisionBase<'CHOOSE_INITIAL_ACTIVE'>
  | PendingDecisionBase<'CHOOSE_INITIAL_BENCH'>
  | PendingDecisionBase<'CHOOSE_MULLIGAN_DRAWS'>
  | PendingDecisionBase<'CHOOSE_ACTIVE_PROMOTION'>
  | PendingDecisionBase<'SEARCH_POKEMON'>
  | PendingDecisionBase<'EVOLVE_FROM_DECK'>
  | PendingDecisionBase<'REVIVE_POKEMON'>
  | PendingDecisionBase<'SEARCH_SUPPORTER'>
  | PendingDecisionBase<'SEARCH_DECK_ANY_CARD'>
  | PendingDecisionBase<'SEARCH_STAGE2_TO_BENCH'>
  | PendingDecisionBase<'REORDER_TOP_DECK'>
  | PendingDecisionBase<'OPPONENT_TOP_REVEAL'>
  | PendingDecisionBase<'ATTACH_FROM_DISCARD_TO_BENCH'>
  | PendingDecisionBase<'GRABBER_TO_BOTTOM'>
  | PendingDecisionBase<'ERIKA_INVITATION'>
  | PendingDecisionBase<'CHOOSE_PRIZE_CARD'>
  | PendingDecisionBase<'PEEK_PRIZE'>
  | PendingDecisionBase<'REVEAL_PRIZE'>
  | PendingDecisionBase<'SWAP_PRIZE'>
  | PendingDecisionBase<'PLAY_FROM_PRIZE'>
  | PendingDecisionBase<'CHOOSE_BENCH_DISCARD'>;

export interface GameStateView {
  gameId: string;
  status: GameStatus;
  turnPhase: TurnPhase | null;
  turn: number;
  currentPlayerId: string | null;
  gameOver: boolean;
  winnerId: string | null;
  viewerId: string | null;
  stadium: TrainerCard | null;
  player1: PlayerView | null;
  player2: PlayerView | null;
  pendingDecision: PendingDecision | null;
}

// ── Lobby DTOs ──────────────────────────────────────────────

export interface GameSummary {
  gameId: string;
  status: GameStatus;
  player1Id: number | null;
  player2Id: number | null;
  createdAt: string;
  roomCode?: string | null;
  player1Username?: string | null;
  deckName?: string | null;
}

export interface JoinByCodeRequest {
  roomCode: string;
  player2Id: number;
  deckId2: number;
}

export interface GameHistory {
  gameId: string;
  opponentId: number | null;
  result: 'WIN' | 'LOSS' | 'DRAW';
  turn: number;
  playedAt: string;
  deckId: number | null;
}

export interface CreateGameRequest {
  player1Id: number;
  deckId1: number;
  isPrivate?: boolean;
}

export interface JoinGameRequest {
  player2Id: number;
  deckId2: number;
}

export interface ActionLogEntry {
  sequence: number;
  turn: number | null;
  playerId: number | null;
  actionType: string;
  payload: string;
  result: string;
  createdAt: string;
}

// ── Reconnect DTO ───────────────────────────────────────────

export interface ReconnectResponse {
  state: GameStateView;
  missedActions: ActionLogEntry[];
}

// ── Game actions (sent by the player) ───────────────────────

export type GameAction =
  | { type: 'DRAW'; playerId: string }
  | { type: 'PLAY_BASIC'; playerId: string; handIndex: number; targetBenchIndex?: number }
  | { type: 'ATTACH_ENERGY'; playerId: string; handIndex: number; targetBenchIndex: number }
  | { type: 'EVOLVE'; playerId: string; handIndex: number; targetBenchIndex: number }
  | {
      type: 'RETREAT';
      playerId: string;
      targetBenchIndex: number;
      energyIndicesToDiscard?: number[];
    }
  | {
      type: 'ATTACK';
      playerId: string;
      attackIndex: number;
      attackTargetBenchIndex?: number;
      attackSecondTargetBenchIndex?: number;
      optionalEffectOptIn?: boolean;
      selectedCardIds?: string[];
      selectedIds?: string[];
    }
  | {
      type: 'PLAY_TRAINER';
      playerId: string;
      handIndex: number;
      discardIndices?: number[];
      targetBenchIndex?: number;
    }
  | { type: 'END_TURN'; playerId: string }
  | {
      type: 'USE_ABILITY';
      playerId: string;
      sourceBenchIndex: number;
      abilityName: string;
      targetBenchIndex?: number;
    }
  | {
      type: 'RESOLVE_SELECTION';
      playerId: string;
      selectedCardId?: string;
      selectedCardIds?: string[];
      selectedIds?: string[];
      chooseFirstPlayer?: boolean;
      initialBenchDone?: boolean;
      mulliganDrawCount?: number;
      optionalEffectOptIn?: boolean;
    };

// ── Game events (received from BE via WS) ───────────────────

export type GameEventType =
  | 'CARD_PLAYED'
  | 'ENERGY_ATTACHED'
  | 'EVOLVED'
  | 'ATTACKED'
  | 'DAMAGE_DEALT'
  | 'KNOCKOUT'
  | 'PRIZE_TAKEN'
  | 'STATUS_APPLIED'
  | 'TURN_ENDED'
  | 'GAME_FINISHED'
  | 'MULLIGAN_DECLARED'
  | 'OPPONENT_DREW_EXTRA_CARD'
  | 'SUDDEN_DEATH_STARTED';

/** Base fields shared by every game event. */
export interface GameEventBase {
  gameId: string;
  playerId: string;
  turn: number;
  timestamp: string; // ISO-8601 Instant
}

export interface CardPlayedEvent extends GameEventBase {
  type: 'CARD_PLAYED';
  cardId: string;
  cardName: string;
}

export interface EnergyAttachedEvent extends GameEventBase {
  type: 'ENERGY_ATTACHED';
  energyCardId: string;
  targetPokemonId: string;
}

export interface EvolvedEvent extends GameEventBase {
  type: 'EVOLVED';
  fromCardId: string;
  toCardId: string;
}

export interface AttackedEvent extends GameEventBase {
  type: 'ATTACKED';
  attackerCardId: string;
  attackName: string;
  defenderCardId: string;
}

export interface DamageDealtEvent extends GameEventBase {
  type: 'DAMAGE_DEALT';
  targetCardId: string;
  damageAmount: number;
  totalDamageCounters: number;
}

export interface KnockoutEvent extends GameEventBase {
  type: 'KNOCKOUT';
  knockedOutCardId: string;
  prizesAwarded: number;
}

export interface PrizeTakenEvent extends GameEventBase {
  type: 'PRIZE_TAKEN';
  prizesTaken: number;
  prizesRemaining: number;
}

export interface StatusAppliedEvent extends GameEventBase {
  type: 'STATUS_APPLIED';
  targetCardId: string;
  statusName: string;
}

export interface TurnEndedEvent extends GameEventBase {
  type: 'TURN_ENDED';
  nextPlayerId: string;
}

export interface GameFinishedEvent extends GameEventBase {
  type: 'GAME_FINISHED';
  winnerId: string;
  reason: string;
}

export interface MulliganDeclaredEvent extends GameEventBase {
  type: 'MULLIGAN_DECLARED';
  mulliganCount: number;
}

export interface OpponentDrewExtraCardEvent extends GameEventBase {
  type: 'OPPONENT_DREW_EXTRA_CARD';
  extraCardsDrawn: number;
}

export interface SuddenDeathStartedEvent extends GameEventBase {
  type: 'SUDDEN_DEATH_STARTED';
}

/** Discriminated union — narrowed by `type`. */
export type GameEvent =
  | CardPlayedEvent
  | EnergyAttachedEvent
  | EvolvedEvent
  | AttackedEvent
  | DamageDealtEvent
  | KnockoutEvent
  | PrizeTakenEvent
  | StatusAppliedEvent
  | TurnEndedEvent
  | GameFinishedEvent
  | MulliganDeclaredEvent
  | OpponentDrewExtraCardEvent
  | SuddenDeathStartedEvent;
