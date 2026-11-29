package ar.edu.utn.frc.tup.piii.certification;

import ar.edu.utn.frc.tup.piii.entities.AttackEntity;
import ar.edu.utn.frc.tup.piii.entities.EnergyCardEntity;
import ar.edu.utn.frc.tup.piii.entities.PokemonCardEntity;
import ar.edu.utn.frc.tup.piii.entities.WeaknessResistanceEntity;
import ar.edu.utn.frc.tup.piii.repositories.CardRepository;
import ar.edu.utn.frc.tup.piii.repositories.PokemonCardRepository;

import java.util.ArrayList;
import java.util.List;

/**
 * Persists the 39 Batch 01 "minimum playable core" cards (10 Basic Energy +
 * 29 vanilla Basic Pokémon, see docs/superpowers/plans/2026-06-07-batch-01-minimum-playable-core.md)
 * with their real printed data, for H2-backed {@code @SpringBootTest} classes
 * where Flyway is disabled (spring.flyway.enabled=false) and V2/V10/V23/V25
 * therefore never run.
 *
 * Data sourced from BE/src/main/resources/card-certification/{xy1,bw10,sv3pt5}.json
 * (source.printedText, verbatim) plus the same one-time read-only
 * api.pokemontcg.io "type" lookups (2026-06-07) used in V23/V25 — those
 * migrations are the canonical record of that sourcing decision.
 */
public final class Batch01CatalogFixtures {

    private Batch01CatalogFixtures() {
    }

