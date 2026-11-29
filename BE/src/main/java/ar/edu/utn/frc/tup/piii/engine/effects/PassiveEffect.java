package ar.edu.utn.frc.tup.piii.engine.effects;

import ar.edu.utn.frc.tup.piii.engine.attack.AttackContext;
import ar.edu.utn.frc.tup.piii.engine.state.GameState;
import ar.edu.utn.frc.tup.piii.engine.state.PokemonInPlay;
import ar.edu.utn.frc.tup.piii.models.Attack;

import java.util.List;

/**
 * Hook interface for H2 passive abilities and tool modifiers that run inside the attack pipeline
 * or rule validation without any player input.
 */
public interface PassiveEffect {

    /** Extra damage added by the ATTACKER's effect (e.g. Muscle Band: +20 before W/R). */
    default int modifyAttackerBonus(AttackContext ctx) { return 0; }

    /**
     * Adjusts incoming damage received by the DEFENDER after W/R has already been applied.
     * Return the adjusted value (e.g. Hard Charm / Fur Coat: {@code damage - 20}, min 0).
     */
    default int modifyIncomingDamage(int damage, AttackContext ctx) { return damage; }

    /** True if this passive prevents the opponent from playing Item cards from hand. */
    default boolean blocksOpponentItems() { return false; }

    /**
     * Called during BETWEEN_TURNS (plan §4.6 step 5) for each active Pokémon that carries this
     * passive. Override to implement per-turn tick effects (e.g. poison-like counters from an ability).
     */
    default void processBetweenTurns(PokemonInPlay pip, GameState state) {}

    /**
     * Called when the Pokémon carrying this passive is Knocked Out by damage from an opponent's
     * attack. Runs inside PostDamageEffectHandler after KO is confirmed and after prizes are taken.
     * Default: no-op.
     */
    default void onKnockoutByOpponentAttack(PokemonInPlay pip, GameState state) {}

    /**
     * G29 (sv3pt5-68 Machamp, Guts): called BEFORE resolveKnockout when damage from an attack
     * would reduce this Pokémon's HP to 0 or below. Return {@code true} to intercept the KO:
     * the implementation must adjust {@code pip}'s damage counters so remaining HP = 10, and
     * the engine will skip {@code resolveKnockout} entirely (no prizes taken, no promotion).
     * Return {@code false} (default) to let the knockout proceed normally.
     */
    default boolean interceptFatalDamage(PokemonInPlay pip, AttackContext ctx) { return false; }

    /**
     * Called before any damage or effect from an attack is applied to the Pokémon carrying this
     * passive. Return true to cancel all incoming damage and effects from the attack (full immunity).
     * Implementations may inspect ctx to check attacker identity. Default: false (no immunity).
     */
    default boolean immuneToAttack(AttackContext ctx) { return false; }

    /**
     * Returns extra attacks granted by this passive (e.g., a Tool that adds an attack to a
     * specific Pokémon). The returned list is merged with the Pokémon's own attacks when building
     * the available-attack set. Implementations should check pip's cardId to restrict to the target
     * Pokémon. Default: empty list.
     */
    default List<Attack> getGrantedAttacks(PokemonInPlay pip) { return List.of(); }

    // ── Batch 05 hooks ────────────────────────────────────────────────────────

    /**
     * H-A: Called after damage counters are applied to the defender and before the KO check.
     * pip is the defending Pokémon. Implementors may add counters to the attacker via ctx.getAttacker().
     * Default: no-op.
     */
    default void afterDamagedByAttack(PokemonInPlay pip, AttackContext ctx) {}

    /**
     * H-B: Called before applying a special condition to {@code target}.
     * Iterate ALL of the target's player's in-play Pokémon passives. If any returns true
     * for this (holder, target, state) pair, cancel the status application.
     * Default: false (does not prevent).
     */
    default boolean preventsSpecialConditionsFor(PokemonInPlay holder, PokemonInPlay target, GameState state) { return false; }

    /**
     * H-C: Returns true when this Pokémon's ability prevents the OPPONENT from attaching
     * Special Energy from hand. Checked on the current player's opponent's Active Pokémon.
     * Default: false.
     */
    default boolean blocksOpponentSpecialEnergyAttach() { return false; }

    /**
     * H-D: Returns true if this passive (on the ATTACKER's Active Pokémon) causes attacks
     * to ignore the defender's Resistance entirely.
     * Default: false.
     */
    default boolean ignoresDefenderResistance(AttackContext ctx) { return false; }

