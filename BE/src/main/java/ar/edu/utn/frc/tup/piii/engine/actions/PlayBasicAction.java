package ar.edu.utn.frc.tup.piii.engine.actions;

/** Places a Basic Pokémon from hand onto the bench. */
public record PlayBasicAction(String gameId, String playerId, int handIndex) implements PlayerAction {}