    public static void seedAll(CardRepository cardRepository, PokemonCardRepository pokemonCardRepository) {
        cardRepository.saveAll(List.of(
                energy("xy1-132", "Grass Energy", "xy1"),
                energy("xy1-133", "Fire Energy", "xy1"),
                energy("xy1-134", "Water Energy", "xy1"),
                energy("xy1-135", "Lightning Energy", "xy1"),
                energy("xy1-136", "Psychic Energy", "xy1"),
                energy("xy1-137", "Fighting Energy", "xy1"),
                energy("xy1-138", "Darkness Energy", "xy1"),
                energy("xy1-139", "Metal Energy", "xy1"),
                energy("xy1-140", "Fairy Energy", "xy1"),
                energy("sv3pt5-207", "Basic Psychic Energy", "sv3pt5")
        ));

        pokemonCardRepository.saveAll(List.of(
                // --- xy1 (10) ---
                pokemon("xy1-6", "Ledyba", "xy1", 60, List.of("Grass"), List.of("Colorless"),
                        List.of(wr("Fire", "×2")), List.of(),
                        attack("Spinning Attack", "30", "Grass", "Grass")),
                pokemon("xy1-15", "Scatterbug", "xy1", 40, List.of("Grass"), List.of("Colorless"),
                        List.of(wr("Fire", "×2")), List.of(),
                        attack("Bug Bite", "10", "Colorless")),
                pokemon("xy1-24", "Fennekin", "xy1", 50, List.of("Fire"), List.of("Colorless"),
                        List.of(wr("Water", "×2")), List.of(),
                        attack("Will-O-Wisp", "20", "Fire")),
                pokemon("xy1-31", "Shellder", "xy1", 60, List.of("Water"), List.of("Colorless"),
                        List.of(wr("Grass", "×2")), List.of(),
                        attack("Rain Splash", "20", "Water", "Colorless")),
                pokemon("xy1-47", "Ekans", "xy1", 70, List.of("Psychic"), List.of("Colorless", "Colorless"),
                        List.of(wr("Psychic", "×2")), List.of(),
                        attack("Bite", "20", "Colorless", "Colorless")),
                pokemon("xy1-49", "Spoink", "xy1", 60, List.of("Psychic"), List.of("Colorless"),
                        List.of(wr("Psychic", "×2")), List.of(),
                        attack("Splash", "10", "Psychic")),
                pokemon("xy1-69", "Sandile", "xy1", 70, List.of("Darkness"), List.of("Colorless", "Colorless", "Colorless"),
                        List.of(wr("Fighting", "×2")), List.of(wr("Psychic", "-20")),
                        attack("Ram", "20", "Colorless", "Colorless"),
                        attack("Darkness Fang", "50", "Darkness", "Darkness", "Colorless")),
                pokemon("xy1-83", "Honedge", "xy1", 60, List.of("Metal"), List.of("Colorless", "Colorless"),
                        List.of(wr("Fire", "×2")), List.of(wr("Psychic", "-20")),
                        attack("Pierce", "10", "Metal")),
                pokemon("xy1-94", "Swirlix", "xy1", 60, List.of("Fairy"), List.of("Colorless"),
                        List.of(wr("Metal", "×2")), List.of(wr("Darkness", "-20")),
                        attack("Tackle", "10", "Colorless"),
                        attack("Fairy Wind", "20", "Fairy", "Colorless")),
                pokemon("xy1-108", "Lillipup", "xy1", 50, List.of("Colorless"), List.of("Colorless"),
                        List.of(wr("Fighting", "×2")), List.of(),
                        attack("Tackle", "10", "Colorless"),
                        attack("Bite", "20", "Colorless", "Colorless")),

                // --- bw10 (7) ---
                pokemon("bw10-6", "Karrablast", "bw10", 60, List.of("Grass"), List.of("Colorless"),
                        List.of(wr("Fire", "×2")), List.of(),
                        attack("Peck", "20", "Colorless", "Colorless")),
                pokemon("bw10-25", "Snover", "bw10", 70, List.of("Water"), List.of("Colorless", "Colorless"),
                        List.of(wr("Metal", "×2")), List.of(),
                        attack("Beat", "20", "Colorless", "Colorless"),
                        attack("Razor Leaf", "40", "Grass", "Grass", "Colorless")),
                pokemon("bw10-31", "Tynamo", "bw10", 30, List.of("Lightning"), List.of("Colorless"),
                        List.of(wr("Fighting", "×2")), List.of(),
                        attack("Razor Fin", "20", "Lightning")),
                pokemon("bw10-45", "Golett", "bw10", 80, List.of("Psychic"), List.of("Colorless", "Colorless", "Colorless"),
                        List.of(wr("Darkness", "×2")), List.of(),
                        attack("Beat", "10", "Colorless"),
                        attack("Mega Punch", "50", "Psychic", "Psychic", "Colorless")),
                pokemon("bw10-47", "Machop", "bw10", 60, List.of("Fighting"), List.of("Colorless", "Colorless", "Colorless"),
                        List.of(wr("Psychic", "×2")), List.of(),
                        attack("Low Kick", "30", "Fighting", "Colorless")),
                pokemon("bw10-62", "Bagon", "bw10", 50, List.of("Dragon"), List.of("Colorless"),
                        List.of(wr("Dragon", "×2")), List.of(),
                        attack("Headbutt", "10", "Colorless"),
                        attack("Dragon Claw", "20", "Fire", "Water")),
                pokemon("bw10-72", "Porygon", "bw10", 60, List.of("Colorless"), List.of("Colorless"),
                        List.of(wr("Fighting", "×2")), List.of(),
                        attack("Tackle", "10", "Colorless")),

                // --- sv3pt5 (12) ---
                pokemon("sv3pt5-13", "Weedle", "sv3pt5", 50, List.of("Grass"), List.of("Colorless"),
                        List.of(wr("Fire", "×2")), List.of(),
                        attack("Ram", "10", "Grass"),
                        attack("Bug Bite", "20", "Colorless", "Colorless")),
                pokemon("sv3pt5-32", "Nidoran ♂", "sv3pt5", 60, List.of("Darkness"), List.of("Colorless"),
                        List.of(wr("Fighting", "×2")), List.of(),
                        attack("Horn Attack", "20", "Darkness")),
                pokemon("sv3pt5-43", "Oddish", "sv3pt5", 60, List.of("Grass"), List.of("Colorless", "Colorless"),
                        List.of(wr("Fire", "×2")), List.of(),
                        attack("Razor Leaf", "20", "Colorless", "Colorless")),
                pokemon("sv3pt5-48", "Venonat", "sv3pt5", 70, List.of("Grass"), List.of("Colorless", "Colorless"),
                        List.of(wr("Fire", "×2")), List.of(),
                        attack("Gnaw", "10", "Colorless"),
                        attack("Beam", "40", "Grass", "Colorless", "Colorless")),
                pokemon("sv3pt5-50", "Diglett", "sv3pt5", 50, List.of("Fighting"), List.of("Colorless"),
                        List.of(wr("Grass", "×2")), List.of(),
                        attack("Headbutt Bounce", "10", "Fighting"),
                        attack("Mud-Slap", "30", "Fighting", "Fighting")),
                pokemon("sv3pt5-63", "Abra", "sv3pt5", 50, List.of("Psychic"), List.of("Colorless"),
                        List.of(wr("Darkness", "×2")), List.of(wr("Fighting", "-30")),
                        attack("Psyshot", "20", "Psychic")),
                pokemon("sv3pt5-72", "Tentacool", "sv3pt5", 60, List.of("Water"), List.of("Colorless"),
                        List.of(wr("Lightning", "×2")), List.of(),
                        attack("Tingle", "10", "Water"),
                        attack("Watering", "20", "Colorless", "Colorless")),
                pokemon("sv3pt5-86", "Seel", "sv3pt5", 80, List.of("Water"), List.of("Colorless", "Colorless"),
                        List.of(wr("Lightning", "×2")), List.of(),
                        attack("Chilly", "20", "Water")),
                pokemon("sv3pt5-92", "Gastly", "sv3pt5", 50, List.of("Psychic"), List.of("Colorless"),
                        List.of(wr("Darkness", "×2")), List.of(wr("Fighting", "-30")),
                        attack("Suffocating Gas", "20", "Psychic")),
                pokemon("sv3pt5-96", "Drowzee", "sv3pt5", 80, List.of("Psychic"), List.of("Colorless", "Colorless"),
                        List.of(wr("Darkness", "×2")), List.of(wr("Fighting", "-30")),
                        attack("Zen Headbutt", "30", "Psychic", "Colorless")),
                pokemon("sv3pt5-116", "Horsea", "sv3pt5", 60, List.of("Water"), List.of("Colorless"),
                        List.of(wr("Lightning", "×2")), List.of(),
                        attack("Rain Splash", "10", "Water"),
                        attack("Sharp Fin", "40", "Water", "Colorless", "Colorless")),
                pokemon("sv3pt5-147", "Dratini", "sv3pt5", 60, List.of("Dragon"), List.of("Colorless"),
                        List.of(), List.of(),
                        attack("Beat", "10", "Water"),
                        attack("Draconic Whip", "40", "Water", "Lightning"))
        ));
    }

