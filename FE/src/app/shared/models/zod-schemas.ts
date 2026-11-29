// ────────────────────────────────────────────────────────────
// Zod schemas — trust boundary for external data (WS, HTTP)
// Mirrors BE DTOs exactly. EVERY external payload MUST pass
// through its corresponding schema before use.
// ────────────────────────────────────────────────────────────

import { z } from 'zod';

const NullableStringSchema = z
  .string()
  .nullable()
  .optional()
  .transform((value) => value ?? '');

// ── Enums ───────────────────────────────────────────────────

export const GameStatusSchema = z.enum(['WAITING', 'SETUP', 'ACTIVE', 'FINISHED']);
export const TurnPhaseSchema = z.enum(['DRAW', 'MAIN', 'ATTACK', 'BETWEEN_TURNS']);
export const CardStageSchema = z.enum(['BASIC', 'STAGE_1', 'STAGE_2', 'MEGA']);
export const TrainerTypeSchema = z.enum([
  'ITEM',
  'ITEM_ACE_SPEC',
  'SUPPORTER',
  'STADIUM',
  'POKEMON_TOOL',
]);
export const EnergyTypeSchema = z.enum(['BASIC', 'SPECIAL']);
export const ExclusiveStatusConditionSchema = z.enum(['ASLEEP', 'CONFUSED', 'PARALYZED']);
export const CardCertificationStatusSchema = z.enum(['BLOCKED', 'IN_REVIEW', 'CERTIFIED']);

// ── Supporting schemas ──────────────────────────────────────

export const WeaknessResistanceSchema = z.object({
  type: z.string(),
  value: z.string(),
});

export const AbilitySchema = z.object({
  name: z.string(),
  text: NullableStringSchema,
  type: NullableStringSchema,
});

export const AttackSchema = z.object({
  name: z.string(),
  damage: NullableStringSchema,
  cost: z.array(z.string()),
  text: NullableStringSchema,
});

export const StatusEffectSetSchema = z.object({
  burned: z.boolean(),
  poisoned: z.boolean(),
  exclusiveCondition: ExclusiveStatusConditionSchema.nullable(),
  exclusiveConditionAppliedTurn: z.number().int().nonnegative().nullable(),
});

// ── Card schemas ────────────────────────────────────────────

export const PokemonCardSchema = z.object({
  id: z.string(),
  name: z.string(),
  supertype: z.literal('Pokémon'),
  rarity: z.string(),
  setName: z.string(),
  setCode: z.string(),
  artist: NullableStringSchema,
  imageUrl: NullableStringSchema,
  certificationStatus: CardCertificationStatusSchema,
  hp: z.number().int().nonnegative().nullable(),
  types: z.array(z.string()),
  evolvesFrom: NullableStringSchema,
  subtypes: z.array(z.string()),
  retreatCost: z.array(z.string()),
  weaknesses: z.array(WeaknessResistanceSchema),
  resistances: z.array(WeaknessResistanceSchema),
  abilities: z.array(AbilitySchema),
  attacks: z.array(AttackSchema),
  stage: CardStageSchema.nullable(),
  ex: z.boolean(),
});

export const TrainerCardSchema = z.object({
  id: z.string(),
  name: z.string(),
  supertype: z.literal('Trainer'),
  rarity: z.string(),
  setName: z.string(),
  setCode: z.string(),
  artist: NullableStringSchema,
  imageUrl: NullableStringSchema,
  certificationStatus: CardCertificationStatusSchema,
  subtypes: z.array(z.string()),
  rules: z.array(z.string()),
  trainerType: TrainerTypeSchema.nullable(),
});

export const EnergyCardSchema = z.object({
  id: z.string(),
  name: z.string(),
  supertype: z.literal('Energy'),
  rarity: z.string(),
  setName: z.string(),
  setCode: z.string(),
  artist: NullableStringSchema,
  imageUrl: NullableStringSchema,
  certificationStatus: CardCertificationStatusSchema,
  subtypes: z.array(z.string()),
  rules: z.array(z.string()),
  energyType: EnergyTypeSchema.nullable(),
});

/** Discriminated union — discriminator is `supertype`. */
export const CardSchema = z.discriminatedUnion('supertype', [
  PokemonCardSchema,
  TrainerCardSchema,
  EnergyCardSchema,
]);

// ── View DTO schemas ────────────────────────────────────────

export const PokemonInPlayViewSchema = z.object({
  card: PokemonCardSchema,
  hp: z.number().int().nonnegative().nullable(),
  damageCounters: z.number().int().nonnegative(),
  attachedEnergies: z.array(CardSchema),
  attachedTool: TrainerCardSchema.nullable(),
  statusConditions: StatusEffectSetSchema,
  turnsInPlay: z.number().int().nonnegative(),
});

