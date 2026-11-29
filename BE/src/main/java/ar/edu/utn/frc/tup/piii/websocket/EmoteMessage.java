package ar.edu.utn.frc.tup.piii.websocket;

/** Ephemeral pet-emote signal relayed between players (cosmetic; not part of game state). */
public record EmoteMessage(
        String gameId,
        String playerId,
        String emote
) {}
