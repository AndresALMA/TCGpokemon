package ar.edu.utn.frc.tup.piii.engine.energy;

import ar.edu.utn.frc.tup.piii.models.Card;
import ar.edu.utn.frc.tup.piii.models.EnergyCard;
import org.junit.jupiter.api.Named;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

import java.util.List;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class EnergyCostMatcherTest {

    private final EnergyCostMatcher matcher = new EnergyCostMatcher();

    @Test
    void canAfford_emptyCost_returnsTrue() {
        assertTrue(matcher.canAfford(List.of(energy("Fire Energy")), List.of()));
    }

    @Test
    void canAfford_fireEnergyForFireCost_returnsTrue() {
        assertTrue(matcher.canAfford(List.of(energy("Fire Energy")), List.of("Fire")));
    }

    @Test
    void canAfford_waterEnergyForFireCost_returnsFalse() {
        assertFalse(matcher.canAfford(List.of(energy("Water Energy")), List.of("Fire")));
    }

    @Test
    void canAfford_basicPrefixedEnergyName_resolvesToBareType() {
        assertTrue(matcher.canAfford(List.of(energy("Basic Psychic Energy")), List.of("Psychic")));
        assertFalse(matcher.canAfford(List.of(energy("Basic Psychic Energy")), List.of("Fire")));
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("batch01BasicEnergyPrintings")
    void canAfford_batch01BasicEnergyPrinting_resolvesToPrintedType(EnergyPrinting printing) {
        assertTrue(matcher.canAfford(List.of(energy(printing.name())), List.of(printing.energyType())),
                printing.cardId() + " must satisfy its printed energy type");

        String differentType = "Fire".equals(printing.energyType()) ? "Water" : "Fire";
        assertFalse(matcher.canAfford(List.of(energy(printing.name())), List.of(differentType)),
                printing.cardId() + " must not satisfy an unrelated specific energy type");
    }

    @Test
    void canAfford_colorlessCost_anyEnergySatisfies() {
        assertTrue(matcher.canAfford(List.of(energy("Fire Energy")), List.of("Colorless")));
        assertTrue(matcher.canAfford(List.of(energy("Water Energy")), List.of("Colorless")));
        assertTrue(matcher.canAfford(List.of(energy("Grass Energy")), List.of("Colorless")));
    }

    @Test
    void canAfford_doubleColorless_satisfiesTwoColorless() {
        assertTrue(matcher.canAfford(
                List.of(energy("Double Colorless Energy")),
                List.of("Colorless", "Colorless")));
    }

    @Test
    void canAfford_rainbow_satisfiesSpecificType() {
        assertTrue(matcher.canAfford(List.of(energy("Rainbow Energy")), List.of("Fire")));
        assertTrue(matcher.canAfford(List.of(energy("Rainbow Energy")), List.of("Psychic")));
    }

    @Test
    void canAfford_plasmaEnergy_satisfiesColorlessOnly() {
        // bw10-91 Plasma Energy provides exactly 1 Colorless
        assertTrue(matcher.canAfford(List.of(energy("Plasma Energy")), List.of("Colorless")));
        assertFalse(matcher.canAfford(List.of(energy("Plasma Energy")), List.of("Fire")));
    }

    @Test
    void canAfford_doubleColorless_doesNotSatisfySpecificCost() {
        // xy1-130 DCE provides ColorlessColorless — it can never pay a typed cost
        assertFalse(matcher.canAfford(List.of(energy("Double Colorless Energy")), List.of("Water")));
    }

    @Test
    void canAfford_specificCostNoMatch_returnsFalse() {
        assertFalse(matcher.canAfford(
                List.of(energy("Water Energy"), energy("Grass Energy")),
                List.of("Fire")));
    }

    @Test
    void canAfford_mixedFireAndColorless_consumesSpecificFirst() {
        assertTrue(matcher.canAfford(
                List.of(energy("Fire Energy"), energy("Water Energy")),
                List.of("Fire", "Colorless")));
    }

    @Test
    void canAfford_insufficientEnergyCount_returnsFalse() {
        assertFalse(matcher.canAfford(
                List.of(energy("Fire Energy")),
                List.of("Fire", "Fire")));
    }

    @Test
    void canAfford_nullCost_returnsTrue() {
        assertTrue(matcher.canAfford(List.of(energy("Fire Energy")), null));
    }

    @Test
    void canAfford_nullAttachedEnergies_handlesGracefully() {
        assertTrue(matcher.canAfford(null, List.of()));
        assertFalse(matcher.canAfford(null, List.of("Fire")));
    }

    private Card energy(String name) {
        EnergyCard card = new EnergyCard();
        card.setName(name);
        return card;
    }

    private static Stream<Arguments> batch01BasicEnergyPrintings() {
        return Stream.of(
                energyPrinting("xy1-132", "Grass Energy", "Grass"),
                energyPrinting("xy1-133", "Fire Energy", "Fire"),
                energyPrinting("xy1-134", "Water Energy", "Water"),
                energyPrinting("xy1-135", "Lightning Energy", "Lightning"),
                energyPrinting("xy1-136", "Psychic Energy", "Psychic"),
                energyPrinting("xy1-137", "Fighting Energy", "Fighting"),
                energyPrinting("xy1-138", "Darkness Energy", "Darkness"),
                energyPrinting("xy1-139", "Metal Energy", "Metal"),
                energyPrinting("xy1-140", "Fairy Energy", "Fairy"),
                energyPrinting("sv3pt5-207", "Basic Psychic Energy", "Psychic")
        );
    }

    private static Arguments energyPrinting(String cardId, String name, String energyType) {
        EnergyPrinting printing = new EnergyPrinting(cardId, name, energyType);
        return Arguments.of(Named.of(cardId + " " + name, printing));
    }

    private record EnergyPrinting(String cardId, String name, String energyType) {
    }
}
