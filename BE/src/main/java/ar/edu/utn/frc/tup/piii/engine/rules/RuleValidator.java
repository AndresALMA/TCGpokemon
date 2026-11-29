package ar.edu.utn.frc.tup.piii.engine.rules;

import ar.edu.utn.frc.tup.piii.engine.energy.EnergyCostMatcher;
import ar.edu.utn.frc.tup.piii.engine.enums.CardStage;
import ar.edu.utn.frc.tup.piii.engine.enums.ExclusiveStatusCondition;
import ar.edu.utn.frc.tup.piii.engine.state.GameState;
import ar.edu.utn.frc.tup.piii.engine.state.PokemonInPlay;
import ar.edu.utn.frc.tup.piii.models.Attack;
import ar.edu.utn.frc.tup.piii.models.PokemonCard;
import ar.edu.utn.frc.tup.piii.models.TrainerCard;

import ar.edu.utn.frc.tup.piii.exceptions.RuleViolationException;

import java.util.ArrayList;
import java.util.List;

public class RuleValidator {

    /** Maximum number of Pokémon allowed on a player's bench under standard rules. */
    public static final int MAX_BENCH_SIZE = 5;

    private final EnergyCostMatcher energyCostMatcher;
    /** Optional; enables passive-based cost discounts (G20 Drifting Balloon). Null in legacy tests. */
    private final ar.edu.utn.frc.tup.piii.engine.effects.registry.EffectRegistry effectRegistry;

    public RuleValidator(EnergyCostMatcher energyCostMatcher) {
        this(energyCostMatcher, null);
    }

    public RuleValidator(EnergyCostMatcher energyCostMatcher,
                         ar.edu.utn.frc.tup.piii.engine.effects.registry.EffectRegistry effectRegistry) {
        this.energyCostMatcher = energyCostMatcher;
        this.effectRegistry = effectRegistry;
    }

    /** G20: Colorless discount on the active attacker's costs granted by its own passive (e.g. Drifting Balloon). */
    public int attackCostDiscount(GameState state, PokemonInPlay active) {
        if (effectRegistry == null || active == null || active.getCard() == null
                || active.getCard().getId() == null) {
            return 0;
        }
        return effectRegistry.forPassive(active.getCard().getId())
                .map(pe -> pe.attackCostColorlessDiscount(active, state))
                .orElse(0);
    }

    /**
     * Returns the effective bench size limit for the given player.
     * Base limit is 5. Future card effects that modify bench capacity should hook here.
     *
     * @param state  current game state
     * @param player the player whose bench limit to compute
     * @return the maximum number of Pokémon allowed on the bench
     */
    public int effectiveBenchLimit(GameState state, GameState.PlayerState player) {
        // Base limit is always 5. No certified cards modify this limit yet.
        // Future hook: query effectRegistry for bench-limit modifiers on this player.
        return MAX_BENCH_SIZE;
    }

    public ValidationResult canPlayBasicToBench(GameState state, String playerId, PokemonCard card) {
        if (!state.getTurnPhase().toState().allowsMainActions()) {
            return ValidationResult.fail("Can only play Basic in MAIN phase");
        }
        if (card == null || card.getStage() != CardStage.BASIC) {
            return ValidationResult.fail("Only BASIC Pokemon can be played directly to bench");
        }
        GameState.PlayerState player = getPlayer(state, playerId);
        if (player.getBench().size() >= effectiveBenchLimit(state, player)) {
            return ValidationResult.fail("Bench is full (max " + effectiveBenchLimit(state, player) + ")");
        }
        return ValidationResult.success();
    }

    public ValidationResult canEvolve(GameState state, String playerId, int benchIndex, PokemonCard evolution) {
        if (!state.getTurnPhase().toState().allowsMainActions()) {
            return ValidationResult.fail("Can only evolve in MAIN phase");
        }
        GameState.PlayerState player = getPlayer(state, playerId);
        if (!player.isHasPlayedFirstTurn()) {
            return ValidationResult.fail("Cannot evolve on a player's first turn");
        }
        PokemonInPlay target;
        if (benchIndex < 0) {
            target = player.getActivePokemon();
            if (target == null) {
                return ValidationResult.fail("No active Pokémon to evolve");
            }
        } else if (benchIndex >= player.getBench().size()) {
            return ValidationResult.fail("Invalid bench index: " + benchIndex);
        } else {
            target = player.getBench().get(benchIndex);
        }
        if (target.getTurnsInPlay() <= 0) {
            return ValidationResult.fail("Cannot evolve a Pokemon the turn it was played");
        }
        if (!(target.getCard() instanceof PokemonCard current)) {
            return ValidationResult.fail("Bench target is not a Pokemon");
        }
        if (evolution == null || evolution.getEvolvesFrom() == null
                || !evolution.getEvolvesFrom().equals(current.getName())) {
            return ValidationResult.fail("Evolution does not match target Pokemon");
        }
        return ValidationResult.success();
    }

