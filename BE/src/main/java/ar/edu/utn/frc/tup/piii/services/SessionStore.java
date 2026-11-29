package ar.edu.utn.frc.tup.piii.services;

import ar.edu.utn.frc.tup.piii.entities.UserSessionEntity;
import ar.edu.utn.frc.tup.piii.repositories.UserSessionRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;
import java.util.UUID;

@Component
@RequiredArgsConstructor
public class SessionStore {

    private final UserSessionRepository userSessionRepository;

    public String create(Long playerId) {
        String sessionId = UUID.randomUUID().toString();
        UserSessionEntity sessionEntity = UserSessionEntity.builder()
                .sessionId(sessionId)
                .playerId(playerId)
                .createdAt(LocalDateTime.now())
                .build();
        userSessionRepository.save(sessionEntity);
        return sessionId;
    }

    public Long getPlayerId(String sessionId) {
        if (sessionId == null) {
            return null;
        }
        return userSessionRepository.findById(sessionId)
                .map(UserSessionEntity::getPlayerId)
                .orElse(null);
    }

    public void remove(String sessionId) {
        if (sessionId != null) {
            userSessionRepository.deleteById(sessionId);
        }
    }
}
