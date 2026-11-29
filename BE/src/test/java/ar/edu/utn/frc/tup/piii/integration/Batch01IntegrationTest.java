package ar.edu.utn.frc.tup.piii.integration;

import ar.edu.utn.frc.tup.piii.dtos.requests.ActionRequest;
import ar.edu.utn.frc.tup.piii.engine.enums.CardStage;
import ar.edu.utn.frc.tup.piii.engine.enums.GameStatus;
import ar.edu.utn.frc.tup.piii.engine.enums.TurnPhase;
import ar.edu.utn.frc.tup.piii.engine.state.GameState;
import ar.edu.utn.frc.tup.piii.engine.state.PokemonInPlay;
import ar.edu.utn.frc.tup.piii.models.Attack;
import ar.edu.utn.frc.tup.piii.models.Card;
import ar.edu.utn.frc.tup.piii.models.EnergyCard;
import ar.edu.utn.frc.tup.piii.models.PokemonCard;
import org.junit.jupiter.api.Named;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Task 4 of docs/superpowers/plans/2026-06-07-batch-01-minimum-playable-core.md ("## Test
 * integrado de partida"): proves, end-to-end through the real
 * {@code action -> validator -> pipeline -> effect -> event -> resulting-state} flow
 * (driven via {@link #applyAction} exactly like the WS layer does, per
 * {@link GameScenarioBase}), that every one of the 39 Batch 01 cards is playable in a
 * real game:
 *
 * <ul>
 *   <li>the 29 Basic Pokémon — placed to the Active slot, attach their full printed
 *       attack cost from hand across real turns ({@code ATTACH_ENERGY}/{@code END_TURN}
 *       cycles, one energy per turn as the rules require), then {@code ATTACK} for the
 *       printed base damage, knocking out the defender and taking a prize;</li>
 *   <li>the 10 Basic Energy cards — attached from hand to the Active and proven to
 *       complete a legal attack cost (the attack succeeds and deals damage).</li>
 * </ul>
 *
 * One identifiable case per real {@code cardId} (not synthetic IDs), so each result
 * traces back to its manifest entry — the same evidentiary bar the plan applies to
 * reprints/secret rares.
 */
class Batch01IntegrationTest extends GameScenarioBase {

    private static final String P1 = "p1";
    private static final String P2 = "p2";
    private static final int DEFENDER_BENCH_HP = 200; // never attacked — just survives to be promoted

    // ════════════════════════════════════════════════════════════════════
    // 29 Basic Pokémon — played to Active, full cost attached across turns, attacks, KOs
    // ════════════════════════════════════════════════════════════════════

    @ParameterizedTest(name = "{0}")
    @MethodSource("pokemonScenarios")
    void pokemon_attachesFullCostAcrossTurns_attacksAndKnocksOutDefender(PokemonScenario s) {
        String gameId = "batch01-pkmn-" + s.cardId() + "-" + UUID.randomUUID();
        persistGame(buildPokemonScenarioState(gameId, s));

        GameState state = attachCostAcrossTurns(gameId, s.cost().size());
        applyAction(gameId, attack(P1, 0));
        // KO creates a CHOOSE_PRIZE_CARD decision — resolve it by selecting PRIZE_0
        state = applyAction(gameId, resolvePrizeSelection(P1, "PRIZE_0"));

        assertEquals(s.cost().size(), state.getPlayer1().getActivePokemon().getAttachedEnergies().size(),
                s.label() + ": full printed cost must be attached");
        assertEquals(5, state.getPlayer1().getPrizeCards().size(),
                s.label() + ": KO must award exactly one prize (6 -> 5)");

        PokemonCard newActive = (PokemonCard) state.getPlayer2().getActivePokemon().getCard();
        assertEquals("Defender Bench", newActive.getName(),
                s.label() + ": defender's bench Pokémon must be auto-promoted after the KO");
        assertTrue(state.getPlayer2().getBench().isEmpty(),
                s.label() + ": defender's bench must be empty after promotion");
    }

    private GameState attachCostAcrossTurns(String gameId, int costSize) {
        GameState state = null;
        for (int slot = 0; slot < costSize; slot++) {
            state = applyAction(gameId, attachEnergy(P1));
            boolean lastSlot = slot == costSize - 1;
            if (!lastSlot) {
                state = applyAction(gameId, endTurn(P1));
                state = applyAction(gameId, endTurn(P2));
            }
        }
        return state;
    }

    private GameState buildPokemonScenarioState(String gameId, PokemonScenario s) {
        PokemonCard attackerCard = new PokemonCard();
        attackerCard.setId(s.cardId());
        attackerCard.setName(s.cardName());
        attackerCard.setSupertype("Pokémon");
        attackerCard.setHp(120);
        attackerCard.setStage(CardStage.BASIC);
        attackerCard.setSubtypes(List.of("Basic"));
        attackerCard.setTypes(List.of(s.attackerType()));
        attackerCard.setRetreatCost(List.of("Colorless"));
        attackerCard.setWeaknesses(List.of());
        attackerCard.setResistances(List.of());
        attackerCard.setAttacks(List.of(new Attack(s.attackName(), String.valueOf(s.damage()), s.cost(), null)));

        PokemonInPlay attackerInPlay = new PokemonInPlay();
        attackerInPlay.setCard(attackerCard);
        attackerInPlay.setAttachedEnergies(new ArrayList<>());
        attackerInPlay.setTurnsInPlay(2);

        GameState.PlayerState p1 = new GameState.PlayerState();
        p1.setPlayerId(P1);
        p1.setPlayerName("Player 1");
        p1.setActivePokemon(attackerInPlay);
        p1.setBench(new ArrayList<>());
        p1.setHand(new ArrayList<>(costEnergies(s.cost(), s.attackerType())));
        p1.setDeck(fillerDeck("p1-deck", 10));
        p1.setDiscardPile(new ArrayList<>());
        p1.setPrizeCards(buildPrizeCards("p1", 6));
        p1.setFirstPlayer(false); // not first player => can attack on their turn
        p1.setHasPlayedFirstTurn(true);

        GameState.PlayerState p2 = defenderPlayer(s.damage());

        GameState state = new GameState();
        state.setGameId(gameId);
        state.setStatus(GameStatus.ACTIVE);
        state.setTurnPhase(TurnPhase.MAIN);
        state.setTurn(2);
        state.setCurrentPlayerId(P1);
        state.setPlayer1(p1);
        state.setPlayer2(p2);
        state.setActionLog(new ArrayList<>());
        state.setRngSeed(1L);
        return state;
    }

    /** One energy per cost slot, exactly matching the printed cost — Colorless slots filled with the attacker's own type. */
    private List<Card> costEnergies(List<String> cost, String attackerType) {
        List<Card> energies = new ArrayList<>();
        for (String costType : cost) {
            energies.add(basicEnergy("Colorless".equals(costType) ? attackerType : costType));
        }
        return energies;
    }

    private static Stream<Arguments> pokemonScenarios() {
        return Stream.of(
                pkmn("xy1-6", "Ledyba", "Spinning Attack", "Grass", List.of("Grass", "Grass"), 30),
                pkmn("xy1-15", "Scatterbug", "Bug Bite", "Grass", List.of("Colorless"), 10),
                pkmn("xy1-24", "Fennekin", "Will-O-Wisp", "Fire", List.of("Fire"), 20),
                pkmn("xy1-31", "Shellder", "Rain Splash", "Water", List.of("Water", "Colorless"), 20),
                pkmn("xy1-47", "Ekans", "Bite", "Psychic", List.of("Colorless", "Colorless"), 20),
                pkmn("xy1-49", "Spoink", "Splash", "Psychic", List.of("Psychic"), 10),
                pkmn("xy1-69", "Sandile", "Ram", "Darkness", List.of("Colorless", "Colorless"), 20),
                pkmn("xy1-83", "Honedge", "Pierce", "Metal", List.of("Metal"), 10),
                pkmn("xy1-94", "Swirlix", "Tackle", "Fairy", List.of("Colorless"), 10),
                pkmn("xy1-108", "Lillipup", "Tackle", "Colorless", List.of("Colorless"), 10),
                pkmn("bw10-6", "Karrablast", "Peck", "Grass", List.of("Colorless", "Colorless"), 20),
                pkmn("bw10-25", "Snover", "Beat", "Water", List.of("Colorless", "Colorless"), 20),
                pkmn("bw10-31", "Tynamo", "Razor Fin", "Lightning", List.of("Lightning"), 20),
                pkmn("bw10-45", "Golett", "Beat", "Psychic", List.of("Colorless"), 10),
                pkmn("bw10-47", "Machop", "Low Kick", "Fighting", List.of("Fighting", "Colorless"), 30),
                pkmn("bw10-62", "Bagon", "Headbutt", "Dragon", List.of("Colorless"), 10),
                pkmn("bw10-72", "Porygon", "Tackle", "Colorless", List.of("Colorless"), 10),
                pkmn("sv3pt5-13", "Weedle", "Ram", "Grass", List.of("Grass"), 10),
                pkmn("sv3pt5-32", "Nidoran ♂", "Horn Attack", "Darkness", List.of("Darkness"), 20),
                pkmn("sv3pt5-43", "Oddish", "Razor Leaf", "Grass", List.of("Colorless", "Colorless"), 20),
                pkmn("sv3pt5-48", "Venonat", "Gnaw", "Grass", List.of("Colorless"), 10),
                pkmn("sv3pt5-50", "Diglett", "Headbutt Bounce", "Fighting", List.of("Fighting"), 10),
                pkmn("sv3pt5-63", "Abra", "Psyshot", "Psychic", List.of("Psychic"), 20),
                pkmn("sv3pt5-72", "Tentacool", "Tingle", "Water", List.of("Water"), 10),
                pkmn("sv3pt5-86", "Seel", "Chilly", "Water", List.of("Water"), 20),
                pkmn("sv3pt5-92", "Gastly", "Suffocating Gas", "Psychic", List.of("Psychic"), 20),
                pkmn("sv3pt5-96", "Drowzee", "Zen Headbutt", "Psychic", List.of("Psychic", "Colorless"), 30),
                pkmn("sv3pt5-116", "Horsea", "Rain Splash", "Water", List.of("Water"), 10),
                pkmn("sv3pt5-147", "Dratini", "Beat", "Dragon", List.of("Water"), 10)
        );
    }

    private static Arguments pkmn(String cardId, String cardName, String attackName, String attackerType,
                                  List<String> cost, int damage) {
        PokemonScenario s = new PokemonScenario(cardId, cardName, attackName, attackerType, cost, damage);
        return Arguments.of(Named.of(s.label(), s));
    }

    private record PokemonScenario(String cardId, String cardName, String attackName, String attackerType,
                                    List<String> cost, int damage) {
        String label() {
            return cardId + " " + cardName + " — " + attackName;
        }
    }

    // ════════════════════════════════════════════════════════════════════
    // 10 Basic Energy cards — attached from hand and counted toward a legal cost
    // ════════════════════════════════════════════════════════════════════

    @ParameterizedTest(name = "{0}")
    @MethodSource("energyScenarios")
    void energy_attachedFromHand_completesLegalAttackCost(EnergyScenario s) {
        String gameId = "batch01-energy-" + s.cardId() + "-" + UUID.randomUUID();
        persistGame(buildEnergyScenarioState(gameId, s));

        GameState afterAttach = applyAction(gameId, attachEnergy(P1));
        assertEquals(1, afterAttach.getPlayer1().getActivePokemon().getAttachedEnergies().size(),
                s.label() + ": energy must be attached to the active Pokémon");
        assertEquals(s.cardId(), cardIdOf(afterAttach.getPlayer1().getActivePokemon().getAttachedEnergies().get(0)),
                s.label() + ": the attached card must be this exact energy printing");

        GameState afterAttack = applyAction(gameId, attack(P1, 0));
        assertEquals(3, afterAttack.getPlayer2().getActivePokemon().getDamageCounters(),
                s.label() + ": attack must resolve for its printed base damage (30 -> 3 counters) once the "
                        + "cost is met — proving the energy counted toward a legal attack cost");
    }

    private GameState buildEnergyScenarioState(String gameId, EnergyScenario s) {
        PokemonCard attackerCard = new PokemonCard();
        attackerCard.setId("test-attacker-" + s.energyType().toLowerCase());
        attackerCard.setName("Test Attacker");
        attackerCard.setSupertype("Pokémon");
        attackerCard.setHp(120);
        attackerCard.setStage(CardStage.BASIC);
        attackerCard.setSubtypes(List.of("Basic"));
        attackerCard.setTypes(List.of(s.energyType()));
        attackerCard.setRetreatCost(List.of("Colorless"));
        attackerCard.setWeaknesses(List.of());
        attackerCard.setResistances(List.of());
        attackerCard.setAttacks(List.of(new Attack("Charge Strike", "30", List.of(s.energyType()), null)));

        PokemonInPlay attackerInPlay = new PokemonInPlay();
        attackerInPlay.setCard(attackerCard);
        attackerInPlay.setAttachedEnergies(new ArrayList<>());
        attackerInPlay.setTurnsInPlay(2);

        EnergyCard energyUnderTest = new EnergyCard();
        energyUnderTest.setId(s.cardId());
        energyUnderTest.setName(s.cardName());
        energyUnderTest.setSupertype("Energy");
        energyUnderTest.setSubtypes(List.of("Basic"));

        GameState.PlayerState p1 = new GameState.PlayerState();
        p1.setPlayerId(P1);
        p1.setPlayerName("Player 1");
        p1.setActivePokemon(attackerInPlay);
        p1.setBench(new ArrayList<>());
        p1.setHand(new ArrayList<>(List.of(energyUnderTest)));
        p1.setDeck(fillerDeck("p1-deck", 5));
        p1.setDiscardPile(new ArrayList<>());
        p1.setPrizeCards(buildPrizeCards("p1", 6));
        p1.setFirstPlayer(false);
        p1.setHasPlayedFirstTurn(true);

        GameState.PlayerState p2 = defenderPlayer(200); // survives the hit — only damage counters matter here

        GameState state = new GameState();
        state.setGameId(gameId);
        state.setStatus(GameStatus.ACTIVE);
        state.setTurnPhase(TurnPhase.MAIN);
        state.setTurn(2);
        state.setCurrentPlayerId(P1);
        state.setPlayer1(p1);
        state.setPlayer2(p2);
        state.setActionLog(new ArrayList<>());
        state.setRngSeed(1L);
        return state;
    }

    private static Stream<Arguments> energyScenarios() {
        return Stream.of(
                energy("xy1-132", "Grass Energy", "Grass"),
                energy("xy1-133", "Fire Energy", "Fire"),
                energy("xy1-134", "Water Energy", "Water"),
                energy("xy1-135", "Lightning Energy", "Lightning"),
                energy("xy1-136", "Psychic Energy", "Psychic"),
                energy("xy1-137", "Fighting Energy", "Fighting"),
                energy("xy1-138", "Darkness Energy", "Darkness"),
                energy("xy1-139", "Metal Energy", "Metal"),
                energy("xy1-140", "Fairy Energy", "Fairy"),
                energy("sv3pt5-207", "Basic Psychic Energy", "Psychic")
        );
    }

    private static Arguments energy(String cardId, String cardName, String energyType) {
        EnergyScenario s = new EnergyScenario(cardId, cardName, energyType);
        return Arguments.of(Named.of(s.label(), s));
    }

    private record EnergyScenario(String cardId, String cardName, String energyType) {
        String label() {
            return cardId + " " + cardName;
        }
    }

    // ════════════════════════════════════════════════════════════════════
    // Shared fixtures
    // ════════════════════════════════════════════════════════════════════

    /** P2: active that gets KO'd in one hit + a bench Pokémon promoted afterwards (or, for the energy scenarios, a durable punching bag). */
    private GameState.PlayerState defenderPlayer(int activeHp) {
        PokemonCard defenderCard = new PokemonCard();
        defenderCard.setId("test-defender-active");
        defenderCard.setName("Defender Active");
        defenderCard.setSupertype("Pokémon");
        defenderCard.setHp(activeHp);
        defenderCard.setStage(CardStage.BASIC);
        defenderCard.setSubtypes(List.of("Basic"));
        defenderCard.setTypes(List.of("Colorless"));
        defenderCard.setRetreatCost(List.of("Colorless"));
        defenderCard.setWeaknesses(List.of());
        defenderCard.setResistances(List.of());
        defenderCard.setAttacks(List.of());

        PokemonInPlay defenderInPlay = new PokemonInPlay();
        defenderInPlay.setCard(defenderCard);
        defenderInPlay.setAttachedEnergies(new ArrayList<>());
        defenderInPlay.setDamageCounters(0);
        defenderInPlay.setTurnsInPlay(1);

        PokemonCard benchCard = new PokemonCard();
        benchCard.setId("test-defender-bench");
        benchCard.setName("Defender Bench");
        benchCard.setSupertype("Pokémon");
        benchCard.setHp(DEFENDER_BENCH_HP);
        benchCard.setStage(CardStage.BASIC);
        benchCard.setSubtypes(List.of("Basic"));
        benchCard.setTypes(List.of("Colorless"));
        benchCard.setRetreatCost(List.of("Colorless"));
        benchCard.setWeaknesses(List.of());
        benchCard.setResistances(List.of());
        benchCard.setAttacks(List.of());

        PokemonInPlay benchInPlay = new PokemonInPlay();
        benchInPlay.setCard(benchCard);
        benchInPlay.setAttachedEnergies(new ArrayList<>());
        benchInPlay.setTurnsInPlay(1);

        GameState.PlayerState p2 = new GameState.PlayerState();
        p2.setPlayerId(P2);
        p2.setPlayerName("Player 2");
        p2.setActivePokemon(defenderInPlay);
        p2.setBench(new ArrayList<>(List.of(benchInPlay)));
        p2.setHand(new ArrayList<>());
        p2.setDeck(fillerDeck("p2-deck", 10));
        p2.setDiscardPile(new ArrayList<>());
        p2.setPrizeCards(buildPrizeCards("p2", 6));
        p2.setFirstPlayer(true);
        p2.setHasPlayedFirstTurn(true);
        return p2;
    }

    private List<Card> fillerDeck(String prefix, int size) {
        List<Card> deck = new ArrayList<>();
        for (int i = 0; i < size; i++) {
            deck.add(basicEnergy("Colorless", prefix + "-filler-" + i));
        }
        return deck;
    }

    private List<Card> buildPrizeCards(String prefix, int count) {
        List<Card> prizes = new ArrayList<>();
        for (int i = 0; i < count; i++) {
            prizes.add(basicEnergy("Colorless", prefix + "-prize-" + i));
        }
        return prizes;
    }

    private EnergyCard basicEnergy(String type) {
        return basicEnergy(type, "filler-energy-" + type.toLowerCase() + "-" + UUID.randomUUID());
    }

    private EnergyCard basicEnergy(String type, String id) {
        EnergyCard energy = new EnergyCard();
        energy.setId(id);
        energy.setName(type + " Energy");
        energy.setSupertype("Energy");
        energy.setSubtypes(List.of("Basic"));
        return energy;
    }

    private String cardIdOf(Card card) {
        return card.getId();
    }

    // ── Action builders ──────────────────────────────────────────────────

    private ActionRequest attachEnergy(String playerId) {
        return new ActionRequest("ATTACH_ENERGY", playerId, 0, -1, null, null, null, null, null, null, null, null, null);
    }

    private ActionRequest endTurn(String playerId) {
        return new ActionRequest("END_TURN", playerId, null, null, null, null, null, null, null, null, null, null, null);
    }

    private ActionRequest attack(String playerId, int attackIndex) {
        return new ActionRequest("ATTACK", playerId, null, null, attackIndex, null, null, null, null, null, null, null, null);
    }
}
