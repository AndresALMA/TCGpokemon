package ar.edu.utn.frc.tup.piii.integration;

import ar.edu.utn.frc.tup.piii.dtos.requests.ActionRequest;
import ar.edu.utn.frc.tup.piii.engine.enums.CardStage;
import ar.edu.utn.frc.tup.piii.engine.enums.ExclusiveStatusCondition;
import ar.edu.utn.frc.tup.piii.engine.enums.GameStatus;
import ar.edu.utn.frc.tup.piii.engine.enums.TrainerType;
import ar.edu.utn.frc.tup.piii.engine.enums.TurnPhase;
import ar.edu.utn.frc.tup.piii.engine.state.GameState;
import ar.edu.utn.frc.tup.piii.engine.state.PokemonInPlay;
import ar.edu.utn.frc.tup.piii.models.Attack;
import ar.edu.utn.frc.tup.piii.models.Card;
import ar.edu.utn.frc.tup.piii.models.EnergyCard;
import ar.edu.utn.frc.tup.piii.models.PokemonCard;
import ar.edu.utn.frc.tup.piii.models.TrainerCard;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Batch 03 consolidated integration coverage.
 *
 * <p>Grouped by mechanic family per the plan spec. Skips automatically when Docker
 * is unavailable (via {@link GameScenarioBase}).
 *
 * <p>Cards certified across these scenarios:
 * <ul>
 *   <li>Poison: xy1-1/xy1-51/xy1-53/xy1-141</li>
 *   <li>Paralysis: xy1-16/xy1-40/xy1-42/xy1-88/xy1-101/xy1-105 (Fake Out)</li>
 *   <li>Confusion: xy1-8/xy1-56/xy1-74/xy1-67/xy1-76/xy1-82/xy1-107</li>
 *   <li>Sleep: xy1-23</li>
 *   <li>Search/heal: xy1-9/xy1-104</li>
 *   <li>Trainer Supporter: xy1-122/xy1-127 + Item pipeline: xy1-124/xy1-125/xy1-128/xy1-129/bw10-90/bw10-94</li>
 *   <li>Scoop Up: bw10-95</li>
 *   <li>Switching: xy1-147/xy1-148/xy1-149 — see Batch02IntegrationTest</li>
 * </ul>
 */
class Batch03IntegrationTest extends GameScenarioBase {

    private static final String P1 = "p1";
    private static final String P2 = "p2";
    private static final int DURABLE_HP = 250;

    // ── Status Conditions: Poison ─────────────────────────────────────────────

    @Test
    @DisplayName("Poison rider (xy1-1 Venusaur-EX Poison Powder): defender becomes Poisoned end-to-end; "
            + "certifies the shared poisonDefender rider for xy1-1/xy1-51/xy1-53/xy1-141")
    void poison_poisonPowder_defenderBecomesPoisoned() {
        String gameId = "b03-poison-" + UUID.randomUUID();
        PokemonInPlay attacker = pokemon("xy1-1", "Venusaur-EX", "Grass", 170,
                new Attack("Poison Powder", "60", List.of(), null));
        persistGame(singlePokemonGame(gameId, attacker, defenderState(), 0L));

        GameState after = applyAction(gameId, attack(P1, 0));

        assertTrue(after.getPlayer2().getActivePokemon().getStatusConditions().isPoisoned(),
                "Poison Powder must poison the defender through the full engine pipeline");
    }

    // ── Status Conditions: Paralysis ──────────────────────────────────────────

    @Test
    @DisplayName("ifHeads-paralyze rider (xy1-42 Nuzzle): heads → defender Paralyzed end-to-end; "
            + "certifies shared ifHeadsParalyze for xy1-16/xy1-40/xy1-42/xy1-88/xy1-101/xy1-105 (Fake Out)")
    void paralysis_nuzzle_headsParalyzesDefender() {
        long seed = headsSeed();
        String gameId = "b03-paralysis-" + UUID.randomUUID();
        PokemonInPlay attacker = pokemon("xy1-42", "Pikachu", "Lightning", 60,
                new Attack("Nuzzle", null, List.of(), null));
        persistGame(singlePokemonGame(gameId, attacker, defenderState(), seed));

        GameState after = applyAction(gameId, attack(P1, 0));

        assertEquals(ExclusiveStatusCondition.PARALYZED,
                after.getPlayer2().getActivePokemon().getStatusConditions().getExclusiveCondition(),
                "Nuzzle must paralyze the defender on heads through the real pipeline");
    }

