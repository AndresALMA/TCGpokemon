package ar.edu.utn.frc.tup.piii.services;

import ar.edu.utn.frc.tup.piii.entities.CardEntity;
import ar.edu.utn.frc.tup.piii.models.Card;
import java.util.List;

/**
 * Manages the Pokémon TCG card catalog: read, search, sync, and model conversion.
 *
 * <p>Cards are sourced from the external pokemontcg.io API and cached locally in
 * PostgreSQL. Only cards belonging to the configured supported sets (xy1, bw10, sv3pt5)
 * are served. Each returned {@link Card} carries a
 * {@link ar.edu.utn.frc.tup.piii.certification.CardCertificationStatus} indicating
 * whether the card's game effects have been certified in the engine.
 */
public interface CardService {

    /**
     * Returns all cached cards that match the given optional filters.
     *
     * <p>Only cards from the configured supported sets are included.
     * All filter parameters are optional and can be combined freely.
     *
     * @param name    substring to match against the card name (case-insensitive); {@code null} = no filter
     * @param type    Pokémon energy type to filter by (e.g. "Fire", "Water"); {@code null} = no filter
     * @param rarity  exact rarity value (e.g. "Rare Holo"); {@code null} = no filter
     * @param hp      exact HP value for Pokémon cards; {@code null} = no filter
     * @param subtype card subtype (e.g. "EX", "Stage 1", "Supporter"); {@code null} = no filter
     * @param setId   set code to restrict results to (must be a supported set); {@code null} = no filter
     * @return list of matching domain {@link Card} models with certification status applied
     * @throws ar.edu.utn.frc.tup.piii.exceptions.BadRequestException if {@code setId} is provided
     *         but is not a supported set
     */
    List<Card> getAllCards(String name, String type, String rarity, Integer hp, String subtype, String setId);

    /**
     * Returns the domain model for a single card by its unique identifier.
     *
     * <p>The method checks the local database cache first. If the card is not cached,
     * it falls back to a live request to pokemontcg.io, persists the result, and returns it.
     *
     * @param id the card identifier in {@code setCode-number} format (e.g. {@code "xy1-1"})
     * @return the domain {@link Card} model with certification status applied
     * @throws ar.edu.utn.frc.tup.piii.exceptions.BadRequestException      if {@code id} is null or blank
     * @throws ar.edu.utn.frc.tup.piii.exceptions.ResourceNotFoundException if the card does not exist
     *         in the local cache and cannot be found via the external API
     */
    Card getCardById(String id);

    /**
     * Fetches all cards for every supported set from pokemontcg.io and upserts them
     * into the local database cache.
     *
     * <p>Intended to be called once at application startup via
     * {@link ar.edu.utn.frc.tup.piii.services.CardCatalogSynchronizer}.
     * Re-running it is idempotent — existing records are overwritten in place.
     *
     * @return total number of cards processed from all supported sets
     */
    int synchronizeCatalog();

    /**
     * Converts a list of JPA {@link CardEntity} instances to domain {@link Card} models,
     * applying certification status to each result.
     *
     * <p>This method must be called within an active JPA transaction, as the entity
     * collections (types, attacks, weaknesses, etc.) are loaded lazily. Callers are
     * responsible for ensuring a transactional context is present.
     *
     * @param entities the JPA entities to convert; must not be {@code null}
     * @return list of domain {@link Card} models with certification status applied,
     *         in the same order as the input list
     */
    List<Card> entitiesToCards(List<CardEntity> entities);
}
