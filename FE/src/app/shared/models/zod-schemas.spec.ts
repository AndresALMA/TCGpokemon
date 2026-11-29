import {
  GameStateViewSchema,
  PokemonCardSchema,
  TrainerCardSchema,
  EnergyCardSchema,
  CardSchema,
  PokemonInPlayViewSchema,
  TurnFlagsViewSchema,
  PlayerViewSchema,
  StatusEffectSetSchema,
  WeaknessResistanceSchema,
  AbilitySchema,
  AttackSchema,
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
  GameEventSchema,
  GameStatusSchema,
  TurnPhaseSchema,
} from './zod-schemas';

// ── Helpers ─────────────────────────────────────────────────

const validPokemonCard = () => ({
  id: 'xy1-1',
  name: 'Venusaur-EX',
  supertype: 'Pokémon',
  rarity: 'Rare Holo EX',
  setName: 'XY',
  setCode: 'xy1',
  artist: '5ban Graphics',
  imageUrl: 'https://example.com/venusaur.png',
  certificationStatus: 'CERTIFIED',
  hp: 140,
  types: ['Grass'],
  evolvesFrom: 'Bulbasaur',
  subtypes: ['Basic', 'EX'],
  retreatCost: ['Colorless', 'Colorless'],
  weaknesses: [{ type: 'Fire', value: '×2' }],
  resistances: [{ type: 'Water', value: '-20' }],
  abilities: [{ name: 'Overgrow', text: 'Heal 10 each turn', type: 'Poke-Power' }],
  attacks: [{ name: 'Vine Whip', damage: '60', cost: ['Grass', 'Colorless'], text: '' }],
  stage: 'STAGE_2',
  ex: true,
});

const validTrainerCard = () => ({
  id: 'xy1-120',
  name: 'Potion',
  supertype: 'Trainer',
  rarity: 'Common',
  setName: 'XY',
  setCode: 'xy1',
  artist: 'Ken Ikushima',
  imageUrl: 'https://example.com/potion.png',
  certificationStatus: 'CERTIFIED',
  subtypes: ['Item'],
  rules: ['Heal 30 damage from 1 Pokémon.'],
  trainerType: 'ITEM',
});

const validEnergyCard = () => ({
  id: 'xy1-130',
  name: 'Grass Energy',
  supertype: 'Energy',
  rarity: 'Common',
  setName: 'XY',
  setCode: 'xy1',
  artist: 'Ken Ikushima',
  imageUrl: 'https://example.com/grass-energy.png',
  certificationStatus: 'CERTIFIED',
  subtypes: ['Basic'],
  rules: [],
  energyType: 'BASIC',
});

function validGameState() {
  return {
    gameId: 'game-001',
    status: 'ACTIVE' as const,
    turnPhase: 'MAIN' as const,
    turn: 3,
    currentPlayerId: 'p1',
    gameOver: false,
    winnerId: null,
    viewerId: 'p1',
    stadium: null,
    pendingDecision: null,
    player1: {
      playerId: 'p1',
      playerName: 'Alice',
      firstPlayer: true,
      handCount: 5,
      hand: [validPokemonCard()],
      deckCount: 40,
      prizeCount: 6,
      discardPile: [],
      active: {
        card: validPokemonCard(),
        hp: 140,
        damageCounters: 30,
        attachedEnergies: [validEnergyCard()],
        attachedTool: null,
        statusConditions: { burned: false, poisoned: false, exclusiveCondition: null, exclusiveConditionAppliedTurn: null },
        turnsInPlay: 2,
      },
      bench: [],
      turnFlags: { usedSupporterThisTurn: false, attachedEnergyThisTurn: false, retreatUsedThisTurn: false, hasPlayedFirstTurn: true },
    },
    player2: {
      playerId: 'p2',
      playerName: 'Bob',
      firstPlayer: false,
      handCount: 4,
      hand: null,
      deckCount: 41,
      prizeCount: 6,
      discardPile: [validTrainerCard()],
      active: null,
      bench: [],
      turnFlags: { usedSupporterThisTurn: false, attachedEnergyThisTurn: false, retreatUsedThisTurn: false, hasPlayedFirstTurn: false },
    },
  };
}

// ── Card Schema Tests ───────────────────────────────────────