export const TurnFlagsViewSchema = z.object({
  usedSupporterThisTurn: z.boolean(),
  attachedEnergyThisTurn: z.boolean(),
  retreatUsedThisTurn: z.boolean(),
  hasPlayedFirstTurn: z.boolean(),
});

export const PlayerViewSchema = z
  .object({
    playerId: z.string(),
    playerName: z.string().optional(),
    firstPlayer: z.boolean(),
    handCount: z.number().int().nonnegative(),
    hand: z.array(CardSchema).nullable().optional().default(null),
    deckCount: z.number().int().nonnegative(),
    prizeCount: z.number().int().nonnegative(),
    discardPile: z.array(CardSchema),
    active: PokemonInPlayViewSchema.nullable().optional().default(null),
    bench: z.array(PokemonInPlayViewSchema).optional().default([]),
    turnFlags: TurnFlagsViewSchema,
  })
  .transform((player) => ({
    ...player,
    playerName: player.playerName ?? `Jugador ${player.playerId}`,
  }));

const PendingDecisionBaseSchema = z.object({
  playerId: z.string(),
  options: z.array(z.string()).nullable().optional().default(null),
  minSelections: z.number().int().nonnegative().nullable().optional().default(null),
  maxSelections: z.number().int().nonnegative().nullable().optional().default(null),
  allowedValues: z.array(z.string()).nullable().optional().default(null),
  allowedActions: z.array(z.string()).optional().default(['RESOLVE_SELECTION']),
  selectionKind: z.enum(['CARD', 'TARGET', 'VALUE', 'ORDER']).optional().default('CARD'),
  may: z.boolean().optional().default(false),
});

export const PendingDecisionSchema = z.discriminatedUnion('type', [
  PendingDecisionBaseSchema.extend({ type: z.literal('CHOOSE_FIRST_PLAYER') }),
  PendingDecisionBaseSchema.extend({ type: z.literal('CHOOSE_INITIAL_ACTIVE') }),
  PendingDecisionBaseSchema.extend({ type: z.literal('CHOOSE_INITIAL_BENCH') }),
  PendingDecisionBaseSchema.extend({ type: z.literal('CHOOSE_MULLIGAN_DRAWS') }),
  PendingDecisionBaseSchema.extend({ type: z.literal('CHOOSE_ACTIVE_PROMOTION') }),
  PendingDecisionBaseSchema.extend({ type: z.literal('SEARCH_POKEMON') }),
  PendingDecisionBaseSchema.extend({ type: z.literal('EVOLVE_FROM_DECK') }),
  PendingDecisionBaseSchema.extend({ type: z.literal('REVIVE_POKEMON') }),
  PendingDecisionBaseSchema.extend({ type: z.literal('SEARCH_SUPPORTER') }),
  PendingDecisionBaseSchema.extend({ type: z.literal('SEARCH_DECK_ANY_CARD') }),
  PendingDecisionBaseSchema.extend({ type: z.literal('SEARCH_STAGE2_TO_BENCH') }),
  PendingDecisionBaseSchema.extend({ type: z.literal('REORDER_TOP_DECK') }),
  PendingDecisionBaseSchema.extend({ type: z.literal('OPPONENT_TOP_REVEAL') }),
  PendingDecisionBaseSchema.extend({ type: z.literal('ATTACH_FROM_DISCARD_TO_BENCH') }),
  PendingDecisionBaseSchema.extend({ type: z.literal('GRABBER_TO_BOTTOM') }),
  PendingDecisionBaseSchema.extend({ type: z.literal('ERIKA_INVITATION') }),
]);

export const GameStateViewSchema = z.object({
  gameId: z.string(),
  status: GameStatusSchema,
  turnPhase: TurnPhaseSchema.nullable().optional().default(null),
  turn: z.number().int().nonnegative().default(0),
  currentPlayerId: z.string().nullable().optional().default(null),
  gameOver: z.boolean().default(false),
  winnerId: z.string().nullable(),
  viewerId: z.string().nullable(),
  stadium: TrainerCardSchema.nullable(),
  pendingDecision: PendingDecisionSchema.nullable().optional().default(null),
  player1: PlayerViewSchema.nullable(),
  player2: PlayerViewSchema.nullable(),
});

export const GameSummarySchema = z.object({
  gameId: z.string(),
  status: GameStatusSchema,
  player1Id: z.number().int().nullable(),
  player2Id: z.number().int().nullable(),
  createdAt: z.string(),
  roomCode: z.string().nullable().optional(),
  player1Username: z.string().nullable().optional(),
  deckName: z.string().nullable().optional(),
});

export const ActionLogEntrySchema = z.object({
  sequence: z.number().int().nonnegative(),
  turn: z.number().int().nonnegative().nullable(),
  playerId: z.number().int().nullable(),
  actionType: z.string(),
  payload: z.string(),
  result: z.string(),
  createdAt: z.string(),
});

