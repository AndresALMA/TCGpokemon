package ar.edu.utn.frc.tup.piii.models;

import ar.edu.utn.frc.tup.piii.engine.enums.CardStage;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

class PokemonCardTest {

    private PokemonCard card(List<String> subtypes, boolean ex) {
        PokemonCard c = new PokemonCard();
        c.setSubtypes(subtypes);
        c.setEx(ex);
        c.setHp(120);
        c.setStage(CardStage.BASIC);
        return c;
    }

    @Test
    @DisplayName("prizeCount - VMAX subtype returns 3")
    void prizeCount_VMAX_returns3() {
        assertEquals(3, card(List.of("VMAX"), false).prizeCount());
    }

    @Test
    @DisplayName("prizeCount - TAG TEAM subtype returns 3")
    void prizeCount_tagTeam_returns3() {
        assertEquals(3, card(List.of("TAG TEAM"), false).prizeCount());
    }

    @Test
    @DisplayName("prizeCount - V subtype returns 2")
    void prizeCount_V_returns2() {
        assertEquals(2, card(List.of("V"), false).prizeCount());
    }

    @Test
    @DisplayName("prizeCount - GX subtype returns 2")
    void prizeCount_GX_returns2() {
        assertEquals(2, card(List.of("GX"), false).prizeCount());
    }

    @Test
    @DisplayName("prizeCount - VSTAR subtype returns 2")
    void prizeCount_VSTAR_returns2() {
        assertEquals(2, card(List.of("VSTAR"), false).prizeCount());
    }

    @Test
    @DisplayName("prizeCount - ex flag true and no special subtype returns 2")
    void prizeCount_exFlag_returns2() {
        assertEquals(2, card(List.of("Basic"), true).prizeCount());
    }

    @Test
    @DisplayName("prizeCount - Basic pokemon no ex flag returns 1")
    void prizeCount_basic_returns1() {
        assertEquals(1, card(List.of("Basic"), false).prizeCount());
    }

    @Test
    @DisplayName("prizeCount - null subtypes with ex flag returns 2")
    void prizeCount_nullSubtypes_exTrue_returns2() {
        assertEquals(2, card(null, true).prizeCount());
    }

    @Test
    @DisplayName("prizeCount - null subtypes without ex returns 1")
    void prizeCount_nullSubtypes_returns1() {
        assertEquals(1, card(null, false).prizeCount());
    }
}