describe('PokemonCardSchema', () => {
  it('rejects a card without certification status', () => {
    const { certificationStatus: _, ...incomplete } = validPokemonCard();
    expect(() => PokemonCardSchema.parse(incomplete)).toThrow();
  });

  it('rejects an unknown certification status', () => {
    const invalid = {
      ...validPokemonCard(),
      certificationStatus: 'PLAYABLE',
    };
    expect(() => PokemonCardSchema.parse(invalid)).toThrow();
  });

  it('parses a valid Pokémon card', () => {
    const result = PokemonCardSchema.parse(validPokemonCard());
    expect(result.name).toBe('Venusaur-EX');
    expect(result.hp).toBe(140);
    expect(result.supertype).toBe('Pokémon');
    expect(result.types).toEqual(['Grass']);
    expect(result.attacks).toHaveSize(1);
    expect(result.weaknesses).toHaveSize(1);
    expect(result.abilities).toHaveSize(1);
  });

  it('parses a Pokémon card with null hp and stage', () => {
    const data = { ...validPokemonCard(), hp: null, stage: null };
    const result = PokemonCardSchema.parse(data);
    expect(result.hp).toBeNull();
    expect(result.stage).toBeNull();
  });

  it('rejects missing required field (hp)', () => {
    const { hp: _, ...incomplete } = validPokemonCard();
    expect(() => PokemonCardSchema.parse(incomplete)).toThrow();
  });

  it('rejects wrong supertype', () => {
    const data = { ...validPokemonCard(), supertype: 'Trainer' };
    expect(() => PokemonCardSchema.parse(data)).toThrow();
  });

  it('rejects wrong type for hp (string instead of number)', () => {
    const data = { ...validPokemonCard(), hp: 'one-forty' };
    expect(() => PokemonCardSchema.parse(data)).toThrow();
  });
});

describe('TrainerCardSchema', () => {
  it('parses a valid Trainer card', () => {
    const result = TrainerCardSchema.parse(validTrainerCard());
    expect(result.name).toBe('Potion');
    expect(result.trainerType).toBe('ITEM');
  });

  it('parses with null trainerType', () => {
    const data = { ...validTrainerCard(), trainerType: null };
    const result = TrainerCardSchema.parse(data);
    expect(result.trainerType).toBeNull();
  });

  it('rejects missing rules', () => {
    const { rules: _, ...incomplete } = validTrainerCard();
    expect(() => TrainerCardSchema.parse(incomplete)).toThrow();
  });

  it('rejects invalid trainerType', () => {
    const data = { ...validTrainerCard(), trainerType: 'INVALID' };
    expect(() => TrainerCardSchema.parse(data)).toThrow();
  });
});

describe('EnergyCardSchema', () => {
  it('parses a valid Energy card', () => {
    const result = EnergyCardSchema.parse(validEnergyCard());
    expect(result.name).toBe('Grass Energy');
    expect(result.energyType).toBe('BASIC');
  });

  it('rejects invalid energyType', () => {
    const data = { ...validEnergyCard(), energyType: 'ULTRA' };
    expect(() => EnergyCardSchema.parse(data)).toThrow();
  });
});

describe('CardSchema (discriminated union)', () => {
  it('parses a Pokémon card', () => {
    const result = CardSchema.parse(validPokemonCard());
    expect(result.supertype).toBe('Pokémon');
  });

  it('parses a Trainer card', () => {
    const result = CardSchema.parse(validTrainerCard());
    expect(result.supertype).toBe('Trainer');
  });

  it('parses an Energy card', () => {
    const result = CardSchema.parse(validEnergyCard());
    expect(result.supertype).toBe('Energy');
  });

  it('rejects unknown supertype', () => {
    const data = { ...validPokemonCard(), supertype: 'Spell' };
    expect(() => CardSchema.parse(data)).toThrow();
  });

  it('strips extra fields', () => {
    const data = { ...validPokemonCard(), extraField: 'should be stripped' };
    const result = CardSchema.parse(data);
    expect((result as any).extraField).toBeUndefined();
  });
});

// ── Supporting Schema Tests ─────────────────────────────────