export const ReconnectResponseSchema = z.object({
  state: GameStateViewSchema,
  missedActions: z.array(ActionLogEntrySchema),
});

// ── Game event base ─────────────────────────────────────────

const GameEventBaseSchema = z.object({
  gameId: z.string(),
  playerId: z.string(),
  turn: z.number().int().nonnegative(),
  timestamp: z.string(), // ISO-8601 Instant from Java
});

// ── Individual event schemas ────────────────────────────────

export const CardPlayedEventSchema = GameEventBaseSchema.extend({
  type: z.literal('CARD_PLAYED'),
  cardId: z.string(),
  cardName: z.string(),
});

export const EnergyAttachedEventSchema = GameEventBaseSchema.extend({
  type: z.literal('ENERGY_ATTACHED'),
  energyCardId: z.string(),
  targetPokemonId: z.string(),
});

export const EvolvedEventSchema = GameEventBaseSchema.extend({
  type: z.literal('EVOLVED'),
  fromCardId: z.string(),
  toCardId: z.string(),
});

export const AttackedEventSchema = GameEventBaseSchema.extend({
  type: z.literal('ATTACKED'),
  attackerCardId: z.string(),
  attackName: z.string(),
  defenderCardId: z.string(),
});

export const DamageDealtEventSchema = GameEventBaseSchema.extend({
  type: z.literal('DAMAGE_DEALT'),
  targetCardId: z.string(),
  damageAmount: z.number().int().nonnegative(),
  totalDamageCounters: z.number().int().nonnegative(),
});

export const KnockoutEventSchema = GameEventBaseSchema.extend({
  type: z.literal('KNOCKOUT'),
  knockedOutCardId: z.string(),
  prizesAwarded: z.number().int().positive(),
});

export const PrizeTakenEventSchema = GameEventBaseSchema.extend({
  type: z.literal('PRIZE_TAKEN'),
  prizesTaken: z.number().int().positive(),
  prizesRemaining: z.number().int().nonnegative(),
});

export const StatusAppliedEventSchema = GameEventBaseSchema.extend({
  type: z.literal('STATUS_APPLIED'),
  targetCardId: z.string(),
  statusName: z.string(),
});

export const TurnEndedEventSchema = GameEventBaseSchema.extend({
  type: z.literal('TURN_ENDED'),
  nextPlayerId: z.string(),
});

export const GameFinishedEventSchema = GameEventBaseSchema.extend({
  type: z.literal('GAME_FINISHED'),
  winnerId: z.string(),
  reason: z.string(),
});

export const MulliganDeclaredEventSchema = GameEventBaseSchema.extend({
  type: z.literal('MULLIGAN_DECLARED'),
  mulliganCount: z.number().int().nonnegative(),
});

export const OpponentDrewExtraCardEventSchema = GameEventBaseSchema.extend({
  type: z.literal('OPPONENT_DREW_EXTRA_CARD'),
  extraCardsDrawn: z.number().int().positive(),
});

export const SuddenDeathStartedEventSchema = GameEventBaseSchema.extend({
  type: z.literal('SUDDEN_DEATH_STARTED'),
});

// ── Discriminated union for all events ──────────────────────

/** Union schema — discriminator is `type`. */
export const GameEventSchema = z.discriminatedUnion('type', [
  CardPlayedEventSchema,
  EnergyAttachedEventSchema,
  EvolvedEventSchema,
  AttackedEventSchema,
  DamageDealtEventSchema,
  KnockoutEventSchema,
  PrizeTakenEventSchema,
  StatusAppliedEventSchema,
  TurnEndedEventSchema,
  GameFinishedEventSchema,
  MulliganDeclaredEventSchema,
  OpponentDrewExtraCardEventSchema,
  SuddenDeathStartedEventSchema,
]);

// ── Inferred types ─────────────────────────────────────────

export type InferPokemonCard = z.infer<typeof PokemonCardSchema>;
export type InferTrainerCard = z.infer<typeof TrainerCardSchema>;
export type InferEnergyCard = z.infer<typeof EnergyCardSchema>;
export type InferCard = z.infer<typeof CardSchema>;
export type InferGameEvent = z.infer<typeof GameEventSchema>;
export type InferGameStateView = z.infer<typeof GameStateViewSchema>;
export type InferPendingDecision = z.infer<typeof PendingDecisionSchema>;
export type InferPlayerView = z.infer<typeof PlayerViewSchema>;
export type InferPokemonInPlayView = z.infer<typeof PokemonInPlayViewSchema>;
export type InferGameSummary = z.infer<typeof GameSummarySchema>;
export type InferActionLogEntry = z.infer<typeof ActionLogEntrySchema>;
export type InferReconnectResponse = z.infer<typeof ReconnectResponseSchema>;
