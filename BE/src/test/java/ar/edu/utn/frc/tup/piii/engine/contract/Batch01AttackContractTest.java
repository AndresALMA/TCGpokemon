package ar.edu.utn.frc.tup.piii.engine.contract;

import ar.edu.utn.frc.tup.piii.engine.attack.AttackContext;
import ar.edu.utn.frc.tup.piii.engine.attack.AttackPipeline;
import ar.edu.utn.frc.tup.piii.engine.damage.DamageCalculator;
import ar.edu.utn.frc.tup.piii.engine.effects.registry.EffectRegistryFactory;
import ar.edu.utn.frc.tup.piii.engine.energy.EnergyCostMatcher;
import ar.edu.utn.frc.tup.piii.engine.enums.CardStage;
import ar.edu.utn.frc.tup.piii.engine.enums.GameStatus;
import ar.edu.utn.frc.tup.piii.engine.enums.TurnPhase;
import ar.edu.utn.frc.tup.piii.engine.events.GameEvent;
import ar.edu.utn.frc.tup.piii.engine.setup.CoinFlipper;
import ar.edu.utn.frc.tup.piii.engine.state.GameState;
import ar.edu.utn.frc.tup.piii.engine.state.PokemonInPlay;
import ar.edu.utn.frc.tup.piii.engine.status.StatusEffectManager;
import ar.edu.utn.frc.tup.piii.engine.victory.KnockoutResolver;
import ar.edu.utn.frc.tup.piii.engine.victory.VictoryConditionChecker;
import ar.edu.utn.frc.tup.piii.exceptions.RuleViolationException;
import ar.edu.utn.frc.tup.piii.models.Attack;
import ar.edu.utn.frc.tup.piii.models.Card;
import ar.edu.utn.frc.tup.piii.models.EnergyCard;
import ar.edu.utn.frc.tup.piii.models.PokemonCard;
import ar.edu.utn.frc.tup.piii.models.WeaknessResistance;
import org.junit.jupiter.api.Named;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.stream.Stream;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/**
 * Task 2/3 of docs/superpowers/plans/2026-06-07-batch-01-minimum-playable-core.md:
 * proves, via the engine's real public attack pipeline ({@link AttackPipeline} —
 * the same pipeline {@code ActionDispatcher.handleAttack} drives, wired with the
 * production {@link EffectRegistryFactory#build()} registry — none of these 41
 * attacks is registered in it, confirmed during Task 2), that every printed
 * fixed-damage attack of the 29 Batch 01 Pokémon resolves through the *generic*
 * "base damage + weakness/resistance, nothing else" path with no per-card effect:
 *
 * <ul>
 *   <li>resolves to exactly the printed base damage with the exact cost attached;</li>
 *   <li>weakness doubles it when the defender has the matching type;</li>
 *   <li>resistance subtracts the printed amount (floored at 0) — proven with a
 *       non-default {@code -30} amount, the same value V23 records for
 *       sv3pt5-63/92/96, to prove the engine reads {@code WeaknessResistance.value}
 *       rather than a hardcoded constant (see DamageCalculator fix, Task 2);</li>
 *   <li>no other state changes occur — no status conditions, no card movement,
 *       no self-damage — the negative case proving "vanilla";</li>
 *   <li>the attack cannot be declared without its full energy cost attached.</li>
 * </ul>
 *
 * One identifiable case per (cardId, attackName) — multi-attack Pokémon produce
 * one case per attack, so all 41 printed attacks are individually covered, per
 * the design's "Test de contrato" evidence requirement.
 */
class Batch01AttackContractTest {

    private static final String GAME_ID = "batch01-contract";
    private static final String ATTACKER_ID = "attacker";
    private static final String DEFENDER_ID = "defender";
    private static final int DUMMY_DEFENDER_HP = 250; // > any possible damage here (max 50 doubled = 100): never KOs
    private static final String NON_DEFAULT_RESISTANCE = "-30"; // proves printed-amount parsing, not the 20 default

