package ar.edu.utn.frc.tup.piii.repositories;

import ar.edu.utn.frc.tup.piii.entities.PetRedeemCodeEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface PetRedeemCodeRepository extends JpaRepository<PetRedeemCodeEntity, Long> {
    Optional<PetRedeemCodeEntity> findByCode(String code);

    /**
     * Atomically claims a code: only succeeds (returns 1) if it was still unredeemed at the
     * time of the update, avoiding a race where two requests redeem the same code concurrently.
     */
    @Modifying
    @Query(value = "UPDATE pet_redeem_codes SET is_redeemed = true, redeemed_by = :playerId, " +
            "redeemed_at = CURRENT_TIMESTAMP WHERE code = :code AND is_redeemed = false",
            nativeQuery = true)
    int claim(@Param("code") String code, @Param("playerId") Long playerId);
}