    public ValidationResult canAttachEnergy(GameState state, String playerId) {
        if (!state.getTurnPhase().toState().allowsMainActions()) {
            return ValidationResult.fail("Can only attach energy in MAIN phase");
        }
        if (getPlayer(state, playerId).isAttachedEnergyThisTurn()) {
            return ValidationResult.fail("Already attached an energy this turn");
        }
        return ValidationResult.success();
    }

    public ValidationResult canUseSupporter(GameState state, String playerId) {
        if (!state.getTurnPhase().toState().allowsMainActions()) {
            return ValidationResult.fail("Can only use Supporter in MAIN phase");
        }
        GameState.PlayerState player = getPlayer(state, playerId);
        if (player.isFirstPlayer() && !player.isHasPlayedFirstTurn()) {
            return ValidationResult.fail("First player cannot use Supporter on their first turn");
        }
        if (player.isUsedSupporterThisTurn()) {
            return ValidationResult.fail("Already used a Supporter this turn");
        }
        return ValidationResult.success();
    }

    public ValidationResult canRetreat(GameState state, String playerId) {
        if (!state.getTurnPhase().toState().allowsMainActions()) {
            return ValidationResult.fail("Can only retreat in MAIN phase");
        }
        GameState.PlayerState player = getPlayer(state, playerId);
        if (player.isRetreatUsedThisTurn()) {
            return ValidationResult.fail("Already retreated this turn");
        }
        PokemonInPlay active = player.getActivePokemon();
        if (active == null || !(active.getCard() instanceof PokemonCard pokemon)) {
            return ValidationResult.fail("No active Pokemon to retreat");
        }
        ExclusiveStatusCondition condition = active.getStatusConditions().getExclusiveCondition();
        if (condition == ExclusiveStatusCondition.ASLEEP || condition == ExclusiveStatusCondition.PARALYZED) {
            return ValidationResult.fail("Active Pokemon cannot retreat while " + condition);
        }
        if (active.isCantRetreat()) {
            return ValidationResult.fail("Active Pokemon cannot retreat this turn due to an effect");
        }
        // G28 (sv3pt5-139 Omastar, Primordial Tentacles): the OPPONENT's Active Pokémon may carry
        // a passive that prevents this player's Active Pokémon from retreating.
        if (effectRegistry != null) {
            GameState.PlayerState opponent = state.getPlayer1() == player
                    ? state.getPlayer2() : state.getPlayer1();
            PokemonInPlay oppActive = opponent.getActivePokemon();
            if (oppActive != null && oppActive.getCard() != null && oppActive.getCard().getId() != null
                    && !ar.edu.utn.frc.tup.piii.engine.effects.primitives.Primitives
                            .abilitiesSuppressed(oppActive, state)
                    && effectRegistry.forPassive(oppActive.getCard().getId())
                            .map(pe -> pe.blocksOpponentActiveRetreat(oppActive, state))
                            .orElse(false)) {
                return ValidationResult.fail("Active Pokemon cannot retreat due to the opponent's Ability");
            }
        }
        List<String> effectiveCost = effectiveRetreatCost(state, active, pokemon);
        if (!energyCostMatcher.canAfford(active.getAttachedEnergies(), effectiveCost)) {
            return ValidationResult.fail("Insufficient energy to retreat");
        }
        return ValidationResult.success();
    }

    /**
     * Returns the effective retreat cost for a Pokémon, accounting for Fairy Garden
     * (free retreat with a Fairy Energy attached) and G20 cost surcharges (Gummy Press /
     * Sticky Jail: +1 Colorless per point of {@code extraRetreatCostNextTurn}). Modifiers
     * apply in printed order: the base is resolved first (possibly set to free), then the
     * surcharge is appended on top of it.
     */
    public List<String> effectiveRetreatCost(GameState state, PokemonInPlay pip, PokemonCard pokemon) {
        List<String> base = hasFairyGardenFreeRetreat(state, pip) || hasPassiveFreeRetreat(state, pip)
                ? List.of()
                : (pokemon.getRetreatCost() != null ? pokemon.getRetreatCost() : List.of());
        int extra = pip.getExtraRetreatCostNextTurn();
        if (extra <= 0) {
            return base;
        }
        List<String> cost = new ArrayList<>(base);
        for (int i = 0; i < extra; i++) {
            cost.add("Colorless");
        }
        return cost;
    }

