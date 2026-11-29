package ar.edu.utn.frc.tup.piii.configs;

import org.junit.jupiter.api.Test;
import org.springframework.http.HttpMethod;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestTemplate;

import java.time.Duration;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.header;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.method;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;

class MappersConfigTest {

    @Test
    void restTemplate_ShouldConfigureTimeoutsAndApiKeyHeader() {
        RestTemplate timeoutConfiguredTemplate = new MappersConfig().restTemplate(
                "", Duration.ofMillis(1500), Duration.ofMillis(2500));

        SimpleClientHttpRequestFactory factory =
                assertInstanceOf(SimpleClientHttpRequestFactory.class, timeoutConfiguredTemplate.getRequestFactory());
        assertEquals(1500, ReflectionTestUtils.getField(factory, "connectTimeout"));
        assertEquals(2500, ReflectionTestUtils.getField(factory, "readTimeout"));

        RestTemplate authenticatedTemplate = new MappersConfig().restTemplate(
                "secret-key", Duration.ofMillis(1500), Duration.ofMillis(2500));
        MockRestServiceServer server = MockRestServiceServer.bindTo(authenticatedTemplate).build();
        server.expect(method(HttpMethod.GET))
                .andExpect(header("X-Api-Key", "secret-key"))
                .andRespond(withSuccess());

        authenticatedTemplate.getForObject("https://api.pokemontcg.io/v2/cards/xy1-1", String.class);
        server.verify();
    }
}