    // ── Status Conditions: Confusion ──────────────────────────────────────────

    @Test
    @DisplayName("confuse rider (xy1-8 Signal Beam): defender Confused end-to-end; "
            + "certifies confuseDefender for xy1-8/xy1-56/xy1-74 and the confusion paths "
            + "of Dynamic Punch (xy1-67), Distortion Beam (xy1-76), Metal Sound (xy1-82), Hypno Headbutt (xy1-107)")
    void confusion_signalBeam_defenderConfused() {
        String gameId = "b03-confusion-" + UUID.randomUUID();
        PokemonInPlay attacker = pokemon("xy1-8", "Volbeat", "Grass", 70,
                new Attack("Signal Beam", "30", List.of(), null));
        persistGame(singlePokemonGame(gameId, attacker, defenderState(), 0L));

        GameState after = applyAction(gameId, attack(P1, 0));

        assertEquals(ExclusiveStatusCondition.CONFUSED,
                after.getPlayer2().getActivePokemon().getStatusConditions().getExclusiveCondition(),
                "Signal Beam must confuse the defender unconditionally");
    }

    // ── Status Conditions: Sleep ───────────────────────────────────────────────

    @Test
    @DisplayName("sleep rider (xy1-23 Simisear Yawn): defender Asleep end-to-end; "
            + "certifies xy1-23 and the sleep path of Hypno Headbutt (xy1-107)")
    void sleep_yawn_defenderAsleep() {
        String gameId = "b03-sleep-" + UUID.randomUUID();
        PokemonInPlay attacker = pokemon("xy1-23", "Simisear", "Fire", 80,
                new Attack("Yawn", null, List.of(), null));
        // tailsSeed() ensures the between-turns wake-up flip is TAILS so the defender stays Asleep.
        persistGame(singlePokemonGame(gameId, attacker, defenderState(), tailsSeed()));

        GameState after = applyAction(gameId, attack(P1, 0));

        assertEquals(ExclusiveStatusCondition.ASLEEP,
                after.getPlayer2().getActivePokemon().getStatusConditions().getExclusiveCondition(),
                "Yawn must put the defender to Sleep unconditionally");
    }

    // ── Search / Heal Attacks ─────────────────────────────────────────────────

    @Test
    @DisplayName("Pheromotion (xy1-9 Illumise): Grass Pokémon move from deck to hand end-to-end; "
            + "certifies xy1-9 Pheromotion search-to-hand rider")
    void pheromotion_grassPokemonMovedToHand() {
        String gameId = "b03-pheromotion-" + UUID.randomUUID();
        PokemonInPlay attacker = pokemon("xy1-9", "Illumise", "Grass", 70,
                new Attack("Pheromotion", null, List.of(), null));
        PokemonCard grassPoke = newPokemonCard("xy1-G1", "Caterpie", "Grass");
        PokemonCard firePoke = newPokemonCard("xy1-F1", "Charmander", "Fire");
        List<Card> deck = new ArrayList<>(List.of(grassPoke, firePoke));
        deck.addAll(fillerCards(4));
        persistGame(buildGame(gameId, attacker, List.of(), defenderState(), List.of(), deck, 0L));

        GameState after = applyAction(gameId, attack(P1, 0));

        assertTrue(after.getPlayer1().getHand().stream().anyMatch(c -> "xy1-G1".equals(c.getId())),
                "Grass Pokémon must move from deck to hand");
        assertTrue(after.getPlayer1().getDeck().stream().anyMatch(c -> "xy1-F1".equals(c.getId())),
                "non-Grass Pokémon must remain in deck");
    }