describe('StatusEffectSetSchema', () => {
  it('parses a clean status set', () => {
    const data = { burned: false, poisoned: false, exclusiveCondition: null, exclusiveConditionAppliedTurn: null };
    const result = StatusEffectSetSchema.parse(data);
    expect(result.burned).toBeFalse();
    expect(result.exclusiveCondition).toBeNull();
  });

  it('parses with ASLEEP condition', () => {
    const data = { burned: true, poisoned: false, exclusiveCondition: 'ASLEEP', exclusiveConditionAppliedTurn: 2 };
    const result = StatusEffectSetSchema.parse(data);
    expect(result.burned).toBeTrue();
    expect(result.exclusiveCondition).toBe('ASLEEP');
    expect(result.exclusiveConditionAppliedTurn).toBe(2);
  });

  it('rejects invalid exclusiveCondition', () => {
    const data = { burned: false, poisoned: false, exclusiveCondition: 'STUNNED', exclusiveConditionAppliedTurn: null };
    expect(() => StatusEffectSetSchema.parse(data)).toThrow();
  });
});

describe('WeaknessResistanceSchema', () => {
  it('parses valid weakness', () => {
    const result = WeaknessResistanceSchema.parse({ type: 'Fire', value: '×2' });
    expect(result.type).toBe('Fire');
  });
});

describe('AbilitySchema', () => {
  it('parses valid ability', () => {
    const result = AbilitySchema.parse({ name: 'Overgrow', text: 'Heal 10', type: 'Poke-Power' });
    expect(result.name).toBe('Overgrow');
  });
});

describe('AttackSchema', () => {
  it('parses valid attack', () => {
    const result = AttackSchema.parse({ name: 'Vine Whip', damage: '60', cost: ['Grass'], text: '' });
    expect(result.name).toBe('Vine Whip');
    expect(result.cost).toEqual(['Grass']);
  });
});

// ── View DTO Schema Tests ──────────────────────────────────

describe('TurnFlagsViewSchema', () => {
  it('parses valid turn flags', () => {
    const data = { usedSupporterThisTurn: false, attachedEnergyThisTurn: true, retreatUsedThisTurn: false, hasPlayedFirstTurn: true };
    const result = TurnFlagsViewSchema.parse(data);
    expect(result.attachedEnergyThisTurn).toBeTrue();
    expect(result.hasPlayedFirstTurn).toBeTrue();
  });

  it('rejects missing field', () => {
    const { attachedEnergyThisTurn: _, ...incomplete } = { usedSupporterThisTurn: false, attachedEnergyThisTurn: true, retreatUsedThisTurn: false, hasPlayedFirstTurn: true };
    expect(() => TurnFlagsViewSchema.parse(incomplete)).toThrow();
  });

  it('rejects wrong field name (hasAttacked)', () => {
    const data = { hasAttacked: true, attachedEnergyThisTurn: false, retreatUsedThisTurn: false, hasPlayedFirstTurn: true };
    expect(() => TurnFlagsViewSchema.parse(data)).toThrow();
  });
});

describe('PokemonInPlayViewSchema', () => {
  it('parses valid Pokémon in play', () => {
    const data = {
      card: validPokemonCard(),
      hp: 140,
      damageCounters: 30,
      attachedEnergies: [validEnergyCard()],
      attachedTool: null,
      statusConditions: { burned: false, poisoned: false, exclusiveCondition: null, exclusiveConditionAppliedTurn: null },
      turnsInPlay: 2,
    };
    const result = PokemonInPlayViewSchema.parse(data);
    expect(result.card.name).toBe('Venusaur-EX');
    expect(result.damageCounters).toBe(30);
    expect(result.attachedEnergies).toHaveSize(1);
  });

  it('accepts Pokémon with attached tool', () => {
    const data = {
      card: validPokemonCard(),
      hp: 140,
      damageCounters: 30,
      attachedEnergies: [],
      attachedTool: { ...validTrainerCard(), name: 'Rocky Helmet', trainerType: 'POKEMON_TOOL' },
      statusConditions: { burned: false, poisoned: false, exclusiveCondition: null, exclusiveConditionAppliedTurn: null },
      turnsInPlay: 2,
    };
    const result = PokemonInPlayViewSchema.parse(data);
    expect(result.attachedTool?.name).toBe('Rocky Helmet');
    expect(result.attachedTool?.trainerType).toBe('POKEMON_TOOL');
  });

  it('rejects flat fields (cardId, name, currentHp)', () => {
    const data = {
      cardId: 'xy1-1',
      name: 'Venusaur-EX',
      hp: 140,
      currentHp: 110,
      damageCounters: 30,
      attachedEnergies: [],
      attachedTool: null,
      statusConditions: { burned: false, poisoned: false, exclusiveCondition: null, exclusiveConditionAppliedTurn: null },
      turnsInPlay: 2,
    };
    expect(() => PokemonInPlayViewSchema.parse(data)).toThrow();
  });
});

