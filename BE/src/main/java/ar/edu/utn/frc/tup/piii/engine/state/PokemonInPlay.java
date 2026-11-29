package ar.edu.utn.frc.tup.piii.engine.state;

import ar.edu.utn.frc.tup.piii.models.Card;
import ar.edu.utn.frc.tup.piii.models.TrainerCard;
import com.fasterxml.jackson.annotation.JsonIgnore;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import java.util.ArrayList;
import java.util.List;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class PokemonInPlay {
    private Card card;
    private int damageCounters;
    private List<Card> attachedEnergies = new ArrayList<>();
    /** Attached Pokémon Tools. Normally at most 1; Toolbox (bw10-41) raises the cap to 4. */
    private List<TrainerCard> attachedTools = new ArrayList<>();
    private StatusEffectSet statusConditions = new StatusEffectSet();
    private int turnsInPlay;
    /** True if this Pokémon has already used its once-per-turn ability this turn. Reset at startTurn. */
    private boolean abilityUsedThisTurn;
    /** Set by A8 effects; prevents this Pokémon from retreating until reset at startTurn. */
    private boolean cantRetreat;
    /** Set by A8 effects; prevents this Pokémon from attacking next turn. Reset at startTurn. */
    private boolean cantAttackNextTurn;
    /** Set by A8 effects; prevents using this specific attack name next turn. Cleared at startTurn once the locked attack's window has passed. */
    private String forbiddenAttackNextTurn;
    /** The turn number on which forbiddenAttackNextTurn was set; used to compute when the self-lock window has elapsed. */
    private Integer forbiddenAttackSetTurn;
    /** Set by self-boost attacks (e.g. Adrenalash); adds extra damage on this Pokémon's next attack. Cleared on use. */
    private int nextTurnAttackBoost;
    /** P-8: set by Moonblast/Barrier Attack; reduces incoming attack damage by this amount next turn. Cleared at start of this Pokémon's owner's turn. */
    private int incomingDamageReductionNextTurn;
    /** Q-1: set by Withdraw/Defensive Posture; incoming attack damage is 0 next turn (regardless of type). Cleared at startTurn. */
    private boolean preventAllIncomingDamageNextTurn;
    /** Q-7: set by Queen Press; incoming attack damage from Basic Pokémon is 0 next turn. Cleared at startTurn. */
    private boolean preventDamageFromBasicNextTurn;
    /**
     * G20 (xy1-48 Arbok, Gastro Acid): while {@code state.getTurn() <= abilitiesSuppressedUntilTurn},
     * this Pokémon has no Abilities (activated or passive). Null = not suppressed.
     */
    private Integer abilitiesSuppressedUntilTurn;

    /** Compatibility accessor for the single-tool common case: first attached Tool or null. */
    public TrainerCard getAttachedTool() {
        return attachedTools.isEmpty() ? null : attachedTools.get(0);
    }

    /** Compatibility mutator: null clears all Tools; non-null replaces them with the given Tool. */
    public void setAttachedTool(TrainerCard tool) {
        attachedTools.clear();
        if (tool != null) {
            attachedTools.add(tool);
        }
    }

    /** G20: set by Gummy Press/Sticky Jail; extra Colorless added to this Pokémon's Retreat Cost
     *  during its owner's next turn. Cleared with the opponent's-next-turn locks (clearLocks). */
    private int extraRetreatCostNextTurn;
    /** G20: set by Sticky Jail; extra Colorless added to every attack cost of this Pokémon
     *  during its owner's next turn. Cleared with the opponent's-next-turn locks (clearLocks). */
    private int extraAttackCostNextTurn;
    /** G21 (Slow-Acting Acid): damage counters placed on this Pokémon at the end of its owner's
     *  next turn. Bypasses the attack pipeline (counters, not damage — no Weakness/Resistance).
     *  Cleared when applied, or earlier if this Pokémon retreats or evolves (effects are removed). */
    private int pendingDamageCountersEndOfTurn;
    /** G27 (sv3pt5-117 Seadra, Blinding Ink): number of coins this Pokémon's player must flip
     *  before this Pokémon's attack resolves during its owner's next turn — if ANY flip is tails,
     *  the attack doesn't happen. 0 = no check. Cleared with the opponent's-next-turn locks
     *  (clearLocks), the same lifecycle as cantAttackNextTurn. */
    private int attackFailCoinFlipsNextTurn;
    /** G28 (sv3pt5-150 Mewtwo, Reflective Barrier): while {@code state.getTurn() <= } this value,
     *  any attack damage received by this Pokémon puts equal damage counters on the Attacking
     *  Pokémon (even if this Pokémon is Knocked Out). Null = no barrier; expires by turn window,
     *  no explicit clearing needed. */
    private Integer reflectiveBarrierUntilTurn;

    /**
     * G29 (sv3pt5-137 Porygon, Conversion 4): the Weakness type override applied to this Pokémon
     * while it remains in the Active Spot. When non-null, DamageCalculationHandler uses this type
     * instead of the printed Weakness type (the multiplier is unchanged).
     * Cleared on retreat (clearOnRetreat), on evolve (clearOnEvolve), and on KO (pip is discarded).
     * Format matches PokemonCard.weaknesses[*].type, e.g. "Fire", "Water", "Grass", etc.
     */
    private String weaknessTypeOverride;

    /**
     * G30 (sv3pt5-152/153/154 Antique Fossils): when non-null, this PokemonInPlay represents a
     * Trainer Item card played as a Basic Pokémon per the Antique Fossil rule text
     * ("Play this card as if it were a 60-HP Basic Colorless Pokémon").
     * The trainer card here is the original Item; it is returned to the owner's discard pile when
     * this PIP is Knocked Out — NO prizes are awarded to the opponent for this KO.
     * When null, this is a normal Pokémon PIP.
     */
    private TrainerCard fossilTrainerCard;

    /**
     * Returns true when this PIP currently behaves as an Antique Fossil played as a Pokémon:
     * the fossil trainer card is attached AND the current card is still the fossil stub (same id).
     * When the fossil evolves (e.g. Old Amber → Aerodactyl), the current card id changes and
     * fossil semantics (no-prize KO) no longer apply; if a devolve restores the stub, fossil
     * semantics apply again automatically.
     */
    @JsonIgnore
    public boolean isFossil() {
        return fossilTrainerCard != null
                && card != null
                && fossilTrainerCard.getId() != null
                && fossilTrainerCard.getId().equals(card.getId());
    }

    /**
     * G30 (sv3pt5-142 Aerodactyl, Devolution Ray): stack of previously-used evolution cards for
     * this PIP, stored in chronological order (index 0 = earliest, last index = most recent
     * evolution stage just below the current card).  Populated by ActionDispatcher.handleEvolve.
     * NOT cleared on retreat — per TCG rules, evolution cards stay with the Pokémon while it
     * remains in play. Discarded together with the Pokémon on KO (KnockoutResolver).
     * Devolution Ray removes the last entry (highest stage) and sends it to the opponent's hand.
     */
    private List<Card> evolutionStack = new ArrayList<>();
}