    @ParameterizedTest(name = "{0}")
    @MethodSource("attackContractCases")
    void attackResolvesAsGenericFixedDamage(AttackCase c) {
        // 1) precondition + base case: full printed cost attached, neutral defender -> exactly printed base damage
        GameState neutral = scenario(c, neutralDefender(), fullCost(c));
        PokemonInPlay attacker = neutral.getPlayer1().getActivePokemon();
        PokemonInPlay defender = neutral.getPlayer2().getActivePokemon();
        AttackContext base = execute(neutral);

        assertThat(base.isInterrupted()).as("%s: chain must not be interrupted", c.label()).isFalse();
        assertThat(base.getFinalDamage()).as("%s: base damage on a neutral defender", c.label()).isEqualTo(c.damage());
        assertThat(defender.getDamageCounters()).as("%s: damage counters from base damage", c.label()).isEqualTo(c.damage() / 10);

        // 2) weakness doubles the printed base damage
        AttackContext weak = execute(scenario(c, weakDefender(c.attackerType()), fullCost(c)));
        assertThat(weak.getFinalDamage()).as("%s: weakness doubles base damage", c.label()).isEqualTo(c.damage() * 2);

        // 3) resistance subtracts the *printed* amount (here -30, not the 20 default), floored at 0
        AttackContext resisted = execute(scenario(c, resistantDefender(c.attackerType(), NON_DEFAULT_RESISTANCE), fullCost(c)));
        assertThat(resisted.getFinalDamage()).as("%s: resistance subtracts the printed amount, floored at 0", c.label())
                .isEqualTo(Math.max(0, c.damage() - 30));

        // 4) no other state changes — the negative case proving "vanilla"
        assertThat(attacker.getDamageCounters()).as("%s: must not self-damage", c.label()).isZero();
        assertThat(attacker.getStatusConditions().hasAnyCondition()).as("%s: must not apply status to self", c.label()).isFalse();
        assertThat(defender.getStatusConditions().hasAnyCondition()).as("%s: must not apply status to defender", c.label()).isFalse();
        assertThat(attacker.getAttachedEnergies()).as("%s: must not discard/move energy", c.label()).hasSize(c.cost().size());
        assertThat(neutral.getPlayer1().getHand()).as("%s: must not move attacker's cards", c.label()).isEmpty();
        assertThat(neutral.getPlayer1().getDiscardPile()).as("%s: must not discard attacker's cards", c.label()).isEmpty();
        assertThat(neutral.getPlayer1().getBench()).as("%s: must not move attacker's bench", c.label()).isEmpty();
        assertThat(neutral.getPlayer2().getDiscardPile()).as("%s: must not discard defender's cards", c.label()).isEmpty();
        assertThat(neutral.getPlayer2().getBench()).as("%s: must not move defender's bench", c.label()).isEmpty();
        assertThat(neutral.getPlayer1().getPrizeCards()).as("%s: must not award prizes (no KO at this HP)", c.label()).isEmpty();

        // 5) cannot be declared without its full printed energy cost attached
        assertThatThrownBy(() -> execute(scenario(c, neutralDefender(), List.of())))
                .as("%s: must require its full printed energy cost", c.label())
                .isInstanceOf(RuleViolationException.class);
    }

    // ── Pipeline execution — the engine's real public attack pipeline ───────

    private AttackContext execute(GameState state) {
        List<GameEvent> events = new ArrayList<>();
        CoinFlipper coinFlipper = new CoinFlipper();
        AttackContext ctx = new AttackContext(state, ATTACKER_ID, 0, events::add,
                new DamageCalculator(), new StatusEffectManager(coinFlipper), coinFlipper,
                new EnergyCostMatcher(), new KnockoutResolver(new VictoryConditionChecker()));
        return new AttackPipeline(EffectRegistryFactory.build()).execute(ctx);
    }

    // ── Scenario / state builders ────────────────────────────────────────────

    private GameState scenario(AttackCase c, PokemonCard defenderCard, List<Card> attackerEnergies) {
        GameState state = new GameState();
        state.setGameId(GAME_ID);
        state.setStatus(GameStatus.ACTIVE);
        state.setTurnPhase(TurnPhase.MAIN);
        state.setTurn(3);
        state.setCurrentPlayerId(ATTACKER_ID);
        state.setRngSeed(1L);
        state.setPlayer1(player(ATTACKER_ID, attackerCard(c), attackerEnergies));
        state.setPlayer2(player(DEFENDER_ID, defenderCard, List.of()));
        return state;
    }

