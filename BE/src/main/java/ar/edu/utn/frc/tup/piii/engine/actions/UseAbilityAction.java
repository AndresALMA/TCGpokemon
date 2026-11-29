package ar.edu.utn.frc.tup.piii.engine.actions;

/**
 * Activates a Pokémon Ability.
 * sourceBenchIndex: -1 means the active Pokémon; 0-4 means bench slot.
 * targetBenchIndex: -1/null = opponent's active; 0-4 = opponent's bench slot (for targeted abilities).
 */
public record UseAbilityAction(
        String gameId,
        String playerId,
        int sourceBenchIndex,
        String abilityName,
        Integer targetBenchIndex
) implements PlayerAction {}
