package ar.edu.utn.frc.tup.piii.engine;

import ar.edu.utn.frc.tup.piii.engine.enums.CardStage;
import ar.edu.utn.frc.tup.piii.engine.enums.EnergyType;
import ar.edu.utn.frc.tup.piii.engine.enums.TrainerType;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class CardEnumDeriverTest {

    // --- deriveStage ---

    @Test
    void deriveStage_nullSubtypes_returnsBasic() {
        assertEquals(CardStage.BASIC, CardEnumDeriver.deriveStage(null));
    }

    @Test
    void deriveStage_emptySubtypes_returnsBasic() {
        assertEquals(CardStage.BASIC, CardEnumDeriver.deriveStage(List.of()));
    }

    @Test
    void deriveStage_basicSubtype_returnsBasic() {
        assertEquals(CardStage.BASIC, CardEnumDeriver.deriveStage(List.of("Basic")));
    }

    @Test
    void deriveStage_stage1Subtype_returnsStage1() {
        assertEquals(CardStage.STAGE_1, CardEnumDeriver.deriveStage(List.of("Stage 1")));
    }

    @Test
    void deriveStage_stage2Subtype_returnsStage2() {
        assertEquals(CardStage.STAGE_2, CardEnumDeriver.deriveStage(List.of("Stage 2")));
    }

    @Test
    void deriveStage_megaSubtype_returnsMega() {
        assertEquals(CardStage.MEGA, CardEnumDeriver.deriveStage(List.of("MEGA")));
    }

    @Test
    void deriveStage_isCaseInsensitive() {
        assertEquals(CardStage.STAGE_1, CardEnumDeriver.deriveStage(List.of("stage 1")));
        assertEquals(CardStage.STAGE_2, CardEnumDeriver.deriveStage(List.of("STAGE 2")));
        assertEquals(CardStage.MEGA, CardEnumDeriver.deriveStage(List.of("mega")));
    }

    // --- deriveEx ---

    @Test
    void deriveEx_nameEndsWithDashEX_returnsTrue() {
        assertTrue(CardEnumDeriver.deriveEx("Venusaur-EX", null));
    }

    @Test
    void deriveEx_nameEndsWithLowercaseEx_returnsTrue() {
        assertTrue(CardEnumDeriver.deriveEx("Venusaur-ex", null));
    }

    @Test
    void deriveEx_subtypeContainsEX_returnsTrue() {
        assertTrue(CardEnumDeriver.deriveEx("Pikachu", List.of("EX", "Basic")));
    }

    @Test
    void deriveEx_noExIndicator_returnsFalse() {
        assertFalse(CardEnumDeriver.deriveEx("Bulbasaur", List.of("Basic")));
    }

    @Test
    void deriveEx_nullNameAndSubtypes_returnsFalse() {
        assertFalse(CardEnumDeriver.deriveEx(null, null));
    }

    // --- deriveTrainerType ---

    @Test
    void deriveTrainerType_nullSubtypes_returnsItem() {
        assertEquals(TrainerType.ITEM, CardEnumDeriver.deriveTrainerType(null));
    }

    @Test
    void deriveTrainerType_aceSpec_returnsItemAceSpec() {
        assertEquals(TrainerType.ITEM_ACE_SPEC, CardEnumDeriver.deriveTrainerType(List.of("ACE SPEC")));
    }

    @Test
    void deriveTrainerType_supporter_returnsSupporter() {
        assertEquals(TrainerType.SUPPORTER, CardEnumDeriver.deriveTrainerType(List.of("Supporter")));
    }

    @Test
    void deriveTrainerType_stadium_returnsStadium() {
        assertEquals(TrainerType.STADIUM, CardEnumDeriver.deriveTrainerType(List.of("Stadium")));
    }

    @Test
    void deriveTrainerType_pokemonTool_returnsPokemonTool() {
        assertEquals(TrainerType.POKEMON_TOOL, CardEnumDeriver.deriveTrainerType(List.of("Pokémon Tool")));
        assertEquals(TrainerType.POKEMON_TOOL, CardEnumDeriver.deriveTrainerType(List.of("Pokemon Tool")));
    }

    @Test
    void deriveTrainerType_item_returnsItem() {
        assertEquals(TrainerType.ITEM, CardEnumDeriver.deriveTrainerType(List.of("Item")));
    }

    @Test
    void deriveTrainerType_aceSpecPrioritizedOverOthers() {
        assertEquals(TrainerType.ITEM_ACE_SPEC,
                CardEnumDeriver.deriveTrainerType(List.of("ACE SPEC", "Item")));
    }

    // --- deriveEnergyType ---

    @Test
    void deriveEnergyType_nullSubtypes_returnsBasic() {
        assertEquals(EnergyType.BASIC, CardEnumDeriver.deriveEnergyType(null));
    }

    @Test
    void deriveEnergyType_basicSubtype_returnsBasic() {
        assertEquals(EnergyType.BASIC, CardEnumDeriver.deriveEnergyType(List.of("Basic")));
    }

    @Test
    void deriveEnergyType_specialSubtype_returnsSpecial() {
        assertEquals(EnergyType.SPECIAL, CardEnumDeriver.deriveEnergyType(List.of("Special")));
    }

    @Test
    void deriveEnergyType_isCaseInsensitive() {
        assertEquals(EnergyType.SPECIAL, CardEnumDeriver.deriveEnergyType(List.of("SPECIAL")));
        assertEquals(EnergyType.SPECIAL, CardEnumDeriver.deriveEnergyType(List.of("special")));
    }
}