    private GameState.PlayerState player(String playerId, PokemonCard activeCard, List<Card> energies) {
        GameState.PlayerState p = new GameState.PlayerState();
        p.setPlayerId(playerId);
        p.setHand(new ArrayList<>());
        p.setDeck(new ArrayList<>());
        p.setDiscardPile(new ArrayList<>());
        p.setPrizeCards(new ArrayList<>());
        p.setBench(new ArrayList<>());
        p.setFirstPlayer(false);
        p.setHasPlayedFirstTurn(true);
        PokemonInPlay active = new PokemonInPlay();
        active.setCard(activeCard);
        active.setAttachedEnergies(new ArrayList<>(energies));
        p.setActivePokemon(active);
        return p;
    }

    private PokemonCard attackerCard(AttackCase c) {
        PokemonCard card = new PokemonCard();
        card.setId(c.cardId());
        card.setName(c.cardName());
        card.setSupertype("Pokémon");
        card.setHp(200);
        card.setStage(CardStage.BASIC);
        card.setTypes(List.of(c.attackerType()));
        card.setRetreatCost(List.of("Colorless"));
        card.setWeaknesses(List.of());
        card.setResistances(List.of());
        card.setAttacks(List.of(new Attack(c.attackName(), String.valueOf(c.damage()), c.cost(), null)));
        return card;
    }

    private PokemonCard neutralDefender() {
        return defenderCard(List.of(), List.of());
    }

    private PokemonCard weakDefender(String attackerType) {
        return defenderCard(List.of(new WeaknessResistance(attackerType, "×2")), List.of());
    }

    private PokemonCard resistantDefender(String attackerType, String amount) {
        return defenderCard(List.of(), List.of(new WeaknessResistance(attackerType, amount)));
    }

    private PokemonCard defenderCard(List<WeaknessResistance> weaknesses, List<WeaknessResistance> resistances) {
        PokemonCard card = new PokemonCard();
        card.setId("dummy-defender");
        card.setName("Dummy Defender");
        card.setSupertype("Pokémon");
        card.setHp(DUMMY_DEFENDER_HP);
        card.setStage(CardStage.BASIC);
        card.setTypes(List.of("Colorless"));
        card.setRetreatCost(List.of("Colorless"));
        card.setWeaknesses(weaknesses);
        card.setResistances(resistances);
        card.setAttacks(List.of());
        return card;
    }

    /** One energy per cost slot, exactly matching the printed cost — Colorless slots filled with the attacker's own type. */
    private List<Card> fullCost(AttackCase c) {
        List<Card> energies = new ArrayList<>();
        for (String costType : c.cost()) {
            energies.add(basicEnergy("Colorless".equals(costType) ? c.attackerType() : costType));
        }
        return energies;
    }

    private EnergyCard basicEnergy(String type) {
        EnergyCard energy = new EnergyCard();
        energy.setId("contract-energy-" + type.toLowerCase() + "-" + UUID.randomUUID());
        energy.setName(type + " Energy");
        energy.setSupertype("Energy");
        return energy;
    }

    // ── Cases — one per printed attack (41 total across the 29 Pokémon) ─────
    // Cost letters per the plan: G=Grass, R=Fire, W=Water, L=Lightning, P=Psychic,
    // F=Fighting, D=Darkness, M=Metal, Y=Fairy, C=Colorless.

