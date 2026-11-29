package ar.edu.utn.frc.tup.piii.services;

import ar.edu.utn.frc.tup.piii.websocket.ChatMessage;

import java.util.List;

/**
 * Persistence + lifecycle for in-game chat (V71). Messages are stored only while the match is
 * in progress; once a game is FINISHED its conversation is purged, so the chat is intentionally
 * gone when the match ends.
 */
public interface ChatMessageService {

    /** Stores a relayed chat message. No-op if the game is unknown or already FINISHED. */
    void persist(ChatMessage message);

    /**
     * Full chat history of a game, oldest first. Returns empty (and purges any leftover rows) when
     * the game is unknown or FINISHED, so a finished match never replays its conversation.
     */
    List<ChatMessage> history(String gameId);
}
