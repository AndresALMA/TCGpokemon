package ar.edu.utn.frc.tup.piii.engine.effects;

import ar.edu.utn.frc.tup.piii.engine.state.GameState;
import ar.edu.utn.frc.tup.piii.engine.state.PokemonInPlay;

public interface AbilityStrategy {
    /** Returns false if the ability cannot be used right now (e.g. already used this turn). */
    default boolean canUse(GameState state, PokemonInPlay pokemon) {
        return !pokemon.isAbilityUsedThisTurn();
    }

    void apply(AbilityContext ctx);
}
