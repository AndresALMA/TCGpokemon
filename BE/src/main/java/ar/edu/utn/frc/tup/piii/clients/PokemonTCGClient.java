package ar.edu.utn.frc.tup.piii.clients;

import ar.edu.utn.frc.tup.piii.configs.SupportedSetsProperties;
import ar.edu.utn.frc.tup.piii.exceptions.BadRequestException;
import lombok.Data;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.RestTemplate;
import org.springframework.web.util.UriComponentsBuilder;

import java.util.List;
import java.util.stream.Collectors;

@Service
public class PokemonTCGClient {

    private static final String BASE_API_URL = "https://api.pokemontcg.io/v2";
    private static final String CARDS_URL = BASE_API_URL + "/cards";

    private final RestTemplate restTemplate;
    private final SupportedSetsProperties supportedSets;

    public PokemonTCGClient(RestTemplate restTemplate, SupportedSetsProperties supportedSets) {
        this.restTemplate = restTemplate;
        this.supportedSets = supportedSets;
    }

    public List<ExternalCardDTO> searchCards(String name, String type, String rarity, Integer hp, String subtype, String setId) {
        UriComponentsBuilder builder = UriComponentsBuilder.fromUriString(CARDS_URL);

        StringBuilder query = new StringBuilder();
        if (hasText(name)) query.append("name:\"").append(name.trim()).append("*\" ");
        if (hasText(type)) query.append("types:").append(type.trim()).append(" ");
        if (hasText(rarity)) query.append("rarity:\"").append(rarity.trim()).append("\" ");
        if (hp != null) query.append("hp:").append(hp).append(" ");
        if (hasText(subtype)) query.append("subtypes:").append(subtype.trim()).append(" ");

        if (hasText(setId)) {
            appendSetFilter(query, requireSupportedSet(setId));
            return getCards(builder, query.toString().trim());
        }

        String baseQuery = query.toString();
        return supportedSets.normalizedSetIds().stream()
                .flatMap(supportedSet -> {
                    StringBuilder supportedSetQuery = new StringBuilder(baseQuery);
                    appendSetFilter(supportedSetQuery, supportedSet);
                    return getCards(builder, supportedSetQuery.toString().trim()).stream();
                })
                .collect(Collectors.toList());
    }

    private List<ExternalCardDTO> getCards(UriComponentsBuilder builder, String query) {
        PokemonTCGResponse response = restTemplate.getForObject(
                builder.replaceQueryParam("q", query.trim()).build().encode().toUri(),
                PokemonTCGResponse.class);
        return response != null ? response.getData() : List.of();
    }

    public ExternalCardDTO getCardById(String id) {
        try {
            PokemonTCGCardResponse response = restTemplate.getForObject(CARDS_URL + "/" + id, PokemonTCGCardResponse.class);
            if (response == null || response.getData() == null) {
                return null;
            }
            ExternalCardDTO card = response.getData();
            if (!isSupportedCard(card)) {
                throw new BadRequestException(
                        "Card " + id + " is unsupported. Allowed sets: "
                                + String.join(", ", supportedSets.normalizedSetIds()) + ".");
            }
            return card;
        } catch (HttpClientErrorException e) {
            if (e.getStatusCode() == HttpStatus.NOT_FOUND) {
                return null;
            }
            throw e;
        }
    }

    public List<String> getTypes() {
        PokemonTCGListResponse response = restTemplate.getForObject(BASE_API_URL + "/types", PokemonTCGListResponse.class);
        return response != null ? response.getData() : List.of();
    }

    public List<String> getSubtypes() {
        PokemonTCGListResponse response = restTemplate.getForObject(BASE_API_URL + "/subtypes", PokemonTCGListResponse.class);
        return response != null ? response.getData() : List.of();
    }

    public List<String> getRarities() {
        PokemonTCGListResponse response = restTemplate.getForObject(BASE_API_URL + "/rarities", PokemonTCGListResponse.class);
        return response != null ? response.getData() : List.of();
    }

    private boolean hasText(String value) {
        return value != null && !value.isBlank();
    }

    private void appendSetFilter(StringBuilder query, String setId) {
        query.append("set.id:").append(setId);
    }

    private String requireSupportedSet(String setId) {
        try {
            return supportedSets.requireSupported(setId);
        } catch (IllegalArgumentException e) {
            throw new BadRequestException(e.getMessage());
        }
    }

    private boolean isSupportedCard(ExternalCardDTO card) {
        return card.getSet() != null && supportedSets.isSupported(card.getSet().getId());
    }

    @Data
    public static class PokemonTCGListResponse {
        private List<String> data;
    }
}
