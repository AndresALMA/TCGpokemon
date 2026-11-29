package ar.edu.utn.frc.tup.piii.configs;

import ar.edu.utn.frc.tup.piii.engine.GameEngine;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.SerializationFeature;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import java.time.Duration;
import org.modelmapper.ModelMapper;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.web.client.RestTemplate;

/**
 * Configuration class responsible for declaring mapping and client utility beans.
 * Defines shared mapper resources (ModelMapper, ObjectMapper), network clients
 * (RestTemplate with security interceptors), and the core GameEngine instance.
 */
@Configuration
public class MappersConfig {

    /**
     * Creates and registers a ModelMapper bean to facilitate object-to-object
     * transformations across architectural layers.
     *
     * @return a configured ModelMapper instance
     */
    @Bean
    public ModelMapper modelMapper() {
        return new ModelMapper();
    }

    /**
     * Configures a RestTemplate client for executing HTTP queries against external
     * Pokemon API endpoints. Applies connect/read timeouts and injects api-key headers.
     *
     * @param apiKey the developer API key to authenticate requests
     * @param connectTimeout the connection timeout duration
     * @param readTimeout the data read timeout duration
     * @return the configured RestTemplate client instance
     */
    @Bean
    public RestTemplate restTemplate(
            @Value("${pokemon.tcg.api-key:}") String apiKey,
            @Value("${pokemon.tcg.connect-timeout:5s}") Duration connectTimeout,
            @Value("${pokemon.tcg.read-timeout:10s}") Duration readTimeout) {
        SimpleClientHttpRequestFactory factory = new SimpleClientHttpRequestFactory();
        factory.setConnectTimeout(connectTimeout);
        factory.setReadTimeout(readTimeout);

        RestTemplate restTemplate = new RestTemplate(factory);
        if (apiKey != null && !apiKey.isBlank()) {
            restTemplate.getInterceptors().add((request, body, execution) -> {
                request.getHeaders().set("X-Api-Key", apiKey);
                return execution.execute(request, body);
            });
        }
        return restTemplate;
    }

    /**
     * Configures the Jackson ObjectMapper bean used for JSON serialization and
     * deserialization. Registers support for Java 8 date/time constructs.
     *
     * @return an ObjectMapper with JavaTimeModule registered
     */
    @Bean
    public ObjectMapper objectMapper() {
        ObjectMapper objectMapper = new ObjectMapper();
        objectMapper.registerModule(new JavaTimeModule());
        objectMapper.configure(SerializationFeature.WRITE_DATES_AS_TIMESTAMPS, false);
        return objectMapper;
    }

    /**
     * Initializes the core game mechanics state coordinator engine.
     *
     * @return the singleton instance of the GameEngine
     */
    @Bean
    public GameEngine gameEngine() {
        return new GameEngine();
    }
}

