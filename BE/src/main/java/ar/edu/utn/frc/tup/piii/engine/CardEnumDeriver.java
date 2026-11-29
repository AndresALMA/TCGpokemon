package ar.edu.utn.frc.tup.piii.engine;

import ar.edu.utn.frc.tup.piii.engine.enums.CardStage;
import ar.edu.utn.frc.tup.piii.engine.enums.EnergyType;
import ar.edu.utn.frc.tup.piii.engine.enums.TrainerType;

import java.util.List;

/**
 * Pure utility for deriving engine enum fields from raw API subtype strings.
 * No Spring/JPA dependencies. Call this from any mapping layer.
 */
public final class CardEnumDeriver {

    private CardEnumDeriver() {}

    /**
     * Derives the evolution {@link CardStage} from the raw subtype strings
     * returned by the pokemontcg.io API.
     *
     * <p>Priority order: Stage 2 &gt; Stage 1 &gt; MEGA &gt; BASIC (default).
     *
     * @param subtypes the card's subtype list; may be {@code null}
     * @return the derived stage; {@link CardStage#BASIC} when subtypes is null or empty
     */
    public static CardStage deriveStage(List<String> subtypes) {
        if (subtypes == null) return CardStage.BASIC;
        for (String s : subtypes) {
            if (s.equalsIgnoreCase("Stage 2")) return CardStage.STAGE_2;
            if (s.equalsIgnoreCase("Stage 1")) return CardStage.STAGE_1;
            if (s.equalsIgnoreCase("MEGA"))    return CardStage.MEGA;
        }
        return CardStage.BASIC;
    }

    /**
     * Returns {@code true} if the card is an EX Pokémon, determined by either
     * the card name ending with {@code "-EX"} (case-insensitive) or the subtype
     * list containing the string {@code "EX"}.
     *
     * <p>EX cards grant two Prize cards to the opponent when knocked out,
     * so correct identification is critical for victory condition logic.
     *
     * @param name     the card's display name; may be {@code null}
     * @param subtypes the card's subtype list; may be {@code null}
     * @return {@code true} if the card is an EX Pokémon
     */
    public static boolean deriveEx(String name, List<String> subtypes) {
        if (name != null && name.toUpperCase().endsWith("-EX")) return true;
        if (subtypes != null) {
            for (String s : subtypes) {
                if (s.equalsIgnoreCase("EX")) return true;
            }
        }
        return false;
    }

    /**
     * Derives the {@link TrainerType} from raw subtype strings.
     *
     * <p>Precedence when multiple subtypes are present:
     * ACE SPEC &gt; Supporter &gt; Stadium &gt; Pokémon Tool &gt; Item (default).
     *
     * <p>Both {@code "Pokémon Tool"} (API value) and {@code "Pokemon Tool"}
     * (ASCII fallback) are accepted to guard against encoding issues in the
     * external feed.
     *
     * @param subtypes the trainer card's subtype list; may be {@code null}
     * @return the derived {@link TrainerType}; defaults to {@link TrainerType#ITEM}
     */
    public static TrainerType deriveTrainerType(List<String> subtypes) {
        if (subtypes == null) return TrainerType.ITEM;
        for (String s : subtypes) {
            if (s.equalsIgnoreCase("ACE SPEC"))                                     return TrainerType.ITEM_ACE_SPEC;
            if (s.equalsIgnoreCase("Supporter"))                                    return TrainerType.SUPPORTER;
            if (s.equalsIgnoreCase("Stadium"))                                      return TrainerType.STADIUM;
            if (s.equalsIgnoreCase("Pokémon Tool") || s.equalsIgnoreCase("Pokemon Tool")) return TrainerType.POKEMON_TOOL;
        }
        return TrainerType.ITEM;
    }

    /**
     * Derives whether an Energy card is {@link EnergyType#SPECIAL} or
     * {@link EnergyType#BASIC} from its subtype list.
     *
     * <p>Special Energies provide more than one Energy at a time or have
     * additional effects; the engine uses this distinction when enforcing
     * attachment restrictions (e.g. Froslass's Cursed Glare ability).
     *
     * @param subtypes the energy card's subtype list; may be {@code null}
     * @return {@link EnergyType#SPECIAL} if the list contains "Special";
     *         {@link EnergyType#BASIC} otherwise
     */
    public static EnergyType deriveEnergyType(List<String> subtypes) {
        if (subtypes != null) {
            for (String s : subtypes) {
                if (s.equalsIgnoreCase("Special")) return EnergyType.SPECIAL;
            }
        }
        return EnergyType.BASIC;
    }
}
