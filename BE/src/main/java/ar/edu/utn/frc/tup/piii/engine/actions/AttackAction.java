package ar.edu.utn.frc.tup.piii.engine.actions;

import java.util.List;

/** Executes an attack from the active Pokémon. The attackIndex is used to look up the attack in active.getCard().getAttacks().get(attackIndex). */
public record AttackAction(
        String gameId,
        String playerId,
        int attackIndex,
        /** Opponent bench slot targeted by this attack (null = opponent's Active). Used by bench-targeting attacks. */
        Integer attackTargetBenchIndex,
        /** Second opponent bench slot for attacks that hit two Bench Pokémon simultaneously (null when unused). */
        Integer attackSecondTargetBenchIndex,
        /** G20: opt-in flag for "you may ..." attack effects (e.g. Charge Dash, Fossil Clutch). Null/false = declined. */
        Boolean optionalEffectOptIn,
        /**
         * G20: upfront selections for attacks whose choice is public information and affects damage
         * or targeting (e.g. Torment's attack name, Conversion Powder's condition, Crush and Burn's
         * energy card IDs, Psypower's target tokens). Null/empty when the attack needs none.
         */
        List<String> selectedCardIds
) implements PlayerAction {

    /** Compatibility constructor for attacks without upfront selections. */
    public AttackAction(String gameId, String playerId, int attackIndex,
                        Integer attackTargetBenchIndex, Integer attackSecondTargetBenchIndex) {
        this(gameId, playerId, attackIndex, attackTargetBenchIndex, attackSecondTargetBenchIndex,
                null, null);
    }
}
