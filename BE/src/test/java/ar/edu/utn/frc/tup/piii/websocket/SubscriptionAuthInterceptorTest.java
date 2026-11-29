package ar.edu.utn.frc.tup.piii.websocket;

import org.junit.jupiter.api.Test;
import org.springframework.messaging.Message;
import org.springframework.messaging.MessageChannel;
import org.springframework.messaging.MessagingException;
import org.springframework.messaging.simp.stomp.StompCommand;
import org.springframework.messaging.simp.stomp.StompHeaderAccessor;
import org.springframework.messaging.support.MessageBuilder;

import java.security.Principal;
import java.util.HashMap;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;

class SubscriptionAuthInterceptorTest {

    private final SubscriptionAuthInterceptor interceptor = new SubscriptionAuthInterceptor();
    private final MessageChannel channel = mock(MessageChannel.class);

    private Message<byte[]> subscribe(String destination, String principalName, String joinedGameId) {
        StompHeaderAccessor accessor = StompHeaderAccessor.create(StompCommand.SUBSCRIBE);
        accessor.setDestination(destination);
        if (principalName != null) {
            Principal principal = () -> principalName;
            accessor.setUser(principal);
        }
        Map<String, Object> attributes = new HashMap<>();
        if (joinedGameId != null) {
            attributes.put("gameId", joinedGameId);
        }
        accessor.setSessionAttributes(attributes);
        return MessageBuilder.createMessage(new byte[0], accessor.getMessageHeaders());
    }

    @Test
    void ownStateTopic_isAllowed() {
        Message<?> message = subscribe("/topic/game/g-1/state/7", "7", "g-1");
        assertThat(interceptor.preSend(message, channel)).isSameAs(message);
    }

    @Test
    void opponentStateTopic_isDenied() {
        Message<?> message = subscribe("/topic/game/g-1/state/8", "7", "g-1");
        assertThatThrownBy(() -> interceptor.preSend(message, channel))
                .isInstanceOf(MessagingException.class)
                .hasMessageContaining("another player");
    }

    @Test
    void stateTopicWithoutPrincipal_isDenied() {
        Message<?> message = subscribe("/topic/game/g-1/state/7", null, null);
        assertThatThrownBy(() -> interceptor.preSend(message, channel))
                .isInstanceOf(MessagingException.class);
    }

    @Test
    void stateTopicOfAnotherGame_isDenied() {
        Message<?> message = subscribe("/topic/game/g-2/state/7", "7", "g-1");
        assertThatThrownBy(() -> interceptor.preSend(message, channel))
                .isInstanceOf(MessagingException.class)
                .hasMessageContaining("different game");
    }

    @Test
    void eventsTopicOfJoinedGame_isAllowed() {
        Message<?> message = subscribe("/topic/game/g-1/events", "7", "g-1");
        assertThat(interceptor.preSend(message, channel)).isSameAs(message);
    }

    @Test
    void eventsTopicOfAnotherGame_isDenied() {
        Message<?> message = subscribe("/topic/game/g-2/events", "7", "g-1");
        assertThatThrownBy(() -> interceptor.preSend(message, channel))
                .isInstanceOf(MessagingException.class);
    }

    @Test
    void spectatorStateTopic_isAllowed() {
        Message<?> message = subscribe("/topic/game/g-1/state", "7", "g-1");
        assertThat(interceptor.preSend(message, channel)).isSameAs(message);
    }

    @Test
    void nonSubscribeFrames_passThrough() {
        StompHeaderAccessor accessor = StompHeaderAccessor.create(StompCommand.SEND);
        accessor.setDestination("/app/game/g-1/chat");
        Message<byte[]> message = MessageBuilder.createMessage(new byte[0], accessor.getMessageHeaders());
        assertThat(interceptor.preSend(message, channel)).isSameAs(message);
    }
}
