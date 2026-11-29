package ar.edu.utn.frc.tup.piii.engine.attack;

import ar.edu.utn.frc.tup.piii.engine.damage.DamageCalculator;
import ar.edu.utn.frc.tup.piii.engine.effects.registry.EffectRegistry;
import ar.edu.utn.frc.tup.piii.engine.energy.EnergyCostMatcher;
import ar.edu.utn.frc.tup.piii.engine.events.GameEvent;
import ar.edu.utn.frc.tup.piii.engine.events.GameEventPublisher;
import ar.edu.utn.frc.tup.piii.engine.setup.CoinFlipper;
import ar.edu.utn.frc.tup.piii.engine.state.GameState;
import ar.edu.utn.frc.tup.piii.engine.state.PokemonInPlay;
import ar.edu.utn.frc.tup.piii.engine.status.StatusEffectManager;
import ar.edu.utn.frc.tup.piii.engine.victory.KnockoutResolver;
import ar.edu.utn.frc.tup.piii.models.Attack;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.ArrayList;
import java.util.List;

@Data
@NoArgsConstructor
public class AttackContext {
    private GameState state;
    private String attackingPlayerId;
    private int attackIndex;
    private GameEventPublisher pub;
    private DamageCalculator dmgCalc;
    private StatusEffectManager statusMgr;
    private CoinFlipper coinFlipper;
    private EnergyCostMatcher energyMatcher;
    private KnockoutResolver knockoutResolver;

    private PokemonInPlay attacker;
    private PokemonInPlay defender;
    private Attack attack;
    private int baseDamage;
    /**
     * When set by a modifyDamage effect, completely replaces the value parsed from the attack card text.
     * Use for "×N" attacks where the card text encodes the coefficient, not a flat base.
     * Null means "use parsed value from attack text".
     */
    private Integer baseDamageOverride;
    /** Extra damage accumulated by modifyDamage effects (A2/A3) before DamageCalculationHandler runs. */
    private int bonusDamage;
    private int finalDamage;
    private List<GameEvent> events = new ArrayList<>();
    private boolean interrupted;
    /** Registry for passive H-B checks in Primitives status methods. Null in unit tests that omit it. */
    private EffectRegistry effectRegistry;
    /** Opponent bench slot targeted by this attack (null = opponent's Active). Set from AttackAction. */
    private Integer attackTargetBenchIndex;
    /** Second opponent bench slot for attacks that hit two Bench Pokémon simultaneously (null when unused). */
    private Integer attackSecondTargetBenchIndex;
    /** Set by A8 effects like Rock Wrecker; skips Weakness/Resistance in DamageCalculationHandler. */
    private boolean ignoreWeaknessResistance;
    /** Set by stadium effects (e.g. Shadow Circle); skips Weakness but still applies Resistance. */
    private boolean ignoreWeakness;
    /** Set by modifier effects (e.g. Shadow Punch); skips only Resistance in DamageCalculationHandler. */
    private boolean ignoreResistance;
    /**
     * Set by tool attack effects (e.g. G Booster); bypasses defender-side passive modifiers
     * (Tool and ability damage reductions) while still applying Weakness and Resistance.
     */
    private boolean piercing;
    /** Q-1 shared-coin: set by Fly and similar attacks to share one flip result between two primitives. */
    private Boolean lastCoinResult;
    /** G20: opt-in flag for "you may ..." attack effects. Copied from AttackAction; null/false = declined. */
    private Boolean optionalEffectOptIn;
    /** G20: upfront public-information selections copied from AttackAction (card IDs, target tokens, etc.). */
    private List<String> selectedCardIds;
    /**
     * Set by AttackCostPaymentHandler after payCost() runs, preventing double-execution
     * when applyAfterDamage is also wired to the same lambda (backwards-compat for unit tests
     * that call applyAfterDamage directly without running the full pipeline).
     */
    private boolean costPaid;

    public AttackContext(GameState state, String attackingPlayerId, int attackIndex, GameEventPublisher pub,
                         DamageCalculator dmgCalc, StatusEffectManager statusMgr, CoinFlipper coinFlipper,
                         EnergyCostMatcher energyMatcher, KnockoutResolver knockoutResolver) {
        this.state = state;
        this.attackingPlayerId = attackingPlayerId;
        this.attackIndex = attackIndex;
        this.pub = pub;
        this.dmgCalc = dmgCalc;
        this.statusMgr = statusMgr;
        this.coinFlipper = coinFlipper;
        this.energyMatcher = energyMatcher;
        this.knockoutResolver = knockoutResolver;
    }

    public void addBonusDamage(int amount) {
        this.bonusDamage += amount;
    }

    public void addEvent(GameEvent event) {
        if (events == null) {
            events = new ArrayList<>();
        }
        events.add(event);
        if (pub != null) {
            pub.publish(event);
        }
    }

    public void interrupt() {
        interrupted = true;
    }
}
