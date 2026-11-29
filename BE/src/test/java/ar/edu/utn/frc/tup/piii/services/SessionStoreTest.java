package ar.edu.utn.frc.tup.piii.services;

import ar.edu.utn.frc.tup.piii.entities.UserSessionEntity;
import ar.edu.utn.frc.tup.piii.repositories.UserSessionRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class SessionStoreTest {

    @Mock
    private UserSessionRepository userSessionRepository;

    @InjectMocks
    private SessionStore sessionStore;

    @Test
    void createSession() {
        Long playerId = 42L;
        String sessionId = sessionStore.create(playerId);

        assertNotNull(sessionId);
        verify(userSessionRepository, times(1)).save(any(UserSessionEntity.class));
    }

    @Test
    void getPlayerId() {
        String sessionId = "some-uuid";
        UserSessionEntity entity = UserSessionEntity.builder()
                .sessionId(sessionId)
                .playerId(100L)
                .build();

        when(userSessionRepository.findById(sessionId)).thenReturn(Optional.of(entity));

        Long playerId = sessionStore.getPlayerId(sessionId);
        assertEquals(100L, playerId);

        verify(userSessionRepository, times(1)).findById(sessionId);
    }

    @Test
    void getPlayerIdNullAndNotFound() {
        assertNull(sessionStore.getPlayerId(null));

        when(userSessionRepository.findById("not-found")).thenReturn(Optional.empty());
        assertNull(sessionStore.getPlayerId("not-found"));
    }

    @Test
    void removeSession() {
        sessionStore.remove("test-session");
        verify(userSessionRepository, times(1)).deleteById("test-session");

        sessionStore.remove(null);
        verify(userSessionRepository, never()).deleteById(null);
    }
}
