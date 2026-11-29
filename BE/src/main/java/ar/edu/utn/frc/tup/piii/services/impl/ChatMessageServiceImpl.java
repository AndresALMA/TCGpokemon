package ar.edu.utn.frc.tup.piii.services.impl;

import ar.edu.utn.frc.tup.piii.engine.enums.GameStatus;
import ar.edu.utn.frc.tup.piii.entities.GameChatMessageEntity;
import ar.edu.utn.frc.tup.piii.entities.GameEntity;
import ar.edu.utn.frc.tup.piii.repositories.GameChatMessageRepository;
import ar.edu.utn.frc.tup.piii.repositories.GameRepository;
import ar.edu.utn.frc.tup.piii.services.ChatMessageService;
import ar.edu.utn.frc.tup.piii.websocket.ChatMessage;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Optional;

@Service
public class ChatMessageServiceImpl implements ChatMessageService {

    private final GameChatMessageRepository chatRepository;
    private final GameRepository gameRepository;

    public ChatMessageServiceImpl(GameChatMessageRepository chatRepository,
                                  GameRepository gameRepository) {
        this.chatRepository = chatRepository;
        this.gameRepository = gameRepository;
    }

    @Override
    @Transactional
    public void persist(ChatMessage message) {
        Optional<GameEntity> game = gameRepository.findByGameId(message.gameId());
        if (game.isEmpty() || game.get().getStatus() == GameStatus.FINISHED) {
            return; // Only live matches accumulate chat history.
        }
        GameChatMessageEntity entity = new GameChatMessageEntity();
        entity.setGame(game.get());
        entity.setPlayerId(parseLong(message.playerId()));
        entity.setUsername(message.username());
        entity.setText(message.text());
        entity.setSentAt(message.sentAt());
        chatRepository.save(entity);
    }

    @Override
    @Transactional
    public List<ChatMessage> history(String gameId) {
        Optional<GameEntity> game = gameRepository.findByGameId(gameId);
        if (game.isEmpty() || game.get().getStatus() == GameStatus.FINISHED) {
            // A finished (or vanished) match must not replay its conversation; purge any leftovers.
            chatRepository.deleteByGame_GameId(gameId);
            return List.of();
        }
        return chatRepository.findByGame_GameIdOrderBySentAtAsc(gameId).stream()
                .map(e -> new ChatMessage(
                        gameId,
                        e.getPlayerId() == null ? null : String.valueOf(e.getPlayerId()),
                        e.getUsername(),
                        e.getText(),
                        e.getSentAt()))
                .toList();
    }

    private Long parseLong(String value) {
        if (value == null) {
            return null;
        }
        try {
            return Long.valueOf(value);
        } catch (NumberFormatException e) {
            return null;
        }
    }
}