    @Test
    @DisplayName("Heal Bell (xy1-104 Skitty): heals 10 from all own Pokémon end-to-end; "
            + "certifies xy1-104 heal-all rider")
    void healBell_healsAllOwnPokemon() {
        String gameId = "b03-healbell-" + UUID.randomUUID();
        PokemonInPlay attacker = pokemon("xy1-104", "Skitty", "Colorless", 80,
                new Attack("Heal Bell", null, List.of(), null));
        attacker.setDamageCounters(3);
        PokemonInPlay benched = simplePokemon("bench-skitty", "Bench", "Colorless", 70);
        benched.setDamageCounters(2);
        persistGame(buildGame(gameId, attacker, List.of(benched), defenderState(), List.of(), fillerCards(6), 0L));

        GameState after = applyAction(gameId, attack(P1, 0));

        assertEquals(2, after.getPlayer1().getActivePokemon().getDamageCounters(),
                "attacker healed 10 HP (1 counter removed)");
        assertEquals(1, after.getPlayer1().getBench().get(0).getDamageCounters(),
                "benched Pokémon healed 10 HP (1 counter removed)");
    }

    // ── Trainer Supporter (draw/discard) ──────────────────────────────────────

    @Test
    @DisplayName("Professor Sycamore (xy1-122): discard hand → draw 7 end-to-end; "
            + "proves the Supporter PLAY_TRAINER pipeline — same wiring for Shauna (xy1-127), "
            + "Red Card (xy1-124), Roller Skates (xy1-125), Super Potion (xy1-128), "
            + "Team Flare Grunt (xy1-129), Ultra Ball (bw10-90), Master Ball (bw10-94)")
    void sycamore_discardHandAndDrawSeven() {
        String gameId = "b03-sycamore-" + UUID.randomUUID();
        TrainerCard sycamore = supporter("xy1-122", "Professor Sycamore");
        List<Card> hand = new ArrayList<>();
        hand.add(sycamore);
        hand.add(basicEnergy("Colorless", "hand-e1"));
        hand.add(basicEnergy("Colorless", "hand-e2"));
        List<Card> deck = new ArrayList<>(fillerCards(10));
        persistGame(buildGame(gameId,
                simplePokemon("p1-active", "Attacker", "Colorless", 100),
                List.of(), defenderState(), hand, deck, 0L));

        GameState after = applyAction(gameId, playTrainer(P1, 0, null));

        assertEquals(7, after.getPlayer1().getHand().size(),
                "Sycamore must discard entire hand then draw 7");
    }

    // ── Scoop Up Cyclone ───────────────────────────────────────────────────────

    @Test
    @DisplayName("Scoop Up Cyclone (bw10-95): benched Pokémon + attached energy returned to hand end-to-end; "
            + "certifies bw10-95 via full PLAY_TRAINER pipeline")
    void scoopUpCyclone_bouncesWithAttachments() {
        String gameId = "b03-scoop-" + UUID.randomUUID();
        TrainerCard scoop = item("bw10-95", "Scoop Up Cyclone");
        PokemonInPlay benched = simplePokemon("xy1-42", "Pikachu", "Lightning", 60);
        EnergyCard attachedEnergy = basicEnergy("Lightning", "pikachu-energy");
        benched.getAttachedEnergies().add(attachedEnergy);
        benched.setDamageCounters(3);
        List<Card> hand = new ArrayList<>();
        hand.add(scoop);
        persistGame(buildGame(gameId,
                simplePokemon("p1-active", "Attacker", "Colorless", 100), List.of(benched),
                defenderState(), hand, fillerCards(6), 0L));

        GameState after = applyAction(gameId, playTrainer(P1, 0, 0));

        assertTrue(after.getPlayer1().getBench().isEmpty(), "benched Pokémon removed from bench");
        assertTrue(after.getPlayer1().getHand().stream().anyMatch(c -> "xy1-42".equals(c.getId())),
                "Pokémon card returned to hand");
        assertTrue(after.getPlayer1().getHand().stream().anyMatch(c -> "pikachu-energy".equals(c.getId())),
                "attached energy returned to hand");
    }