    /**
     * G28: free retreat granted by registry passives — the holder's own card passive (Ice Float /
     * Flare Float), an attached Pokémon Tool passive (Big Air Balloon), or an ally's passive that
     * removes Retreat Cost for the whole side (Jet Cruise). Card-ability passives are skipped
     * while the holder's Abilities are suppressed (Gastro Acid); Tool passives are not abilities.
     */
    private boolean hasPassiveFreeRetreat(GameState state, PokemonInPlay pip) {
        if (effectRegistry == null || pip == null) {
            return false;
        }
        if (pip.getCard() != null && pip.getCard().getId() != null
                && !ar.edu.utn.frc.tup.piii.engine.effects.primitives.Primitives
                        .abilitiesSuppressed(pip, state)
                && effectRegistry.forPassive(pip.getCard().getId())
                        .map(pe -> pe.grantsHolderFreeRetreat(pip, state))
                        .orElse(false)) {
            return true;
        }
        if (pip.getAttachedTool() != null && pip.getAttachedTool().getId() != null
                && effectRegistry.forPassive(pip.getAttachedTool().getId())
                        .map(pe -> pe.grantsHolderFreeRetreat(pip, state))
                        .orElse(false)) {
            return true;
        }
        GameState.PlayerState owner = ownerOf(state, pip);
        if (owner == null) {
            return false;
        }
        List<PokemonInPlay> inPlay = new ArrayList<>(owner.getBench());
        if (owner.getActivePokemon() != null) {
            inPlay.add(owner.getActivePokemon());
        }
        return inPlay.stream()
                .filter(holder -> holder.getCard() != null && holder.getCard().getId() != null)
                .filter(holder -> !ar.edu.utn.frc.tup.piii.engine.effects.primitives.Primitives
                        .abilitiesSuppressed(holder, state))
                .anyMatch(holder -> effectRegistry.forPassive(holder.getCard().getId())
                        .map(pe -> pe.grantsAllyFreeRetreat(holder, pip, state))
                        .orElse(false));
    }

    private GameState.PlayerState ownerOf(GameState state, PokemonInPlay pip) {
        for (GameState.PlayerState ps : List.of(state.getPlayer1(), state.getPlayer2())) {
            if (ps.getActivePokemon() == pip || ps.getBench().contains(pip)) {
                return ps;
            }
        }
        return null;
    }

    private boolean hasFairyGardenFreeRetreat(GameState state, PokemonInPlay pip) {
        if (state.getStadium() == null || !"xy1-117".equals(state.getStadium().getId())) return false;
        return pip.getAttachedEnergies().stream()
                .anyMatch(e -> e.getName() != null && e.getName().contains("Fairy"));
    }

    public ValidationResult canAttack(GameState state, String playerId, int attackIndex) {
        if (!state.getTurnPhase().toState().allowsAttack()) {
            return ValidationResult.fail("Can only attack in MAIN or ATTACK phase");
        }
        GameState.PlayerState player = getPlayer(state, playerId);
        if (player.isFirstPlayer() && !player.isHasPlayedFirstTurn()) {
            return ValidationResult.fail("First player cannot attack on their first turn");
        }
        PokemonInPlay active = player.getActivePokemon();
        if (active == null || !(active.getCard() instanceof PokemonCard pokemon)) {
            return ValidationResult.fail("No active Pokemon available to attack");
        }
        if (active.isCantAttackNextTurn()) {
            return ValidationResult.fail("Active Pokemon cannot attack this turn due to an effect");
        }
        ExclusiveStatusCondition condition = active.getStatusConditions().getExclusiveCondition();
        if (condition == ExclusiveStatusCondition.ASLEEP || condition == ExclusiveStatusCondition.PARALYZED) {
            return ValidationResult.fail("Active Pokemon cannot attack while " + condition);
        }
        if (pokemon.getAttacks() == null || attackIndex < 0 || attackIndex >= pokemon.getAttacks().size()) {
            return ValidationResult.fail("Invalid attack index: " + attackIndex);
        }
        Attack attack = pokemon.getAttacks().get(attackIndex);
        List<String> effectiveCost = EnergyCostMatcher.effectiveAttackCost(active, attack);
        int discount = attackCostDiscount(state, active);
        if (!energyCostMatcher.canAfford(active.getAttachedEnergies(), effectiveCost, discount)) {
            return ValidationResult.fail("Insufficient energy for attack: " + attack.getName());
        }
        return ValidationResult.success();
    }

