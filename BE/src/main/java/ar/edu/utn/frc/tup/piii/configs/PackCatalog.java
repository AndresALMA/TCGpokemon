package ar.edu.utn.frc.tup.piii.configs;

import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * In-memory catalog of booster packs available in the shop.
 * <p>
 * Pack definitions mirror the FE {@code BOOSTER_PACKS} array so that pack IDs,
 * costs, and set codes are always in sync with what the UI presents.
 */
@Component
public class PackCatalog {

    /**
     * A single booster-pack definition.
     *
     * @param id      unique pack identifier (matches FE packConfig.id)
     * @param cost    coin cost to open one pack
     * @param setCode set code used to filter cards from the card table
     * @param type    "standard" | "premium"
     */
    public record PackDefinition(String id, int cost, String setCode, String type) {}

    private static final List<PackDefinition> PACKS = List.of(
            new PackDefinition("xy-base",             500,  "xy1",      "standard"),
            new PackDefinition("plasma-blast",        500,  "bw10",     "standard"),
            new PackDefinition("scarlet-violet-151",  750,  "sv3pt5",   "standard"),
            new PackDefinition("obsidian-premium",   1200,  "mixed",    "premium")
    );

    private final Map<String, PackDefinition> index = PACKS.stream()
            .collect(Collectors.toMap(PackDefinition::id, Function.identity()));

    /**
     * Returns all pack definitions.
     */
    public List<PackDefinition> all() {
        return PACKS;
    }

    /**
     * Looks up a pack definition by its ID.
     *
     * @param packId the pack identifier
     * @return an {@link Optional} containing the definition, or empty if not found
     */
    public Optional<PackDefinition> find(String packId) {
        return Optional.ofNullable(index.get(packId));
    }
}