describe('PlayerViewSchema', () => {
  it('parses valid player with visible hand', () => {
    const data = {
      playerId: 'p1',
      playerName: 'Alice',
      firstPlayer: true,
      handCount: 5,
      hand: [validPokemonCard(), validEnergyCard()],
      deckCount: 40,
      prizeCount: 6,
      discardPile: [validTrainerCard()],
      active: null,
      bench: [],
      turnFlags: { usedSupporterThisTurn: false, attachedEnergyThisTurn: false, retreatUsedThisTurn: false, hasPlayedFirstTurn: true },
    };
    const result = PlayerViewSchema.parse(data);
    expect(result.hand).toHaveSize(2);
    expect(result.discardPile).toHaveSize(1);
  });

  it('parses opponent player with null hand', () => {
    const data = {
      playerId: 'p2',
      playerName: 'Bob',
      firstPlayer: false,
      handCount: 4,
      hand: null,
      deckCount: 41,
      prizeCount: 6,
      discardPile: [],
      active: null,
      bench: [],
      turnFlags: { usedSupporterThisTurn: false, attachedEnergyThisTurn: false, retreatUsedThisTurn: false, hasPlayedFirstTurn: false },
    };
    const result = PlayerViewSchema.parse(data);
    expect(result.hand).toBeNull();
  });
});

describe('GameStateViewSchema — nullable fields / pre-game states', () => {
  it('GameStateViewSchema_parsesMinimalView_withNullableFields', () => {
    const waitingState = {
      gameId: 'game-waiting',
      status: 'WAITING',
      turnPhase: null,
      turn: 0,
      currentPlayerId: null,
      gameOver: false,
      winnerId: null,
      viewerId: '1',
      stadium: null,
      pendingDecision: null,
      player1: null,
      player2: null,
    };
    const result = GameStateViewSchema.parse(waitingState);
    expect(result.status).toBe('WAITING');
    expect(result.turnPhase).toBeNull();
    expect(result.currentPlayerId).toBeNull();
    expect(result.player1).toBeNull();
    expect(result.player2).toBeNull();
    expect(result.pendingDecision).toBeNull();
  });

  it('GameStateViewSchema parses successfully when turnPhase and currentPlayerId are omitted', () => {
    const waitingState = {
      gameId: 'game-waiting',
      status: 'WAITING',
      turn: 0,
      gameOver: false,
      winnerId: null,
      viewerId: '1',
      stadium: null,
      pendingDecision: null,
      player1: null,
      player2: null,
    };
    const result = GameStateViewSchema.parse(waitingState);
    expect(result.status).toBe('WAITING');
    expect(result.turnPhase).toBeNull();
    expect(result.currentPlayerId).toBeNull();
  });

  it('GameStateViewSchema_parsesFullActiveState — full game state with all required fields parses successfully', () => {
    const result = GameStateViewSchema.parse(validGameState());
    expect(result.gameId).toBe('game-001');
    expect(result.status).toBe('ACTIVE');
    expect(result.turnPhase).toBe('MAIN');
    expect(result.currentPlayerId).toBe('p1');
    expect(result.player1?.playerName).toBe('Alice');
    expect(result.player2?.playerName).toBe('Bob');
    expect(result.pendingDecision).toBeNull();
  });
});