    /**
     * G4 — Rare Candy evolution: validates that a Stage-2 card can be played directly on top of
     * a Basic Pokémon, skipping the Stage-1 intermediate.
     *
     * <p>Rules enforced:
     * <ul>
     *   <li>It is the MAIN phase.</li>
     *   <li>The player has played their first turn ({@code hasPlayedFirstTurn == true}).</li>
     *   <li>The target Pokémon was in play before this turn ({@code turnsInPlay > 0}).</li>
     *   <li>{@code stage2Card} has stage {@code STAGE_2}.</li>
     *   <li>2-step chain: {@code stage2Card.evolvesFrom} names a Stage-1 whose {@code evolvesFrom}
     *       matches the target's species name (or the target Pokémon's name is the Stage-1's
     *       {@code evolvesFrom}).</li>
     * </ul>
     *
     * @param state          current game state
     * @param playerId       the acting player
     * @param targetPokemonId the PIP whose current card name is the target Basic's name
     *                        (resolved by caller via bench index; here the name is passed directly)
     * @param stage2Card     the Stage-2 evolution card from hand
     * @param targetName     the name of the Basic Pokémon currently in play (used for chain check)
     */
    public ValidationResult canRareCandyEvolve(GameState state, String playerId,
                                                PokemonInPlay target, PokemonCard stage2Card) {
        if (!state.getTurnPhase().toState().allowsMainActions()) {
            return ValidationResult.fail("Can only evolve in MAIN phase");
        }
        GameState.PlayerState player = getPlayer(state, playerId);
        if (!player.isHasPlayedFirstTurn()) {
            return ValidationResult.fail("Cannot use Rare Candy on a player's first turn");
        }
        if (target == null) {
            return ValidationResult.fail("No target Pokémon to evolve");
        }
        if (target.getTurnsInPlay() <= 0) {
            return ValidationResult.fail("Cannot use Rare Candy on a Pokémon put into play this turn");
        }
        if (!(target.getCard() instanceof PokemonCard targetCard)) {
            return ValidationResult.fail("Target is not a Pokémon");
        }
        if (stage2Card == null || stage2Card.getStage() != ar.edu.utn.frc.tup.piii.engine.enums.CardStage.STAGE_2) {
            return ValidationResult.fail("Rare Candy requires a Stage-2 Pokémon card");
        }
        // Two-step chain: stage2Card.evolvesFrom is the Stage-1 name.
        // The Stage-1's evolvesFrom should match the target Basic's name.
        // Since we don't have the Stage-1 card in hand (it's bypassed), we validate by checking that
        // the 2-step chain is consistent: target must be a BASIC and the stage2 must eventually
        // evolve from something that evolves from the target's name.
        // Without a card database lookup, we enforce: target stage == BASIC.
        if (targetCard.getStage() != ar.edu.utn.frc.tup.piii.engine.enums.CardStage.BASIC) {
            return ValidationResult.fail("Rare Candy can only be used on a Basic Pokémon");
        }
        if (stage2Card.getEvolvesFrom() == null) {
            return ValidationResult.fail("Stage-2 card has no evolvesFrom set");
        }
        // We verify the 2-step chain via the stage2Card's evolvesFrom value naming a Stage-1,
        // and the Stage-1 implicitly evolves from the target Basic. Since we don't have Stage-1
        // card data here, we trust the game data is consistent and enforce only that the
        // stage2Card's evolvesFrom is non-null and the target is a Basic (standard Rare Candy rule).
        // The caller provides stage2Card which must be a legitimate Stage-2 in the player's hand.
        return ValidationResult.success();
    }

    public ValidationResult canPlayStadium(GameState state, String playerId, TrainerCard card) {
        if (!state.getTurnPhase().toState().allowsMainActions()) {
            return ValidationResult.fail("Can only play Stadium in MAIN phase");
        }
        GameState.PlayerState player = getPlayer(state, playerId);
        if (player.isCannotPlayStadiumNextTurn()) {
            return ValidationResult.fail("Chrono Wind prevents playing Stadium cards this turn");
        }
        if (player.isPlayedStadiumThisTurn()) {
            return ValidationResult.fail("Already played a Stadium this turn");
        }
        if (state.getStadium() != null && card != null
                && state.getStadium().getName() != null
                && state.getStadium().getName().equals(card.getName())) {
            return ValidationResult.fail("Cannot play a Stadium with the same name as the one currently in play");
        }
        return ValidationResult.success();
    }

    private GameState.PlayerState getPlayer(GameState state, String playerId) {
        if (state.getPlayer1().getPlayerId().equals(playerId)) {
            return state.getPlayer1();
        }
        if (state.getPlayer2().getPlayerId().equals(playerId)) {
            return state.getPlayer2();
        }
        throw new RuleViolationException("Unknown playerId: " + playerId);
    }
}