    private static Stream<Arguments> attackContractCases() {
        return Stream.of(
                atk("xy1-6", "Ledyba", "Spinning Attack", "Grass", cost("Grass", "Grass"), 30),
                atk("xy1-15", "Scatterbug", "Bug Bite", "Grass", cost("Colorless"), 10),
                atk("xy1-24", "Fennekin", "Will-O-Wisp", "Fire", cost("Fire"), 20),
                atk("xy1-31", "Shellder", "Rain Splash", "Water", cost("Water", "Colorless"), 20),
                atk("xy1-47", "Ekans", "Bite", "Psychic", cost("Colorless", "Colorless"), 20),
                atk("xy1-49", "Spoink", "Splash", "Psychic", cost("Psychic"), 10),
                atk("xy1-69", "Sandile", "Ram", "Darkness", cost("Colorless", "Colorless"), 20),
                atk("xy1-69", "Sandile", "Darkness Fang", "Darkness", cost("Darkness", "Darkness", "Colorless"), 50),
                atk("xy1-83", "Honedge", "Pierce", "Metal", cost("Metal"), 10),
                atk("xy1-94", "Swirlix", "Tackle", "Fairy", cost("Colorless"), 10),
                atk("xy1-94", "Swirlix", "Fairy Wind", "Fairy", cost("Fairy", "Colorless"), 20),
                atk("xy1-108", "Lillipup", "Tackle", "Colorless", cost("Colorless"), 10),
                atk("xy1-108", "Lillipup", "Bite", "Colorless", cost("Colorless", "Colorless"), 20),

                atk("bw10-6", "Karrablast", "Peck", "Grass", cost("Colorless", "Colorless"), 20),
                atk("bw10-25", "Snover", "Beat", "Water", cost("Colorless", "Colorless"), 20),
                atk("bw10-25", "Snover", "Razor Leaf", "Water", cost("Grass", "Grass", "Colorless"), 40),
                atk("bw10-31", "Tynamo", "Razor Fin", "Lightning", cost("Lightning"), 20),
                atk("bw10-45", "Golett", "Beat", "Psychic", cost("Colorless"), 10),
                atk("bw10-45", "Golett", "Mega Punch", "Psychic", cost("Psychic", "Psychic", "Colorless"), 50),
                atk("bw10-47", "Machop", "Low Kick", "Fighting", cost("Fighting", "Colorless"), 30),
                atk("bw10-62", "Bagon", "Headbutt", "Dragon", cost("Colorless"), 10),
                atk("bw10-62", "Bagon", "Dragon Claw", "Dragon", cost("Fire", "Water"), 20),
                atk("bw10-72", "Porygon", "Tackle", "Colorless", cost("Colorless"), 10),

                atk("sv3pt5-13", "Weedle", "Ram", "Grass", cost("Grass"), 10),
                atk("sv3pt5-13", "Weedle", "Bug Bite", "Grass", cost("Colorless", "Colorless"), 20),
                atk("sv3pt5-32", "Nidoran ♂", "Horn Attack", "Darkness", cost("Darkness"), 20),
                atk("sv3pt5-43", "Oddish", "Razor Leaf", "Grass", cost("Colorless", "Colorless"), 20),
                atk("sv3pt5-48", "Venonat", "Gnaw", "Grass", cost("Colorless"), 10),
                atk("sv3pt5-48", "Venonat", "Beam", "Grass", cost("Grass", "Colorless", "Colorless"), 40),
                atk("sv3pt5-50", "Diglett", "Headbutt Bounce", "Fighting", cost("Fighting"), 10),
                atk("sv3pt5-50", "Diglett", "Mud-Slap", "Fighting", cost("Fighting", "Fighting"), 30),
                atk("sv3pt5-63", "Abra", "Psyshot", "Psychic", cost("Psychic"), 20),
                atk("sv3pt5-72", "Tentacool", "Tingle", "Water", cost("Water"), 10),
                atk("sv3pt5-72", "Tentacool", "Watering", "Water", cost("Colorless", "Colorless"), 20),
                atk("sv3pt5-86", "Seel", "Chilly", "Water", cost("Water"), 20),
                atk("sv3pt5-92", "Gastly", "Suffocating Gas", "Psychic", cost("Psychic"), 20),
                atk("sv3pt5-96", "Drowzee", "Zen Headbutt", "Psychic", cost("Psychic", "Colorless"), 30),
                atk("sv3pt5-116", "Horsea", "Rain Splash", "Water", cost("Water"), 10),
                atk("sv3pt5-116", "Horsea", "Sharp Fin", "Water", cost("Water", "Colorless", "Colorless"), 40),
                atk("sv3pt5-147", "Dratini", "Beat", "Dragon", cost("Water"), 10),
                atk("sv3pt5-147", "Dratini", "Draconic Whip", "Dragon", cost("Water", "Lightning"), 40)
        );
    }

    private static List<String> cost(String... values) {
        return List.of(values);
    }

    private static Arguments atk(String cardId, String cardName, String attackName, String attackerType,
                                 List<String> cost, int damage) {
        AttackCase c = new AttackCase(cardId, cardName, attackName, attackerType, cost, damage);
        return Arguments.of(Named.of(c.label(), c));
    }

    private record AttackCase(String cardId, String cardName, String attackName, String attackerType,
                               List<String> cost, int damage) {
        String label() {
            return cardId + " " + cardName + " — " + attackName;
        }
    }
}