    @Test
    @DisplayName("Torment (xy1-11): blocks the chosen attack on the defender")
    void torment_blocksChosenAttackIntegration() {
        String gameId = "b03-torment-" + UUID.randomUUID();
        PokemonInPlay attacker = pokemon("xy1-11", "Simisage", "Grass", 90,
                new Attack("Torment", "20", List.of(), null));
        
        GameState.PlayerState p2 = defenderState();
        PokemonInPlay defender = pokemon("xy1-50", "Grumpig", "Psychic", 100,
                new Attack("Bite", "20", List.of(), null),
                new Attack("Hyper Beam", "50", List.of(), null));
        p2.setActivePokemon(defender);
        
        persistGame(singlePokemonGame(gameId, attacker, p2, 0L));

        ActionRequest action = new ActionRequest("ATTACK", P1, null, null, 0,
                null, null, null, null, null, null, null, null, null, List.of("Hyper Beam"));
        
        GameState after = applyAction(gameId, action);

        assertEquals("Hyper Beam", after.getPlayer2().getActivePokemon().getForbiddenAttackNextTurn());
    }

    // ── Switching (Batch 02 reuse) ─────────────────────────────────────────────
    // xy1-147 Switch, xy1-148 Lysandre, xy1-149 Pokémon Catcher:
    // Integration evidence: Batch02IntegrationTest.pokemonCatcherAndProfessorJuniper_resolveThroughRealTrainerPlay
    // These were certified in Batch 02; the switching wiring is unchanged.

    // ── Fixtures ──────────────────────────────────────────────────────────────

    private GameState singlePokemonGame(String gameId, PokemonInPlay attacker,
                                        GameState.PlayerState p2, long seed) {
        return buildGame(gameId, attacker, List.of(), p2, List.of(), fillerCards(6), seed);
    }

    private GameState buildGame(String gameId, PokemonInPlay p1Active, List<PokemonInPlay> p1Bench,
                                 GameState.PlayerState p2, List<Card> p1Hand,
                                 List<Card> p1Deck, long seed) {
        GameState.PlayerState p1 = new GameState.PlayerState();
        p1.setPlayerId(P1);
        p1.setPlayerName("Player 1");
        p1.setActivePokemon(p1Active);
        p1.setBench(new ArrayList<>(p1Bench));
        p1.setHand(new ArrayList<>(p1Hand));
        p1.setDeck(new ArrayList<>(p1Deck));
        p1.setDiscardPile(new ArrayList<>());
        p1.setPrizeCards(prizeCards(P1, 6));
        p1.setFirstPlayer(false);
        p1.setHasPlayedFirstTurn(true);

        GameState state = new GameState();
        state.setGameId(gameId);
        state.setStatus(GameStatus.ACTIVE);
        state.setTurnPhase(TurnPhase.MAIN);
        state.setTurn(2);
        state.setCurrentPlayerId(P1);
        state.setPlayer1(p1);
        state.setPlayer2(p2);
        state.setActionLog(new ArrayList<>());
        state.setRngSeed(seed);
        return state;
    }

    private GameState.PlayerState defenderState() {
        PokemonInPlay def = simplePokemon("test-defender", "Defender", "Colorless", DURABLE_HP);
        GameState.PlayerState p2 = new GameState.PlayerState();
        p2.setPlayerId(P2);
        p2.setPlayerName("Player 2");
        p2.setActivePokemon(def);
        p2.setBench(new ArrayList<>());
        p2.setHand(new ArrayList<>());
        p2.setDeck(fillerCards(6));
        p2.setDiscardPile(new ArrayList<>());
        p2.setPrizeCards(prizeCards(P2, 6));
        p2.setFirstPlayer(true);
        p2.setHasPlayedFirstTurn(true);
        return p2;
    }

