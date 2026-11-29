package ar.edu.utn.frc.tup.piii.dtos.pack;

/**
 * A single card result returned inside a {@link PackOpenResponse}.
 *
 * @param id               card identifier (string, e.g. "xy1-1")
 * @param name             card display name
 * @param imageUrl         URL of the card's face image
 * @param rarity           rarity label (e.g. "Common", "Rare Holo", "Ultra Rare")
 * @param quantity         total copies the player now owns (after this grant)
 * @param duplicateCredits credits awarded if the 4-copy cap was exceeded; 0 otherwise
 * @param isNew            {@code true} when the player owned 0 copies before this grant
 */
public record PackCardResult(
        String id,
        String name,
        String imageUrl,
        String rarity,
        int quantity,
        int duplicateCredits,
        boolean isNew
) {}
