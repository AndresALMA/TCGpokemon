package ar.edu.utn.frc.tup.piii.configs;

import ar.edu.utn.frc.tup.piii.websocket.PlayerHandshakeHandler;
import ar.edu.utn.frc.tup.piii.websocket.SubscriptionAuthInterceptor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Configuration;
import org.springframework.messaging.simp.config.ChannelRegistration;
import org.springframework.messaging.simp.config.MessageBrokerRegistry;
import org.springframework.web.socket.config.annotation.EnableWebSocketMessageBroker;
import org.springframework.web.socket.config.annotation.StompEndpointRegistry;
import org.springframework.web.socket.config.annotation.WebSocketMessageBrokerConfigurer;

/**
 * Configuration class that sets up the WebSocket connection broker using the STOMP protocol.
 * Configures endpoints, permitted origins, handlers, and destination routing channels.
 */
@Configuration
@EnableWebSocketMessageBroker
public class WebSocketConfig implements WebSocketMessageBrokerConfigurer {

    @Value("${cors.allowed-origins:http://localhost:4200}")
    private String allowedOrigins;

    private final PlayerHandshakeHandler playerHandshakeHandler;
    private final SubscriptionAuthInterceptor subscriptionAuthInterceptor;

    /**
     * Constructs the WebSocket configuration with a customized handshake handler.
     *
     * @param playerHandshakeHandler the handshake logic coordinator that resolves player identity
     * @param subscriptionAuthInterceptor guard that rejects subscriptions to other players' topics
     */
    public WebSocketConfig(PlayerHandshakeHandler playerHandshakeHandler,
                           SubscriptionAuthInterceptor subscriptionAuthInterceptor) {
        this.playerHandshakeHandler = playerHandshakeHandler;
        this.subscriptionAuthInterceptor = subscriptionAuthInterceptor;
    }

    /**
     * Intercepts inbound STOMP frames so SUBSCRIBE destinations are validated against the
     * handshake-authenticated player (RNF-05: hidden state must not be subscribable by rivals).
     *
     * @param registration the inbound channel registration
     */
    @Override
    public void configureClientInboundChannel(ChannelRegistration registration) {
        registration.interceptors(subscriptionAuthInterceptor);
    }

    /**
     * Configures the message broker routes. Maps destination prefixes for server-bound
     * messages, user-specific private replies, and simple broker topic/queue subscriptions.
     *
     * @param config the broker registry coordinator
     */
    @Override
    public void configureMessageBroker(MessageBrokerRegistry config) {
        // /topic → public + per-player state; /queue → user-specific (errors) via /user prefix.
        config.enableSimpleBroker("/topic", "/queue");
        config.setApplicationDestinationPrefixes("/app");
        config.setUserDestinationPrefix("/user");
    }

    /**
     * Registers STOMP endpoints mapped to the "/ws" resource. Integrates the custom handshake
     * handler, configures origin filter ranges, and enables SockJS fallback options.
     *
     * @param registry the endpoint registry coordinator
     */
    @Override
    public void registerStompEndpoints(StompEndpointRegistry registry) {
        registry.addEndpoint("/ws")
                .setHandshakeHandler(playerHandshakeHandler)
                .setAllowedOriginPatterns(allowedOrigins.split(","))
                .withSockJS();
    }
}

