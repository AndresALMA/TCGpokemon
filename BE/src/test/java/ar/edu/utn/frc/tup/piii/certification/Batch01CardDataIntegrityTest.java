package ar.edu.utn.frc.tup.piii.certification;

import ar.edu.utn.frc.tup.piii.models.Attack;
import ar.edu.utn.frc.tup.piii.models.Card;
import ar.edu.utn.frc.tup.piii.models.EnergyCard;
import ar.edu.utn.frc.tup.piii.models.PokemonCard;
import ar.edu.utn.frc.tup.piii.models.WeaknessResistance;
import ar.edu.utn.frc.tup.piii.repositories.CardRepository;
import ar.edu.utn.frc.tup.piii.repositories.PokemonCardRepository;
import ar.edu.utn.frc.tup.piii.services.CardService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Named;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.stream.Stream;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Task 1 of docs/superpowers/plans/2026-06-07-batch-01-minimum-playable-core.md:
 * data-integrity evidence for the 39 Batch 01 "minimum playable core" cards
 * (10 Basic Energy + 29 vanilla Basic Pokémon).
 *
 * Each expected value below was verified against the verbatim
 * {@code source.printedText} in {@code card-certification/{xy1,bw10,sv3pt5}.json},
 * cross-checked against the plan's card table, and — for the Pokémon "type"
 * field absent from printedText — against the one-time read-only
 * api.pokemontcg.io lookups documented in V23/V25 (sv3pt5/bw10 candidates;
 * xy1 types come straight from the already-complete V2 seed).
 *
 * One assertion group per cardId via {@code @ParameterizedTest} + named
 * {@code MethodSource}, so each card's failure is individually identifiable
 * in JUnit output (per the certification design's "Test de integridad de
 * datos" evidence requirement).
 */
@SpringBootTest
@Transactional
class Batch01CardDataIntegrityTest {

    @Autowired
    private CardService cardService;

    @Autowired
    private CardRepository cardRepository;

    @Autowired
    private PokemonCardRepository pokemonCardRepository;

    @BeforeEach
    void seedCatalogIfMissing() {
        if (cardRepository.findById("xy1-132").isEmpty()) {
            Batch01CatalogFixtures.seedAll(cardRepository, pokemonCardRepository);
        }
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("expectedEnergyCards")
    void energyCardMatchesPrintedData(ExpectedEnergy expected) {
        Card card = cardService.getCardById(expected.id());

        assertThat(card.getId()).isEqualTo(expected.id());
        assertThat(card.getName()).isEqualTo(expected.name());
        assertThat(card.getSetCode()).isEqualTo(expected.setCode());
        assertThat(card.getSupertype()).isEqualTo("Energy");
        assertThat(card).isInstanceOf(EnergyCard.class);

        EnergyCard energy = (EnergyCard) card;
        assertThat(energy.getSubtypes()).containsExactly("Basic");
        assertThat(energy.getRules()).isNullOrEmpty();
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("expectedPokemonCards")
    void pokemonCardMatchesPrintedData(ExpectedPokemon expected) {
        Card card = cardService.getCardById(expected.id());

        assertThat(card.getId()).isEqualTo(expected.id());
        assertThat(card.getName()).isEqualTo(expected.name());
        assertThat(card.getSetCode()).isEqualTo(expected.setCode());
        assertThat(card.getSupertype()).isEqualTo("Pokémon");
        assertThat(card).isInstanceOf(PokemonCard.class);

        PokemonCard pokemon = (PokemonCard) card;
        assertThat(pokemon.getSubtypes()).containsExactly("Basic");
        assertThat(pokemon.getHp()).isEqualTo(expected.hp());
        assertThat(pokemon.getTypes()).containsExactlyElementsOf(expected.types());
        assertThat(pokemon.getRetreatCost()).containsExactlyElementsOf(expected.retreatCost());
        assertThat(toPairs(pokemon.getWeaknesses())).containsExactlyElementsOf(expected.weaknesses());
        assertThat(toPairs(pokemon.getResistances())).containsExactlyElementsOf(expected.resistances());

        assertThat(pokemon.getAttacks()).hasSameSizeAs(expected.attacks());
        for (int i = 0; i < expected.attacks().size(); i++) {
            ExpectedAttack expectedAttack = expected.attacks().get(i);
            Attack attack = pokemon.getAttacks().get(i);
            assertThat(attack.getName()).as("attack[%d].name for %s", i, expected.id()).isEqualTo(expectedAttack.name());
            assertThat(attack.getDamage()).as("attack[%d].damage for %s", i, expected.id()).isEqualTo(expectedAttack.damage());
            assertThat(attack.getCost()).as("attack[%d].cost for %s", i, expected.id()).containsExactlyElementsOf(expectedAttack.cost());
            assertThat(attack.getText()).as("attack[%d].text for %s — must be empty to prove vanilla", i, expected.id()).isNullOrEmpty();
        }
    }

    private static List<Pair> toPairs(List<WeaknessResistance> values) {
        return values == null ? List.of() : values.stream().map(wr -> new Pair(wr.getType(), wr.getValue())).toList();
    }

    private static Stream<Arguments> expectedEnergyCards() {
        return Stream.of(
                new ExpectedEnergy("xy1-132", "Grass Energy", "xy1"),
                new ExpectedEnergy("xy1-133", "Fire Energy", "xy1"),
                new ExpectedEnergy("xy1-134", "Water Energy", "xy1"),
                new ExpectedEnergy("xy1-135", "Lightning Energy", "xy1"),
                new ExpectedEnergy("xy1-136", "Psychic Energy", "xy1"),
                new ExpectedEnergy("xy1-137", "Fighting Energy", "xy1"),
                new ExpectedEnergy("xy1-138", "Darkness Energy", "xy1"),
                new ExpectedEnergy("xy1-139", "Metal Energy", "xy1"),
                new ExpectedEnergy("xy1-140", "Fairy Energy", "xy1"),
                new ExpectedEnergy("sv3pt5-207", "Basic Psychic Energy", "sv3pt5")
        ).map(e -> Arguments.of(Named.of(e.id() + " " + e.name(), e)));
    }

    private static Stream<Arguments> expectedPokemonCards() {
        return Stream.of(
                // --- xy1 (10) ---
                pokemon("xy1-6", "Ledyba", "xy1", 60, types("Grass"), retreat("Colorless"),
                        weak(pair("Fire", "×2")), List.of(),
                        atk("Spinning Attack", "30", "Grass", "Grass")),
                pokemon("xy1-15", "Scatterbug", "xy1", 40, types("Grass"), retreat("Colorless"),
                        weak(pair("Fire", "×2")), List.of(),
                        atk("Bug Bite", "10", "Colorless")),
                pokemon("xy1-24", "Fennekin", "xy1", 50, types("Fire"), retreat("Colorless"),
                        weak(pair("Water", "×2")), List.of(),
                        atk("Will-O-Wisp", "20", "Fire")),
                pokemon("xy1-31", "Shellder", "xy1", 60, types("Water"), retreat("Colorless"),
                        weak(pair("Grass", "×2")), List.of(),
                        atk("Rain Splash", "20", "Water", "Colorless")),
                pokemon("xy1-47", "Ekans", "xy1", 70, types("Psychic"), retreat("Colorless", "Colorless"),
                        weak(pair("Psychic", "×2")), List.of(),
                        atk("Bite", "20", "Colorless", "Colorless")),
                pokemon("xy1-49", "Spoink", "xy1", 60, types("Psychic"), retreat("Colorless"),
                        weak(pair("Psychic", "×2")), List.of(),
                        atk("Splash", "10", "Psychic")),
                pokemon("xy1-69", "Sandile", "xy1", 70, types("Darkness"), retreat("Colorless", "Colorless", "Colorless"),
                        weak(pair("Fighting", "×2")), List.of(pair("Psychic", "-20")),
                        atk("Ram", "20", "Colorless", "Colorless"),
                        atk("Darkness Fang", "50", "Darkness", "Darkness", "Colorless")),
                pokemon("xy1-83", "Honedge", "xy1", 60, types("Metal"), retreat("Colorless", "Colorless"),
                        weak(pair("Fire", "×2")), List.of(pair("Psychic", "-20")),
                        atk("Pierce", "10", "Metal")),
                pokemon("xy1-94", "Swirlix", "xy1", 60, types("Fairy"), retreat("Colorless"),
                        weak(pair("Metal", "×2")), List.of(pair("Darkness", "-20")),
                        atk("Tackle", "10", "Colorless"),
                        atk("Fairy Wind", "20", "Fairy", "Colorless")),
                pokemon("xy1-108", "Lillipup", "xy1", 50, types("Colorless"), retreat("Colorless"),
                        weak(pair("Fighting", "×2")), List.of(),
                        atk("Tackle", "10", "Colorless"),
                        atk("Bite", "20", "Colorless", "Colorless")),

                // --- bw10 (7) ---
                pokemon("bw10-6", "Karrablast", "bw10", 60, types("Grass"), retreat("Colorless"),
                        weak(pair("Fire", "×2")), List.of(),
                        atk("Peck", "20", "Colorless", "Colorless")),
                pokemon("bw10-25", "Snover", "bw10", 70, types("Water"), retreat("Colorless", "Colorless"),
                        weak(pair("Metal", "×2")), List.of(),
                        atk("Beat", "20", "Colorless", "Colorless"),
                        atk("Razor Leaf", "40", "Grass", "Grass", "Colorless")),
                pokemon("bw10-31", "Tynamo", "bw10", 30, types("Lightning"), retreat("Colorless"),
                        weak(pair("Fighting", "×2")), List.of(),
                        atk("Razor Fin", "20", "Lightning")),
                pokemon("bw10-45", "Golett", "bw10", 80, types("Psychic"), retreat("Colorless", "Colorless", "Colorless"),
                        weak(pair("Darkness", "×2")), List.of(),
                        atk("Beat", "10", "Colorless"),
                        atk("Mega Punch", "50", "Psychic", "Psychic", "Colorless")),
                pokemon("bw10-47", "Machop", "bw10", 60, types("Fighting"), retreat("Colorless", "Colorless", "Colorless"),
                        weak(pair("Psychic", "×2")), List.of(),
                        atk("Low Kick", "30", "Fighting", "Colorless")),
                pokemon("bw10-62", "Bagon", "bw10", 50, types("Dragon"), retreat("Colorless"),
                        weak(pair("Dragon", "×2")), List.of(),
                        atk("Headbutt", "10", "Colorless"),
                        atk("Dragon Claw", "20", "Fire", "Water")),
                pokemon("bw10-72", "Porygon", "bw10", 60, types("Colorless"), retreat("Colorless"),
                        weak(pair("Fighting", "×2")), List.of(),
                        atk("Tackle", "10", "Colorless")),

                // --- sv3pt5 (12) ---
                pokemon("sv3pt5-13", "Weedle", "sv3pt5", 50, types("Grass"), retreat("Colorless"),
                        weak(pair("Fire", "×2")), List.of(),
                        atk("Ram", "10", "Grass"),
                        atk("Bug Bite", "20", "Colorless", "Colorless")),
                pokemon("sv3pt5-32", "Nidoran ♂", "sv3pt5", 60, types("Darkness"), retreat("Colorless"),
                        weak(pair("Fighting", "×2")), List.of(),
                        atk("Horn Attack", "20", "Darkness")),
                pokemon("sv3pt5-43", "Oddish", "sv3pt5", 60, types("Grass"), retreat("Colorless", "Colorless"),
                        weak(pair("Fire", "×2")), List.of(),
                        atk("Razor Leaf", "20", "Colorless", "Colorless")),
                pokemon("sv3pt5-48", "Venonat", "sv3pt5", 70, types("Grass"), retreat("Colorless", "Colorless"),
                        weak(pair("Fire", "×2")), List.of(),
                        atk("Gnaw", "10", "Colorless"),
                        atk("Beam", "40", "Grass", "Colorless", "Colorless")),
                pokemon("sv3pt5-50", "Diglett", "sv3pt5", 50, types("Fighting"), retreat("Colorless"),
                        weak(pair("Grass", "×2")), List.of(),
                        atk("Headbutt Bounce", "10", "Fighting"),
                        atk("Mud-Slap", "30", "Fighting", "Fighting")),
                pokemon("sv3pt5-63", "Abra", "sv3pt5", 50, types("Psychic"), retreat("Colorless"),
                        weak(pair("Darkness", "×2")), List.of(pair("Fighting", "-30")),
                        atk("Psyshot", "20", "Psychic")),
                pokemon("sv3pt5-72", "Tentacool", "sv3pt5", 60, types("Water"), retreat("Colorless"),
                        weak(pair("Lightning", "×2")), List.of(),
                        atk("Tingle", "10", "Water"),
                        atk("Watering", "20", "Colorless", "Colorless")),
                pokemon("sv3pt5-86", "Seel", "sv3pt5", 80, types("Water"), retreat("Colorless", "Colorless"),
                        weak(pair("Lightning", "×2")), List.of(),
                        atk("Chilly", "20", "Water")),
                pokemon("sv3pt5-92", "Gastly", "sv3pt5", 50, types("Psychic"), retreat("Colorless"),
                        weak(pair("Darkness", "×2")), List.of(pair("Fighting", "-30")),
                        atk("Suffocating Gas", "20", "Psychic")),
                pokemon("sv3pt5-96", "Drowzee", "sv3pt5", 80, types("Psychic"), retreat("Colorless", "Colorless"),
                        weak(pair("Darkness", "×2")), List.of(pair("Fighting", "-30")),
                        atk("Zen Headbutt", "30", "Psychic", "Colorless")),
                pokemon("sv3pt5-116", "Horsea", "sv3pt5", 60, types("Water"), retreat("Colorless"),
                        weak(pair("Lightning", "×2")), List.of(),
                        atk("Rain Splash", "10", "Water"),
                        atk("Sharp Fin", "40", "Water", "Colorless", "Colorless")),
                pokemon("sv3pt5-147", "Dratini", "sv3pt5", 60, types("Dragon"), retreat("Colorless"),
                        List.of(), List.of(),
                        atk("Beat", "10", "Water"),
                        atk("Draconic Whip", "40", "Water", "Lightning"))
        );
    }

    private static Arguments pokemon(String id, String name, String setCode, int hp,
                                      List<String> types, List<String> retreatCost,
                                      List<Pair> weaknesses, List<Pair> resistances,
                                      ExpectedAttack... attacks) {
        ExpectedPokemon expected = new ExpectedPokemon(id, name, setCode, hp, types, retreatCost,
                weaknesses, resistances, List.of(attacks));
        return Arguments.of(Named.of(id + " " + name, expected));
    }

    private static List<String> types(String... values) {
        return List.of(values);
    }

    private static List<String> retreat(String... values) {
        return List.of(values);
    }

    private static List<Pair> weak(Pair... values) {
        return List.of(values);
    }

    private static Pair pair(String type, String value) {
        return new Pair(type, value);
    }

    private static ExpectedAttack atk(String name, String damage, String... cost) {
        return new ExpectedAttack(name, damage, List.of(cost));
    }

    private record Pair(String type, String value) {
    }

    private record ExpectedEnergy(String id, String name, String setCode) {
    }

    private record ExpectedAttack(String name, String damage, List<String> cost) {
    }

    private record ExpectedPokemon(String id, String name, String setCode, int hp,
                                    List<String> types, List<String> retreatCost,
                                    List<Pair> weaknesses, List<Pair> resistances,
                                    List<ExpectedAttack> attacks) {
    }
}