describe('GameStateViewSchema', () => {
  it('parses a full game state', () => {
    const result = GameStateViewSchema.parse(validGameState());
    expect(result.gameId).toBe('game-001');
    expect(result.status).toBe('ACTIVE');
    expect(result.turn).toBe(3);
    expect(result.player1?.playerName).toBe('Alice');
    expect(result.player2?.playerName).toBe('Bob');
    expect(result.pendingDecision).toBeNull();
  });

  it('parses a pending SEARCH_POKEMON decision for owner (options present)', () => {
    const data = {
      ...validGameState(),
      pendingDecision: {
        type: 'SEARCH_POKEMON',
        playerId: 'p1',
        options: ['xy1-1', 'bw10-1'],
      },
    };

    const result = GameStateViewSchema.parse(data);

    expect(result.pendingDecision?.type).toBe('SEARCH_POKEMON');
    expect(result.pendingDecision?.options).toEqual(['xy1-1', 'bw10-1']);
  });

  it('parses a structured pending setup decision with selection metadata', () => {
    const data = {
      ...validGameState(),
      pendingDecision: {
        type: 'CHOOSE_FIRST_PLAYER',
        playerId: 'p1',
        options: ['GO_FIRST', 'GO_SECOND'],
        minSelections: 1,
        maxSelections: 1,
        allowedValues: ['GO_FIRST', 'GO_SECOND'],
        allowedActions: ['RESOLVE_SELECTION'],
        selectionKind: 'VALUE',
        may: false,
      },
    };

    const result = GameStateViewSchema.parse(data);

    expect(result.pendingDecision?.type).toBe('CHOOSE_FIRST_PLAYER');
    expect(result.pendingDecision?.selectionKind).toBe('VALUE');
    expect(result.pendingDecision?.allowedValues).toEqual(['GO_FIRST', 'GO_SECOND']);
  });

  it('parses a pending decision for non-owner (options null)', () => {
    const data = {
      ...validGameState(),
      pendingDecision: {
        type: 'SEARCH_POKEMON',
        playerId: 'p1',
        options: null,
      },
    };

    const result = GameStateViewSchema.parse(data);

    expect(result.pendingDecision?.playerId).toBe('p1');
    expect(result.pendingDecision?.options).toBeNull();
  });

  it('parses a finished game with winner', () => {
    const data = validGameState() as { status: string; gameOver: boolean; winnerId: string | null };
    data.status = 'FINISHED';
    data.gameOver = true;
    data.winnerId = 'p1';
    const result = GameStateViewSchema.parse(data);
    expect(result.status).toBe('FINISHED');
    expect(result.gameOver).toBeTrue();
    expect(result.winnerId).toBe('p1');
  });

  it('rejects invalid status', () => {
    const data = validGameState();
    (data as any).status = 'ABANDONED';
    expect(() => GameStateViewSchema.parse(data)).toThrow();
  });

  it('rejects missing required field (player2)', () => {
    const { player2: _, ...incomplete } = validGameState();
    expect(() => GameStateViewSchema.parse(incomplete)).toThrow();
  });

  it('strips extra fields', () => {
    const data = { ...validGameState(), extra: 'garbage' };
    const result = GameStateViewSchema.parse(data);
    expect((result as any).extra).toBeUndefined();
  });
});

// ── GameEvent Schema Tests ──────────────────────────────────

describe('CardPlayedEventSchema', () => {
  it('parses valid event', () => {
    const result = CardPlayedEventSchema.parse({
      type: 'CARD_PLAYED', gameId: 'g1', playerId: 'p1', turn: 1, timestamp: '2026-06-01T00:00:00Z',
      cardId: 'xy1-1', cardName: 'Venusaur-EX',
    });
    expect(result.cardName).toBe('Venusaur-EX');
  });

  it('rejects missing cardId', () => {
    expect(() => CardPlayedEventSchema.parse({
      type: 'CARD_PLAYED', gameId: 'g1', playerId: 'p1', turn: 1, timestamp: '2026-06-01T00:00:00Z',
      cardName: 'Venusaur-EX',
    })).toThrow();
  });
});

describe('EnergyAttachedEventSchema', () => {
  it('parses valid event', () => {
    const result = EnergyAttachedEventSchema.parse({
      type: 'ENERGY_ATTACHED', gameId: 'g1', playerId: 'p1', turn: 2, timestamp: '2026-06-01T00:01:00Z',
      energyCardId: 'xy1-130', targetPokemonId: 'xy1-1',
    });
    expect(result.energyCardId).toBe('xy1-130');
  });
});

describe('EvolvedEventSchema', () => {
  it('parses valid event', () => {
    const result = EvolvedEventSchema.parse({
      type: 'EVOLVED', gameId: 'g1', playerId: 'p1', turn: 3, timestamp: '2026-06-01T00:02:00Z',
      fromCardId: 'base-1', toCardId: 'stage1-1',
    });
    expect(result.fromCardId).toBe('base-1');
    expect(result.toCardId).toBe('stage1-1');
  });
});

describe('AttackedEventSchema', () => {
  it('parses valid event', () => {
    const result = AttackedEventSchema.parse({
      type: 'ATTACKED', gameId: 'g1', playerId: 'p1', turn: 3, timestamp: '2026-06-01T00:03:00Z',
      attackerCardId: 'xy1-1', attackName: 'Vine Whip', defenderCardId: 'xy1-2',
    });
    expect(result.attackName).toBe('Vine Whip');
  });
});