    /**
     * H-E: Returns true if this passive suppresses Weakness for the target Pokémon.
     * Iterate ALL of the defender's player's in-play Pokémon passives; if any returns true,
     * skip the weakness multiplier.
     * Default: false.
     */
    default boolean suppressesAllyWeakness(PokemonInPlay holder, PokemonInPlay target, GameState state) { return false; }

    /**
     * S-3: Returns true if this passive (registered to the defender's Pokémon Tool) suppresses
     * the defender's own Weakness. Checked after H-E ally scan, only for the defender's tool.
     * Default: false.
     */
    default boolean suppressesHolderWeakness(AttackContext ctx) { return false; }

    /**
     * H-F: Called once when this Pokémon is played from hand onto the Bench.
     * Default: no-op.
     */
    default void onBenchPlayed(PokemonInPlay pip, GameState state, ar.edu.utn.frc.tup.piii.engine.events.GameEventPublisher pub) {}

    /**
     * H-G: Called once when this Pokémon is played as an evolution card.
     * Default: no-op.
     */
    default void onEvolvePlayed(PokemonInPlay pip, GameState state, ar.edu.utn.frc.tup.piii.engine.events.GameEventPublisher pub) {}

    /**
     * G20 (bw10-35 Drifblim, Drifting Balloon): number of Colorless units removed from this
     * Pokémon's attack costs. Checked on the attacker's Active Pokémon by RuleValidator and
     * EnergyRequirementHandler. Default: 0 (no discount).
     */
    default int attackCostColorlessDiscount(PokemonInPlay self, GameState state) { return 0; }

    /**
     * G27 (sv3pt5-104 Cubone, Cheering Bone): extra damage added to an ALLY's attack against the
     * opponent's Active Pokémon (before Weakness/Resistance). Scanned over ALL of the attacker's
     * player's in-play Pokémon; {@code holder} is the Pokémon carrying this passive and
     * {@code ctx.getAttacker()} is the ally that is attacking. Default: 0.
     */
    default int allyAttackBonus(PokemonInPlay holder, AttackContext ctx) { return 0; }

    /**
     * G20 (bw10-41 Sigilyph, Toolbox): maximum number of Pokémon Tool cards that may be attached
     * to the Pokémon carrying this passive. Default: 1 (standard rule).
     */
    default int maxToolsAllowed() { return 1; }

    // ── G28 hooks (batch 15) ─────────────────────────────────────────────────

    /**
     * G28 (sv3pt5-144 Articuno Ice Float, sv3pt5-146 Moltres Flare Float, sv3pt5-155 Big Air
     * Balloon): returns true when the Pokémon CARRYING this passive (as its own card passive or
     * as an attached Tool's passive) has no Retreat Cost. {@code holder} is the retreating
     * Pokémon. Checked by RuleValidator.effectiveRetreatCost. Default: false.
     */
    default boolean grantsHolderFreeRetreat(PokemonInPlay holder, GameState state) { return false; }

    /**
     * G28 (sv3pt5-149 Dragonite, Jet Cruise): returns true when this passive removes the Retreat
     * Cost of ALL of its owner's Pokémon in play. {@code holder} carries the passive;
     * {@code target} is the Pokémon attempting to retreat (same owner). Default: false.
     */
    default boolean grantsAllyFreeRetreat(PokemonInPlay holder, PokemonInPlay target, GameState state) { return false; }

    /**
     * G28 (sv3pt5-139 Omastar, Primordial Tentacles): returns true when this passive — checked on
     * the retreating player's OPPONENT'S Active Pokémon — prevents the opponent's Active Pokémon
     * from retreating. Default: false.
     */
    default boolean blocksOpponentActiveRetreat(PokemonInPlay holder, GameState state) { return false; }

    /**
     * G28 (sv3pt5-141 Kabutops, Ancient Way): Weakness multiplier applied to the opponent's
     * Active Pokémon instead of the standard ×2. Scanned over ALL of the attacking player's
     * in-play Pokémon; the maximum override wins. Return 0 for no override (default).
     */
    default int opponentActiveWeaknessMultiplier(PokemonInPlay holder, AttackContext ctx) { return 0; }

    // ── G30 hooks (batch 16 part 2) ──────────────────────────────────────────

    /**
     * G30 (sv3pt5-153 Antique Helix Fossil, Helical Swell): returns true when this Pokémon is in
     * the Active Spot and prevents the OPPONENT from playing Stadium cards from hand. Checked by
     * ActionDispatcher when the opponent attempts to play a STADIUM trainer card. Default: false.
     */
    default boolean blocksOpponentStadiumPlay(PokemonInPlay holder, GameState state) { return false; }
}
