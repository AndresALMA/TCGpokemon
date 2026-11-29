package ar.edu.utn.frc.tup.piii.engine.actions;

/**
 * G31: activates the once-per-turn player-triggered effect of the Stadium in play
 * (e.g. sv3pt5-157 Cycling Road). selectedCardId optionally names the hand card used
 * to pay the Stadium's cost; null lets the effect auto-pick the first qualifying card.
 */
public record UseStadiumAction(
        String gameId,
        String playerId,
        String selectedCardId
) implements PlayerAction {}