describe('DamageDealtEventSchema', () => {
  it('parses valid event', () => {
    const result = DamageDealtEventSchema.parse({
      type: 'DAMAGE_DEALT', gameId: 'g1', playerId: 'p1', turn: 3, timestamp: '2026-06-01T00:03:01Z',
      targetCardId: 'xy1-2', damageAmount: 60, totalDamageCounters: 60,
    });
    expect(result.damageAmount).toBe(60);
  });

  it('rejects negative damage', () => {
    expect(() => DamageDealtEventSchema.parse({
      type: 'DAMAGE_DEALT', gameId: 'g1', playerId: 'p1', turn: 3, timestamp: '2026-06-01T00:03:01Z',
      targetCardId: 'xy1-2', damageAmount: -5, totalDamageCounters: 0,
    })).toThrow();
  });
});

describe('KnockoutEventSchema', () => {
  it('parses valid KO event', () => {
    const result = KnockoutEventSchema.parse({
      type: 'KNOCKOUT', gameId: 'g1', playerId: 'p2', turn: 4, timestamp: '2026-06-01T00:04:00Z',
      knockedOutCardId: 'xy1-1', prizesAwarded: 2,
    });
    expect(result.prizesAwarded).toBe(2);
  });

  it('rejects zero prizesAwarded', () => {
    expect(() => KnockoutEventSchema.parse({
      type: 'KNOCKOUT', gameId: 'g1', playerId: 'p2', turn: 4, timestamp: '2026-06-01T00:04:00Z',
      knockedOutCardId: 'xy1-1', prizesAwarded: 0,
    })).toThrow();
  });
});

describe('PrizeTakenEventSchema', () => {
  it('parses valid prize taken', () => {
    const result = PrizeTakenEventSchema.parse({
      type: 'PRIZE_TAKEN', gameId: 'g1', playerId: 'p1', turn: 4, timestamp: '2026-06-01T00:04:01Z',
      prizesTaken: 1, prizesRemaining: 5,
    });
    expect(result.prizesTaken).toBe(1);
    expect(result.prizesRemaining).toBe(5);
  });
});

describe('StatusAppliedEventSchema', () => {
  it('parses valid status applied', () => {
    const result = StatusAppliedEventSchema.parse({
      type: 'STATUS_APPLIED', gameId: 'g1', playerId: 'p1', turn: 3, timestamp: '2026-06-01T00:03:00Z',
      targetCardId: 'xy1-2', statusName: 'Burned',
    });
    expect(result.statusName).toBe('Burned');
  });
});

describe('TurnEndedEventSchema', () => {
  it('parses valid turn ended', () => {
    const result = TurnEndedEventSchema.parse({
      type: 'TURN_ENDED', gameId: 'g1', playerId: 'p1', turn: 3, timestamp: '2026-06-01T00:05:00Z',
      nextPlayerId: 'p2',
    });
    expect(result.nextPlayerId).toBe('p2');
  });
});

describe('GameFinishedEventSchema', () => {
  it('parses valid game finished', () => {
    const result = GameFinishedEventSchema.parse({
      type: 'GAME_FINISHED', gameId: 'g1', playerId: 'p2', turn: 10, timestamp: '2026-06-01T00:10:00Z',
      winnerId: 'p1', reason: 'All prizes taken',
    });
    expect(result.winnerId).toBe('p1');
    expect(result.reason).toBe('All prizes taken');
  });
});

describe('MulliganDeclaredEventSchema', () => {
  it('parses valid mulligan', () => {
    const result = MulliganDeclaredEventSchema.parse({
      type: 'MULLIGAN_DECLARED', gameId: 'g1', playerId: 'p1', turn: 0, timestamp: '2026-06-01T00:00:00Z',
      mulliganCount: 2,
    });
    expect(result.mulliganCount).toBe(2);
  });
});

describe('OpponentDrewExtraCardEventSchema', () => {
  it('parses valid extra draw', () => {
    const result = OpponentDrewExtraCardEventSchema.parse({
      type: 'OPPONENT_DREW_EXTRA_CARD', gameId: 'g1', playerId: 'p2', turn: 0, timestamp: '2026-06-01T00:00:01Z',
      extraCardsDrawn: 1,
    });
    expect(result.extraCardsDrawn).toBe(1);
  });
});

