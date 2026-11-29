package ar.edu.utn.frc.tup.piii.repositories;

import ar.edu.utn.frc.tup.piii.entities.CardEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.Collection;
import java.util.List;

@Repository
public interface CardRepository extends JpaRepository<CardEntity, String> {

    /**
     * Returns all cards whose {@code setCode} is in the provided collection.
     *
     * <p>Use this instead of {@link #findAll()} in any query that needs to
     * restrict results to the supported sets (xy1, bw10, sv3pt5). Filtering
     * at the database level reduces the number of entities loaded into memory
     * and, combined with {@code @BatchSize(50)} on the lazy element collections,
     * avoids the N+1 problem on type/subtype/attack collection loading.
     *
     * <p>Note: element collections (types, attacks, weaknesses, etc.) are still
     * loaded lazily via batch fetching. This method must be called inside an
     * active JPA transaction.
     *
     * @param setCodes the set codes to include (e.g. {@code ["xy1", "bw10", "sv3pt5"]})
     * @return list of matching card entities in undefined order
     */
    @Query("SELECT c FROM CardEntity c WHERE c.setCode IN :setCodes")
    List<CardEntity> findBySetCodeIn(@Param("setCodes") Collection<String> setCodes);

    /**
     * Counts the number of cards belonging to a specific set.
     *
     * @param setCode the set code to count (e.g. {@code "xy1"})
     * @return the total number of cards with that set code
     */
    long countBySetCode(String setCode);

    /**
     * Distinct Pokémon types present in the local catalog (e.g. Fire, Water).
     * Sourced from our database instead of the external pokemontcg.io API so the
     * dictionary endpoints stay available offline and never time out.
     */
    @Query(value = "SELECT DISTINCT type FROM pokemon_types ORDER BY type", nativeQuery = true)
    List<String> findDistinctTypes();

    /**
     * Distinct card subtypes across Pokémon, Trainer and Energy cards
     * (e.g. Basic, Stage 1, Supporter, Item). Read entirely from our database.
     */
    @Query(value = "SELECT subtype FROM pokemon_subtypes "
            + "UNION SELECT subtype FROM trainer_subtypes "
            + "UNION SELECT subtype FROM energy_subtypes "
            + "ORDER BY 1", nativeQuery = true)
    List<String> findDistinctSubtypes();

    /**
     * Distinct non-null card rarities present in the local catalog.
     */
    @Query(value = "SELECT DISTINCT rarity FROM cards WHERE rarity IS NOT NULL ORDER BY rarity",
            nativeQuery = true)
    List<String> findDistinctRarities();

    @Query("SELECT c.id FROM CardEntity c WHERE c.setCode IN :setCodes")
    List<String> findIdsBySetCodeIn(@Param("setCodes") Collection<String> setCodes);
}