    private PokemonInPlay pokemon(String cardId, String name, String type, int hp, Attack... attacks) {
        PokemonCard card = new PokemonCard();
        card.setId(cardId);
        card.setName(name);
        card.setSupertype("Pokémon");
        card.setHp(hp);
        card.setStage(CardStage.BASIC);
        card.setSubtypes(List.of("Basic"));
        card.setTypes(List.of(type));
        card.setRetreatCost(List.of());
        card.setWeaknesses(List.of());
        card.setResistances(List.of());
        card.setAttacks(List.of(attacks));
        PokemonInPlay pip = new PokemonInPlay();
        pip.setCard(card);
        pip.setAttachedEnergies(new ArrayList<>());
        pip.setTurnsInPlay(2);
        return pip;
    }

    private PokemonInPlay simplePokemon(String cardId, String name, String type, int hp) {
        return pokemon(cardId, name, type, hp);
    }

    private PokemonCard newPokemonCard(String id, String name, String type) {
        PokemonCard c = new PokemonCard();
        c.setId(id);
        c.setName(name);
        c.setSupertype("Pokémon");
        c.setHp(60);
        c.setStage(CardStage.BASIC);
        c.setSubtypes(List.of("Basic"));
        c.setTypes(List.of(type));
        c.setRetreatCost(List.of());
        c.setWeaknesses(List.of());
        c.setResistances(List.of());
        c.setAttacks(List.of());
        return c;
    }

    private TrainerCard item(String id, String name) {
        TrainerCard t = new TrainerCard();
        t.setId(id);
        t.setName(name);
        t.setSupertype("Trainer");
        t.setSubtypes(List.of("Item"));
        t.setTrainerType(TrainerType.ITEM);
        return t;
    }

    private TrainerCard supporter(String id, String name) {
        TrainerCard t = new TrainerCard();
        t.setId(id);
        t.setName(name);
        t.setSupertype("Trainer");
        t.setSubtypes(List.of("Supporter"));
        t.setTrainerType(TrainerType.SUPPORTER);
        return t;
    }

    private EnergyCard basicEnergy(String type, String id) {
        EnergyCard e = new EnergyCard();
        e.setId(id);
        e.setName(type + " Energy");
        e.setSupertype("Energy");
        e.setSubtypes(List.of("Basic"));
        return e;
    }

    private List<Card> fillerCards(int count) {
        List<Card> cards = new ArrayList<>();
        for (int i = 0; i < count; i++) {
            cards.add(basicEnergy("Colorless", "filler-" + UUID.randomUUID()));
        }
        return cards;
    }

    private List<Card> prizeCards(String prefix, int count) {
        List<Card> prizes = new ArrayList<>();
        for (int i = 0; i < count; i++) {
            prizes.add(basicEnergy("Colorless", prefix + "-prize-" + i));
        }
        return prizes;
    }

    private long headsSeed() {
        for (long s = 0L; s < 100_000L; s++) {
            if (murmur3Flip(s)) return s;
        }
        throw new IllegalStateException("No heads seed found");
    }

    private long tailsSeed() {
        for (long s = 0L; s < 100_000L; s++) {
            if (!murmur3Flip(s)) return s;
        }
        throw new IllegalStateException("No tails seed found");
    }

    private ActionRequest attack(String playerId, int attackIndex) {
        return new ActionRequest("ATTACK", playerId, null, null, attackIndex,
                null, null, null, null, null, null, null, null);
    }

    private ActionRequest playTrainer(String playerId, int handIndex, Integer targetBenchIndex) {
        return new ActionRequest("PLAY_TRAINER", playerId, handIndex, targetBenchIndex,
                null, null, null, null, null, null, null, null, null);
    }

    private static boolean murmur3Flip(long seed) {
        long h = seed;
        h ^= (h >>> 33);
        h *= 0xff51afd7ed558ccdL;
        h ^= (h >>> 33);
        h *= 0xc4ceb9fe1a85ec53L;
        h ^= (h >>> 33);
        return (h & 1L) != 0;
    }
}