describe('SuddenDeathStartedEventSchema', () => {
  it('parses valid sudden death', () => {
    const result = SuddenDeathStartedEventSchema.parse({
      type: 'SUDDEN_DEATH_STARTED', gameId: 'g1', playerId: 'p1', turn: 10, timestamp: '2026-06-01T00:11:00Z',
    });
    expect(result.type).toBe('SUDDEN_DEATH_STARTED');
  });
});

// ── Discriminated Union Tests ──────────────────────────────

describe('GameEventSchema (discriminated union)', () => {
  it('parses CARD_PLAYED event', () => {
    const result = GameEventSchema.parse({
      type: 'CARD_PLAYED', gameId: 'g1', playerId: 'p1', turn: 1, timestamp: '2026-06-01T00:00:00Z',
      cardId: 'xy1-1', cardName: 'Venusaur-EX',
    });
    expect(result.type).toBe('CARD_PLAYED');
  });

  it('parses KNOCKOUT event', () => {
    const result = GameEventSchema.parse({
      type: 'KNOCKOUT', gameId: 'g1', playerId: 'p2', turn: 4, timestamp: '2026-06-01T00:04:00Z',
      knockedOutCardId: 'xy1-1', prizesAwarded: 2,
    });
    expect(result.type).toBe('KNOCKOUT');
  });

  it('parses GAME_FINISHED event', () => {
    const result = GameEventSchema.parse({
      type: 'GAME_FINISHED', gameId: 'g1', playerId: 'p2', turn: 10, timestamp: '2026-06-01T00:10:00Z',
      winnerId: 'p1', reason: 'All prizes taken',
    });
    expect(result.type).toBe('GAME_FINISHED');
  });

  it('correctly narrows the type for CARD_PLAYED', () => {
    const result = GameEventSchema.parse({
      type: 'CARD_PLAYED', gameId: 'g1', playerId: 'p1', turn: 1, timestamp: '2026-06-01T00:00:00Z',
      cardId: 'xy1-1', cardName: 'Venusaur-EX',
    });
    if (result.type === 'CARD_PLAYED') {
      expect(result.cardName).toBe('Venusaur-EX');
      // Compile-time check: result should have cardName in this branch
    } else {
      fail('Expected CARD_PLAYED type');
    }
  });

  it('correctly narrows the type for KNOCKOUT', () => {
    const result = GameEventSchema.parse({
      type: 'KNOCKOUT', gameId: 'g1', playerId: 'p2', turn: 4, timestamp: '2026-06-01T00:04:00Z',
      knockedOutCardId: 'xy1-1', prizesAwarded: 2,
    });
    if (result.type === 'KNOCKOUT') {
      expect(result.prizesAwarded).toBe(2);
      // Compile-time check: result should have prizesAwarded in this branch
    } else {
      fail('Expected KNOCKOUT type');
    }
  });

  it('rejects an event with an unknown type', () => {
    expect(() => GameEventSchema.parse({
      type: 'UNKNOWN_EVENT', gameId: 'g1', playerId: 'p1', turn: 1, timestamp: '2026-06-01T00:00:00Z',
    })).toThrow();
  });

  it('rejects event with missing type-specific required field', () => {
    // CARD_PLAYED requires cardId
    expect(() => GameEventSchema.parse({
      type: 'CARD_PLAYED', gameId: 'g1', playerId: 'p1', turn: 1, timestamp: '2026-06-01T00:00:00Z',
      // missing cardId
      cardName: 'Venusaur-EX',
    })).toThrow();
  });

  it('strips extra fields from parsed event', () => {
    const result = GameEventSchema.parse({
      type: 'TURN_ENDED', gameId: 'g1', playerId: 'p1', turn: 3, timestamp: '2026-06-01T00:05:00Z',
      nextPlayerId: 'p2', extraField: 'should be stripped',
    });
    expect((result as any).extraField).toBeUndefined();
    if (result.type === 'TURN_ENDED') {
      expect(result.nextPlayerId).toBe('p2');
    } else {
      fail('Expected TURN_ENDED type');
    }
  });

  it('parses all 13 event types successfully', () => {
    const events = [
      { type: 'CARD_PLAYED', gameId: 'g1', playerId: 'p1', turn: 1, timestamp: '2026-01-01T00:00:00Z', cardId: 'c1', cardName: 'Pikachu' },
      { type: 'ENERGY_ATTACHED', gameId: 'g1', playerId: 'p1', turn: 1, timestamp: '2026-01-01T00:00:00Z', energyCardId: 'e1', targetPokemonId: 'c1' },
      { type: 'EVOLVED', gameId: 'g1', playerId: 'p1', turn: 2, timestamp: '2026-01-01T00:00:00Z', fromCardId: 'c1', toCardId: 'c2' },
      { type: 'ATTACKED', gameId: 'g1', playerId: 'p1', turn: 2, timestamp: '2026-01-01T00:00:00Z', attackerCardId: 'c2', attackName: 'Thunder', defenderCardId: 'c3' },
      { type: 'DAMAGE_DEALT', gameId: 'g1', playerId: 'p1', turn: 2, timestamp: '2026-01-01T00:00:00Z', targetCardId: 'c3', damageAmount: 50, totalDamageCounters: 50 },
      { type: 'KNOCKOUT', gameId: 'g1', playerId: 'p1', turn: 3, timestamp: '2026-01-01T00:00:00Z', knockedOutCardId: 'c3', prizesAwarded: 1 },
      { type: 'PRIZE_TAKEN', gameId: 'g1', playerId: 'p1', turn: 3, timestamp: '2026-01-01T00:00:00Z', prizesTaken: 1, prizesRemaining: 5 },
      { type: 'STATUS_APPLIED', gameId: 'g1', playerId: 'p2', turn: 2, timestamp: '2026-01-01T00:00:00Z', targetCardId: 'c2', statusName: 'Paralyzed' },
      { type: 'TURN_ENDED', gameId: 'g1', playerId: 'p1', turn: 2, timestamp: '2026-01-01T00:00:00Z', nextPlayerId: 'p2' },
      { type: 'GAME_FINISHED', gameId: 'g1', playerId: 'p1', turn: 10, timestamp: '2026-01-01T00:00:00Z', winnerId: 'p1', reason: 'All prizes' },
      { type: 'MULLIGAN_DECLARED', gameId: 'g1', playerId: 'p1', turn: 0, timestamp: '2026-01-01T00:00:00Z', mulliganCount: 1 },
      { type: 'OPPONENT_DREW_EXTRA_CARD', gameId: 'g1', playerId: 'p1', turn: 0, timestamp: '2026-01-01T00:00:00Z', extraCardsDrawn: 1 },
      { type: 'SUDDEN_DEATH_STARTED', gameId: 'g1', playerId: 'p1', turn: 10, timestamp: '2026-01-01T00:00:00Z' },
    ];

    for (const event of events) {
      const result = GameEventSchema.parse(event);
      expect(result.type).toBe(event.type);
    }
  });
});