    private static EnergyCardEntity energy(String id, String name, String setCode) {
        EnergyCardEntity e = new EnergyCardEntity();
        e.setId(id);
        e.setName(name);
        e.setSupertype("Energy");
        e.setSetCode(setCode);
        e.setSubtypes(List.of("Basic"));
        return e;
    }

    private static PokemonCardEntity pokemon(String id, String name, String setCode, int hp,
                                              List<String> types, List<String> retreatCost,
                                              List<WeaknessResistanceEntity> weaknesses,
                                              List<WeaknessResistanceEntity> resistances,
                                              AttackEntity... attacks) {
        PokemonCardEntity p = new PokemonCardEntity();
        p.setId(id);
        p.setName(name);
        p.setSupertype("Pokémon");
        p.setSetCode(setCode);
        p.setHp(hp);
        p.setTypes(types);
        p.setSubtypes(List.of("Basic"));
        p.setRetreatCost(retreatCost);
        p.setWeaknesses(weaknesses);
        p.setResistances(resistances);

        List<AttackEntity> attackList = new ArrayList<>(attacks.length);
        for (AttackEntity attack : attacks) {
            attack.setPokemonCard(p);
            attackList.add(attack);
        }
        p.setAttacks(attackList);
        return p;
    }

    private static AttackEntity attack(String name, String damage, String... costs) {
        AttackEntity a = new AttackEntity();
        a.setName(name);
        a.setDamage(damage);
        a.setText(null);
        a.setCost(List.of(costs));
        return a;
    }

    private static WeaknessResistanceEntity wr(String type, String value) {
        return new WeaknessResistanceEntity(type, value);
    }
}
