package ar.edu.utn.frc.tup.piii.clients;

import ar.edu.utn.frc.tup.piii.configs.SupportedSetsProperties;
import ar.edu.utn.frc.tup.piii.exceptions.BadRequestException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.http.HttpStatus;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.RestTemplate;

import java.net.URI;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class PokemonTCGClientTest {

    private RestTemplate restTemplate;
    private PokemonTCGClient client;

    @BeforeEach
    void setUp() {
        restTemplate = mock(RestTemplate.class);
        SupportedSetsProperties supportedSets = new SupportedSetsProperties();
        supportedSets.setSupportedSets(List.of("xy1", "bw10", "sv3pt5"));
        client = new PokemonTCGClient(restTemplate, supportedSets);
    }

    @Test
    void getCardById_shouldMapSingleCardResponseDataObject() {
        ExternalCardDTO.SetInfoDTO setInfo = new ExternalCardDTO.SetInfoDTO();
        setInfo.setId("xy1");

        ExternalCardDTO dto = new ExternalCardDTO();
        dto.setId("xy1-1");
        dto.setName("Venusaur-EX");
        dto.setSet(setInfo);

        PokemonTCGCardResponse response = new PokemonTCGCardResponse();
        response.setData(dto);

        when(restTemplate.getForObject("https://api.pokemontcg.io/v2/cards/xy1-1", PokemonTCGCardResponse.class))
                .thenReturn(response);

        ExternalCardDTO result = client.getCardById("xy1-1");

        assertNotNull(result);
        assertEquals("xy1-1", result.getId());
        assertEquals("Venusaur-EX", result.getName());
        verify(restTemplate).getForObject("https://api.pokemontcg.io/v2/cards/xy1-1", PokemonTCGCardResponse.class);
    }

    @Test
    void getCardById_whenResponseIsNull_shouldReturnNull() {
        when(restTemplate.getForObject("https://api.pokemontcg.io/v2/cards/missing", PokemonTCGCardResponse.class))
                .thenReturn(null);

        ExternalCardDTO result = client.getCardById("missing");

        assertNull(result);
    }

    @Test
    void getCardById_whenExternalApiReturns404_shouldReturnNull() {
        when(restTemplate.getForObject("https://api.pokemontcg.io/v2/cards/missing", PokemonTCGCardResponse.class))
                .thenThrow(new HttpClientErrorException(HttpStatus.NOT_FOUND));

        ExternalCardDTO result = client.getCardById("missing");

        assertNull(result);
    }

    @Test
    void getCardById_whenExternalApiReturnsNon404_shouldRethrow() {
        when(restTemplate.getForObject("https://api.pokemontcg.io/v2/cards/error", PokemonTCGCardResponse.class))
                .thenThrow(new HttpClientErrorException(HttpStatus.BAD_GATEWAY));

        assertThrows(HttpClientErrorException.class, () -> client.getCardById("error"));
    }

    @Test
    void getCardById_whenModernSupportedSetCardIsReturned_shouldReturnCard() {
        ExternalCardDTO.SetInfoDTO setInfo = new ExternalCardDTO.SetInfoDTO();
        setInfo.setId("sv3pt5");

        ExternalCardDTO dto = new ExternalCardDTO();
        dto.setId("sv3pt5-151");
        dto.setName("Mew ex");
        dto.setSet(setInfo);

        PokemonTCGCardResponse response = new PokemonTCGCardResponse();
        response.setData(dto);

        when(restTemplate.getForObject("https://api.pokemontcg.io/v2/cards/sv3pt5-151", PokemonTCGCardResponse.class))
                .thenReturn(response);

        ExternalCardDTO result = client.getCardById("sv3pt5-151");

        assertNotNull(result);
        assertEquals("Mew ex", result.getName());
    }

    @Test
    void getCardById_whenUnsupportedSetCardIsReturned_shouldThrowBadRequest() {
        ExternalCardDTO.SetInfoDTO setInfo = new ExternalCardDTO.SetInfoDTO();
        setInfo.setId("base1");

        ExternalCardDTO dto = new ExternalCardDTO();
        dto.setId("base1-1");
        dto.setSet(setInfo);

        PokemonTCGCardResponse response = new PokemonTCGCardResponse();
        response.setData(dto);

        when(restTemplate.getForObject("https://api.pokemontcg.io/v2/cards/base1-1", PokemonTCGCardResponse.class))
                .thenReturn(response);

        BadRequestException ex = assertThrows(BadRequestException.class, () -> client.getCardById("base1-1"));

        assertTrue(ex.getMessage().contains("Allowed sets: xy1, bw10, sv3pt5"));
    }

    @Test
    void searchCards_shouldMapPagedDataListForModernSet() {
        ExternalCardDTO dto = new ExternalCardDTO();
        dto.setId("sv3pt5-151");

        PokemonTCGResponse response = new PokemonTCGResponse();
        response.setData(List.of(dto));

        when(restTemplate.getForObject(URI.create("https://api.pokemontcg.io/v2/cards?q=set.id:sv3pt5"), PokemonTCGResponse.class))
                .thenReturn(response);

        List<ExternalCardDTO> result = client.searchCards(null, null, null, null, null, "sv3pt5");

        assertEquals(1, result.size());
        assertEquals("sv3pt5-151", result.get(0).getId());
    }

    @Test
    void searchCards_whenSetIsUnsupported_shouldThrowBeforeNetwork() {
        BadRequestException ex = assertThrows(BadRequestException.class,
                () -> client.searchCards(null, null, null, null, null, "base1"));

        assertTrue(ex.getMessage().contains("Unsupported set: base1"));
    }

    @Test
    void searchCards_withoutSet_shouldFetchEveryConfiguredSet() {
        PokemonTCGResponse response = new PokemonTCGResponse();
        response.setData(List.of());
        when(restTemplate.getForObject(any(URI.class), org.mockito.ArgumentMatchers.eq(PokemonTCGResponse.class)))
                .thenReturn(response);

        client.searchCards(null, null, null, null, null, null);

        ArgumentCaptor<URI> uriCaptor = ArgumentCaptor.forClass(URI.class);
        verify(restTemplate, times(3)).getForObject(uriCaptor.capture(), org.mockito.ArgumentMatchers.eq(PokemonTCGResponse.class));
        assertEquals(List.of("q=set.id:xy1", "q=set.id:bw10", "q=set.id:sv3pt5"),
                uriCaptor.getAllValues().stream().map(URI::getQuery).toList());
    }

    @Test
    void listEndpoints_returnDataFromResponse() {
        PokemonTCGClient.PokemonTCGListResponse types = new PokemonTCGClient.PokemonTCGListResponse();
        types.setData(List.of("Fire"));
        PokemonTCGClient.PokemonTCGListResponse subtypes = new PokemonTCGClient.PokemonTCGListResponse();
        subtypes.setData(List.of("Basic"));
        PokemonTCGClient.PokemonTCGListResponse rarities = new PokemonTCGClient.PokemonTCGListResponse();
        rarities.setData(List.of("Rare"));
        when(restTemplate.getForObject("https://api.pokemontcg.io/v2/types", PokemonTCGClient.PokemonTCGListResponse.class))
                .thenReturn(types);
        when(restTemplate.getForObject("https://api.pokemontcg.io/v2/subtypes", PokemonTCGClient.PokemonTCGListResponse.class))
                .thenReturn(subtypes);
        when(restTemplate.getForObject("https://api.pokemontcg.io/v2/rarities", PokemonTCGClient.PokemonTCGListResponse.class))
                .thenReturn(rarities);

        assertEquals(List.of("Fire"), client.getTypes());
        assertEquals(List.of("Basic"), client.getSubtypes());
        assertEquals(List.of("Rare"), client.getRarities());
    }

    @Test
    void listEndpoints_nullResponse_returnsEmptyList() {
        when(restTemplate.getForObject("https://api.pokemontcg.io/v2/types", PokemonTCGClient.PokemonTCGListResponse.class))
                .thenReturn(null);
        when(restTemplate.getForObject("https://api.pokemontcg.io/v2/subtypes", PokemonTCGClient.PokemonTCGListResponse.class))
                .thenReturn(null);
        when(restTemplate.getForObject("https://api.pokemontcg.io/v2/rarities", PokemonTCGClient.PokemonTCGListResponse.class))
                .thenReturn(null);

        assertTrue(client.getTypes().isEmpty());
        assertTrue(client.getSubtypes().isEmpty());
        assertTrue(client.getRarities().isEmpty());
    }
}