// ── Enum Schema Tests ──────────────────────────────────────

describe('GameStatusSchema', () => {
  it('parses all valid statuses', () => {
    for (const s of ['WAITING', 'SETUP', 'ACTIVE', 'FINISHED']) {
      expect(GameStatusSchema.parse(s)).toBe(s);
    }
  });

  it('rejects ABANDONED', () => {
    expect(() => GameStatusSchema.parse('ABANDONED')).toThrow();
  });
});

describe('TurnPhaseSchema', () => {
  it('parses BETWEEN_TURNS', () => {
    expect(TurnPhaseSchema.parse('BETWEEN_TURNS')).toBe('BETWEEN_TURNS');
  });
});

// ── Edge Case Tests ────────────────────────────────────────

describe('Edge cases', () => {
  it('rejects null where object is required', () => {
    expect(() => GameStateViewSchema.parse(null)).toThrow();
  });

  it('rejects undefined where object is required', () => {
    expect(() => GameStateViewSchema.parse(undefined)).toThrow();
  });

  it('handles empty arrays', () => {
    const data = validGameState() as { player1: { bench: unknown[]; discardPile: unknown[] }; player2: { bench: unknown[]; discardPile: unknown[] } };
    data.player1.bench = [];
    data.player1.discardPile = [];
    data.player2.bench = [];
    data.player2.discardPile = [];
    const result = GameStateViewSchema.parse(data);
    expect(result.player1?.bench).toEqual([]);
  });

  it('strips extra fields from game state', () => {
    const data = { ...validGameState(), unknownProp: 'should be removed' };
    const result = GameStateViewSchema.parse(data);
    expect((result as any).unknownProp).toBeUndefined();
  });

  it('rejects wrong type for turn (string instead of number)', () => {
    const data = validGameState();
    (data as any).turn = 'three';
    expect(() => GameStateViewSchema.parse(data)).toThrow();
  });
});
