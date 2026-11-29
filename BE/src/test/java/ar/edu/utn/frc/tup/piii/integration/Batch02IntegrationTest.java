package ar.edu.utn.frc.tup.piii.integration;

import ar.edu.utn.frc.tup.piii.dtos.requests.ActionRequest;
import ar.edu.utn.frc.tup.piii.engine.enums.CardStage;
import ar.edu.utn.frc.tup.piii.engine.enums.ExclusiveStatusCondition;
import ar.edu.utn.frc.tup.piii.engine.enums.GameStatus;
import ar.edu.utn.frc.tup.piii.engine.enums.TurnPhase;
import ar.edu.utn.frc.tup.piii.engine.state.GameState;
import ar.edu.utn.frc.tup.piii.engine.state.PendingDecision;
import ar.edu.utn.frc.tup.piii.engine.state.PokemonInPlay;
import ar.edu.utn.frc.tup.piii.models.Attack;
import ar.edu.utn.frc.tup.piii.models.Card;
import ar.edu.utn.frc.tup.piii.models.EnergyCard;
import ar.edu.utn.frc.tup.piii.models.PokemonCard;
import ar.edu.utn.frc.tup.piii.models.TrainerCard;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Named;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;
import java.util.UUID;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Task 6 of docs/superpowers/plans/2026-06-08-batch-02-ola-reconciliation.md
 * ("Consolidated Integration Coverage"): proves, end-to-end through the real
 * {@code action -> validator -> ActionDispatcher/AttackPipeline -> EffectRegistry ->
 * event -> persisted-state} flow (driven via {@link #applyAction} exactly like the
 * WS layer, per {@link GameScenarioBase}), that the reconciled Batch 02 cards are
 * wired correctly — grouped by shared mechanic ("primitive family") rather than by
 * card, per the plan's "group aggressively" instruction.
 *
 * <p>For families built on composable primitives (coin-flip riders, multi-flip
 * overrides, bench/energy-scaling modifiers), only one or two representative
 * {@code cardId}s are driven through a real game; the scenario's Javadoc/DisplayName
 * names every sibling {@code cardId} it certifies via the same shared
 * {@code AttackEffect}/primitive composition (the same evidentiary bar Batch 01
 * applied to reprints, per the plan's Task 6 spec). Per the user-approved scope
 * decision (AskUserQuestion, "Fold into the 6 named families"), these citations
 * claim only that <b>the conditional-execution/RNG/composition wiring is proven
 * end-to-end</b> — each card's exact numeric/status outcome still rests on its own
 * already-cited contract test (see the reconciliation ledger).
 */
class Batch02IntegrationTest extends GameScenarioBase {

    private static final String P1 = "p1";
    private static final String P2 = "p2";
    private static final int DEFENDER_HP = 250; // survives every hit below — only post-attack state matters

    // ════════════════════════════════════════════════════════════════════
    // Family 1 — coin-flip-gated attack effects (paralysis / bonus damage / multi-flip override)
    // ════════════════════════════════════════════════════════════════════

    @Test
    @DisplayName("ifHeads-paralyze rider: Bubble (bw10-14) flips heads -> defender Paralyzed; "
            + "certifies the shared `ifHeadsParalyze` composition for bw10-14/15/18/32/68")
    void coinFlip_ifHeadsParalyzeRider_appliesStatusOnHeads() {
        long seed = headsSeed();
        String gameId = "b02-paralyze-" + UUID.randomUUID();
        persistGame(buildSinglePokemonGame(gameId,
                pokemon("bw10-14", "Squirtle", "Water", 90, new Attack("Bubble", "10", List.of(), null)),
                defender(), seed));

        GameState after = applyAction(gameId, attack(P1, 0));

        assertEquals(ExclusiveStatusCondition.PARALYZED,
                after.getPlayer2().getActivePokemon().getStatusConditions().getExclusiveCondition(),
                "heads must trigger Primitives.paralyze on the defender through the real pipeline");
    }

    @Test
    @DisplayName("ifHeads-bonus-damage rider: Focused Wish (bw10-39) flips heads -> +20 bonus damage; "
            + "certifies the shared `ifHeads(ctx, () -> addBonusDamage(...))` composition for bw10-39/43/55/63")
    void coinFlip_ifHeadsBonusDamageRider_addsDamageOnHeads() {
        long seed = headsSeed();
        String gameId = "b02-bonusdmg-" + UUID.randomUUID();
        persistGame(buildSinglePokemonGame(gameId,
                pokemon("bw10-39", "Munna", "Psychic", 90, new Attack("Focused Wish", "20", List.of(), null)),
                defender(), seed));

        GameState after = applyAction(gameId, attack(P1, 0));

        assertEquals(4, after.getPlayer2().getActivePokemon().getDamageCounters(),
                "heads must add the +20 bonus on top of the 20 base (40 dmg = 4 counters) through ctx.addBonusDamage");
    }

    @Test
    @DisplayName("multi-flip override-damage rider: Fury Swipes (bw10-75) overrides base damage by heads-count "
            + "across 3 flips; certifies the shared CoinFlipper+`flipNHeads`/`flipUntilTails`+`overrideBaseDamage` "
            + "composition for bw10-75, bw10-15 (Double Spin), bw10-57/58 (Iron Head)")
    void coinFlip_multiFlipOverrideDamageRider_scalesWithHeadsCount() {
        long seed = 5L;
        int expectedHeads = countHeads(seed, 3);
        String gameId = "b02-multiflip-" + UUID.randomUUID();
        persistGame(buildSinglePokemonGame(gameId,
                pokemon("bw10-75", "Teddiursa", "Colorless", 90, new Attack("Fury Swipes", "10", List.of(), null)),
                defender(), seed));

        GameState after = applyAction(gameId, attack(P1, 0));

        assertEquals(expectedHeads, after.getPlayer2().getActivePokemon().getDamageCounters(),
                "overrideBaseDamage(10 * flipNHeads(3)) must persist as exactly `heads` damage counters "
                        + "(10 dmg/counter) — proving the CoinFlipper chain feeds the real damage pipeline");
    }

    // ════════════════════════════════════════════════════════════════════
    // Family 2 — unconditional after-damage status riders (no coin flip)
    // ════════════════════════════════════════════════════════════════════

    @Test
    @DisplayName("unconditional status riders: Yawn (bw10-7) sleeps and Psybeam (xy1-50) confuses the defender "
            + "WITHOUT consuming a coin flip; certifies `rider(Primitives::sleep)` for bw10-7/21 and "
            + "`rider(Primitives::confuse)` (confuseDefender) for xy1-50 — these printings carry no RNG, "
            + "unlike the ifHeads-gated family above")
    void unconditionalStatusRiders_applyAfterDamage_withoutCoinFlip() {
        long yawnSeed = 0L; // seed 0 always produces tails via murmur3 (hash(0)=0, bit0=0) — Checkup must NOT wake Shelmet's target immediately
        long psybeamSeed = 11L;

        String yawnGameId = "b02-yawn-" + UUID.randomUUID();
        persistGame(buildSinglePokemonGame(yawnGameId,
                pokemon("bw10-7", "Shelmet", "Bug", 90, new Attack("Yawn", "10", List.of(), null)),
                defender(), yawnSeed));
        GameState afterYawn = applyAction(yawnGameId, attack(P1, 0));
        assertEquals(ExclusiveStatusCondition.ASLEEP,
                afterYawn.getPlayer2().getActivePokemon().getStatusConditions().getExclusiveCondition(),
                "Yawn must put the defender to sleep unconditionally");
        assertEquals(yawnSeed + 1, afterYawn.getRngSeed(),
                "rngSeed advances by one — the wake-up coin flip comes from the Pokémon Checkup "
                        + "(processBetweenTurns), which always flips for Asleep regardless of how the "
                        + "status was applied; the Yawn rider itself performs no coin flip");

        String psybeamGameId = "b02-psybeam-" + UUID.randomUUID();
        persistGame(buildSinglePokemonGame(psybeamGameId,
                pokemon("xy1-50", "Grumpig", "Psychic", 90, new Attack("Psybeam", "30", List.of(), null)),
                defender(), psybeamSeed));
        GameState afterPsybeam = applyAction(psybeamGameId, attack(P1, 0));
        assertEquals(ExclusiveStatusCondition.CONFUSED,
                afterPsybeam.getPlayer2().getActivePokemon().getStatusConditions().getExclusiveCondition(),
                "Psybeam must confuse the defender unconditionally");
        assertEquals(psybeamSeed, afterPsybeam.getRngSeed(),
                "rngSeed must be untouched — confuseDefender is an unconditional rider, no coin flip, "
                        + "and Confusion is not checked by the Pokémon Checkup");
    }

    // ════════════════════════════════════════════════════════════════════
    // Family 3 — self-damage recoil attacks
    // ════════════════════════════════════════════════════════════════════

    @Test
    @DisplayName("recoil rider: Wood Hammer (xy1-13) damages both the defender and the attacker (10 self-dmg); "
            + "certifies the shared `recoil10 = rider(ctx -> Primitives.damageSelf(ctx, 10))` composition "
            + "for xy1-13/31/33/100")
    void recoilRider_damagesAttackerAfterHit() {
        long seed = 3L;
        String gameId = "b02-recoil-" + UUID.randomUUID();
        persistGame(buildSinglePokemonGame(gameId,
                pokemon("xy1-13", "Quilladin", "Grass", 120, new Attack("Wood Hammer", "50", List.of(), null)),
                defender(), seed));

        GameState after = applyAction(gameId, attack(P1, 0));

        assertEquals(1, after.getPlayer1().getActivePokemon().getDamageCounters(),
                "damageSelf(ctx, 10) must add exactly 1 damage counter (10 / 10) to the attacker");
        assertTrue(after.getPlayer2().getActivePokemon().getDamageCounters() > 0,
                "the defender must still take the attack's printed damage — recoil is additive, not a replacement");
    }

    // ════════════════════════════════════════════════════════════════════
    // Family 4 — bench-scale / energy-scale / lock-out attacks (OLA1 primitives)
    // ════════════════════════════════════════════════════════════════════

    @Test
    @DisplayName("damageScaleByBenchCount: Circle Circuit (xy1-43) deals 20 dmg per own Benched Pokémon; "
            + "certifies `overrideBaseDamage(ctx, 20 * ownBenchCount(ctx))` for xy1-43")
    void benchScaleDamage_circleCircuit_overridesBaseDamageByOwnBenchCount() {
        long seed = 13L;
        String gameId = "b02-benchscale-" + UUID.randomUUID();
        PokemonInPlay attacker = pokemon("xy1-43", "Raichu", "Lightning", 120,
                new Attack("Circle Circuit", "0", List.of(), null));
        List<PokemonInPlay> bench = List.of(fillerBench("filler-bench-0"), fillerBench("filler-bench-1"));
        persistGame(buildGame(gameId, attacker, bench, defender(), List.of(), seed));

        GameState after = applyAction(gameId, attack(P1, 0));

        assertEquals(4, after.getPlayer2().getActivePokemon().getDamageCounters(),
                "20 dmg * 2 own Benched Pokémon = 40 dmg = 4 counters — proving ownBenchCount feeds overrideBaseDamage");
    }

    @Test
    @DisplayName("totalActiveEnergyCount: Evil Ball (xy1-79) adds 20 bonus dmg per Energy on BOTH Active Pokémon; "
            + "certifies the shared `evilBall = modifier(ctx -> ctx.addBonusDamage(20 * totalActiveEnergyCount(ctx)))` "
            + "composition for xy1-79/144")
    void energyScaleDamage_evilBall_addsBonusPerEnergyOnBothActives() {
        long seed = 17L;
        String gameId = "b02-energyscale-" + UUID.randomUUID();
        PokemonInPlay attacker = pokemonWithEnergies("xy1-79", "Yveltal-EX", "Darkness", 180,
                new Attack("Evil Ball", "20", List.of(), null), 1);
        GameState.PlayerState defenderPlayerStateWithEnergy = defender();
        defenderPlayerStateWithEnergy.getActivePokemon().getAttachedEnergies()
                .add(basicEnergy("Colorless", "defender-energy-0"));
        persistGame(buildGame(gameId, attacker, List.of(), defenderPlayerStateWithEnergy, List.of(), seed));

        GameState after = applyAction(gameId, attack(P1, 0));

        assertEquals(6, after.getPlayer2().getActivePokemon().getDamageCounters(),
                "20 base + (20 * 2 total Energy across both Actives) = 60 dmg = 6 counters — "
                        + "proving totalActiveEnergyCount feeds ctx.addBonusDamage");
    }

    @Test
    @DisplayName("cantUseThisAttackNextTurn rider: X Blast (xy1-97) and Slashing Strike (bw10-61) set "
            + "forbiddenAttackNextTurn after the hit; certifies `rider(Primitives::cantUseThisAttackNextTurn)` "
            + "for xy1-97/146 and bw10-61")
    void lockoutRider_setsForbiddenAttackNextTurnAfterTheHit() {
        long seed = 19L;
        String gameId = "b02-lockout-" + UUID.randomUUID();
        persistGame(buildSinglePokemonGame(gameId,
                pokemon("xy1-97", "Xerneas-EX", "Fairy", 180, new Attack("X Blast", "90", List.of(), null)),
                defender(), seed));

        GameState after = applyAction(gameId, attack(P1, 0));

        assertEquals("X Blast", after.getPlayer1().getActivePokemon().getForbiddenAttackNextTurn(),
                "cantUseThisAttackNextTurn must record this exact attack name on the attacker through the real pipeline");
    }

    // ════════════════════════════════════════════════════════════════════
    // Family 5 — the Evosoda fix: EVOLVE_FROM_DECK PendingDecision flow
    // ════════════════════════════════════════════════════════════════════

    @Test
    @DisplayName("Evosoda (xy1-116): PLAY_TRAINER offers only in-play evolutions via EVOLVE_FROM_DECK, and "
            + "RESOLVE_SELECTION places the chosen card directly onto the matching in-play Pokémon "
            + "(counts as evolving) — proves the new PendingDecision type + ActionDispatcher branch end-to-end")
    void evosoda_evolvesInPlayPokemonDirectlyFromDeck() {
        String gameId = "b02-evosoda-" + UUID.randomUUID();

        PokemonCard chespin = new PokemonCard();
        chespin.setId("test-chespin");
        chespin.setName("Chespin");
        chespin.setSupertype("Pokémon");
        chespin.setHp(60);
        chespin.setStage(CardStage.BASIC);
        chespin.setSubtypes(List.of("Basic"));
        chespin.setTypes(List.of("Grass"));
        chespin.setRetreatCost(List.of());
        chespin.setWeaknesses(List.of());
        chespin.setResistances(List.of());
        chespin.setAttacks(List.of(new Attack("Tackle", "10", List.of(), null)));

        PokemonInPlay activeChespin = new PokemonInPlay();
        activeChespin.setCard(chespin);
        activeChespin.setAttachedEnergies(new ArrayList<>());
        activeChespin.setTurnsInPlay(2); // eligible: already in play, not played this turn

        PokemonCard quilladin = new PokemonCard();
        quilladin.setId("test-quilladin");
        quilladin.setName("Quilladin");
        quilladin.setSupertype("Pokémon");
        quilladin.setHp(90);
        quilladin.setStage(CardStage.STAGE_1);
        quilladin.setSubtypes(List.of("Stage 1"));
        quilladin.setEvolvesFrom("Chespin");
        quilladin.setTypes(List.of("Grass"));
        quilladin.setRetreatCost(List.of());

        TrainerCard evosoda = new TrainerCard();
        evosoda.setId("xy1-116");
        evosoda.setName("Evosoda");
        evosoda.setSupertype("Trainer");
        evosoda.setSubtypes(List.of("Item"));
        evosoda.setTrainerType(ar.edu.utn.frc.tup.piii.engine.enums.TrainerType.ITEM);

        GameState.PlayerState p1 = freshPlayerState(P1, activeChespin, new ArrayList<>(),
                new ArrayList<>(List.of(evosoda)), new ArrayList<>(List.of(quilladin)), false);
        GameState state = assembleGame(gameId, p1, defenderPlayerState(), 23L);
        persistGame(state);

        GameState afterPlay = applyAction(gameId, playTrainer(P1, 0, null));
        PendingDecision pending = afterPlay.getPendingDecision();
        assertNotNull(pending, "Evosoda must offer a PendingDecision when an in-play evolution exists in the deck");
        assertEquals("EVOLVE_FROM_DECK", pending.getType());
        assertTrue(pending.getRevealedOptions().contains("test-quilladin"),
                "the offered options must include the evolution that matches the in-play Chespin");

        GameState afterResolve = applyAction(gameId, resolveSelection(P1, "test-quilladin"));
        assertNull(afterResolve.getPendingDecision(), "resolution must clear the pending decision");
        PokemonCard activeCardNow = (PokemonCard) afterResolve.getPlayer1().getActivePokemon().getCard();
        assertEquals("Quilladin", activeCardNow.getName(),
                "the evolution must be placed directly onto the matching in-play Pokémon — not searched to hand");
        assertEquals(0, afterResolve.getPlayer1().getActivePokemon().getTurnsInPlay(),
                "placing the evolution counts as evolving — turnsInPlay resets just like a normal EVOLVE action");
    }

    // ════════════════════════════════════════════════════════════════════
    // Family 6 — Pokémon Catcher + Professor Juniper + the Item search/draw group
    // ════════════════════════════════════════════════════════════════════

    @Test
    @DisplayName("Pokémon Catcher (bw10-83): unconditional forced switch with NO coin flip (the BW-era printing, "
            + "unlike its xy1-149 errata reprint); Professor Juniper (bw10-84): discards hand and draws 7 — "
            + "both proven through real PLAY_TRAINER resolution")
    void pokemonCatcherAndProfessorJuniper_resolveThroughRealTrainerPlay() {
        long seed = 29L;

        String catcherGameId = "b02-catcher-" + UUID.randomUUID();
        TrainerCard catcher = item("bw10-83", "Pokémon Catcher");
        PokemonInPlay oppActive = simplePokemon("opp-active", "Opponent Active", "Colorless", 200);
        PokemonInPlay oppBench = simplePokemon("opp-bench-0", "Opponent Bench", "Colorless", 200);
        GameState.PlayerState p1Catcher = freshPlayerState(P1, simplePokemon("own-active", "Own Active", "Colorless", 200),
                new ArrayList<>(), new ArrayList<>(List.of(catcher)), new ArrayList<>(), false);
        GameState.PlayerState p2Catcher = freshPlayerState(P2, oppActive, new ArrayList<>(List.of(oppBench)),
                new ArrayList<>(), new ArrayList<>(), true);
        persistGame(assembleGame(catcherGameId, p1Catcher, p2Catcher, seed));

        GameState afterCatcher = applyAction(catcherGameId, playTrainer(P1, 0, 0));
        assertEquals(oppBench.getCard().getId(), afterCatcher.getPlayer2().getActivePokemon().getCard().getId(),
                "bench[0] must become the opponent's new Active — unconditional gustOpponent, no decision/flip needed "
                        + "(compared by id, not reference — persistGame round-trips state through JSON, creating new instances)");
        assertTrue(afterCatcher.getPlayer2().getBench().stream()
                        .anyMatch(p -> p.getCard().getId().equals(oppActive.getCard().getId())),
                "the old Active must be moved to the opponent's bench");
        assertEquals(seed, afterCatcher.getRngSeed(),
                "rngSeed must be untouched — this BW-era printing has no coin-flip language, unlike xy1-149's errata reprint");

        String juniperGameId = "b02-juniper-" + UUID.randomUUID();
        TrainerCard juniper = supporter("bw10-84", "Professor Juniper");
        List<Card> hand = new ArrayList<>(List.of(juniper, basicEnergy("Grass", "h1"), basicEnergy("Grass", "h2")));
        List<Card> deck = fillerDeck("juniper-deck", 9);
        GameState.PlayerState p1Juniper = freshPlayerState(P1, simplePokemon("own-active-2", "Own Active", "Colorless", 200),
                new ArrayList<>(), hand, deck, false);
        persistGame(assembleGame(juniperGameId, p1Juniper, defenderPlayerState(), seed));

        GameState afterJuniper = applyAction(juniperGameId, playTrainer(P1, 0, null));
        assertEquals(7, afterJuniper.getPlayer1().getHand().size(),
                "Professor Juniper must draw exactly 7 cards from the deck");
        assertEquals(3, afterJuniper.getPlayer1().getDiscardPile().size(),
                "the discard pile holds the rest of the old hand (2 Grass Energy, discarded by the "
                        + "Sycamore-pattern effect) plus Professor Juniper itself — ActionDispatcher.handlePlayTrainer "
                        + "adds the played Supporter to the same shared discard pile after the effect resolves "
                        + "(line 293), there is no separate Trainer discard slot");
    }

    @Test
    @DisplayName("Item search/selection group: Great Ball (xy1-118) and Max Revive (xy1-120) both set a "
            + "PendingDecision that RESOLVE_SELECTION completes — Great Ball -> hand, Max Revive -> top of deck")
    void itemSearchAndSelectionGroup_resolvesViaPendingDecision() {
        long seed = 31L;

        String greatBallGameId = "b02-greatball-" + UUID.randomUUID();
        TrainerCard greatBall = item("xy1-118", "Great Ball");
        PokemonCard wantedMon = simplePokemonCard("deck-pokemon-0", "Wanted Mon");
        List<Card> deck = new ArrayList<>(List.of(wantedMon));
        deck.addAll(fillerDeck("greatball-filler", 6));
        GameState.PlayerState p1GreatBall = freshPlayerState(P1, simplePokemon("own-active-3", "Own Active", "Colorless", 200),
                new ArrayList<>(), new ArrayList<>(List.of(greatBall)), deck, false);
        persistGame(assembleGame(greatBallGameId, p1GreatBall, defenderPlayerState(), seed));

        GameState afterPlay = applyAction(greatBallGameId, playTrainer(P1, 0, null));
        PendingDecision greatBallPending = afterPlay.getPendingDecision();
        assertNotNull(greatBallPending);
        assertEquals("SEARCH_POKEMON", greatBallPending.getType());
        assertTrue(greatBallPending.getRevealedOptions().contains("deck-pokemon-0"));

        GameState afterResolve = applyAction(greatBallGameId, resolveSelection(P1, "deck-pokemon-0"));
        assertNull(afterResolve.getPendingDecision());
        assertTrue(afterResolve.getPlayer1().getHand().stream().anyMatch(c -> "deck-pokemon-0".equals(c.getId())),
                "Great Ball must move the chosen Pokémon to hand");

        String maxReviveGameId = "b02-maxrevive-" + UUID.randomUUID();
        TrainerCard maxRevive = item("xy1-120", "Max Revive");
        PokemonCard koedMon = simplePokemonCard("discard-pokemon-0", "KO'd Mon");
        List<Card> hand = new ArrayList<>(List.of(maxRevive));
        GameState.PlayerState p1MaxRevive = freshPlayerState(P1, simplePokemon("own-active-4", "Own Active", "Colorless", 200),
                new ArrayList<>(), hand, fillerDeck("maxrevive-deck", 6), false);
        p1MaxRevive.getDiscardPile().add(koedMon);
        persistGame(assembleGame(maxReviveGameId, p1MaxRevive, defenderPlayerState(), seed));

        GameState afterMaxRevivePlay = applyAction(maxReviveGameId, playTrainer(P1, 0, null));
        PendingDecision maxRevivePending = afterMaxRevivePlay.getPendingDecision();
        assertNotNull(maxRevivePending);
        assertEquals("REVIVE_POKEMON", maxRevivePending.getType());
        assertTrue(maxRevivePending.getRevealedOptions().contains("discard-pokemon-0"));

        GameState afterMaxReviveResolve = applyAction(maxReviveGameId, resolveSelection(P1, "discard-pokemon-0"));
        assertNull(afterMaxReviveResolve.getPendingDecision());
        assertEquals("discard-pokemon-0", afterMaxReviveResolve.getPlayer1().getDeck().get(0).getId(),
                "Max Revive must place the revived Pokémon on top of the deck");
        assertTrue(afterMaxReviveResolve.getPlayer1().getDiscardPile().stream().noneMatch(c -> "discard-pokemon-0".equals(c.getId())));
    }

    @Test
    @DisplayName("Direct-effect Item/Supporter group: Professor's Letter (xy1-123) searches up to 2 basic Energies "
            + "straight to hand, and Cassius (xy1-115) returns a chosen Bench Pokémon + attachments to the deck — "
            + "both resolve without a PendingDecision")
    void directEffectItemAndSupporterGroup_resolveWithoutPendingDecision() {
        long seed = 37L;

        String letterGameId = "b02-profletter-" + UUID.randomUUID();
        TrainerCard letter = item("xy1-123", "Professor's Letter");
        List<Card> letterDeck = new ArrayList<>(List.of(
                basicEnergy("Fire", "deck-energy-fire"), basicEnergy("Water", "deck-energy-water")));
        letterDeck.addAll(fillerDeck("profletter-filler", 5));
        GameState.PlayerState p1Letter = freshPlayerState(P1, simplePokemon("own-active-5", "Own Active", "Colorless", 200),
                new ArrayList<>(), new ArrayList<>(List.of(letter)), letterDeck, false);
        persistGame(assembleGame(letterGameId, p1Letter, defenderPlayerState(), seed));

        GameState afterLetter = applyAction(letterGameId, playTrainer(P1, 0, null));
        assertTrue(afterLetter.getPlayer1().getHand().stream().anyMatch(c -> "deck-energy-fire".equals(c.getId())));
        assertTrue(afterLetter.getPlayer1().getHand().stream().anyMatch(c -> "deck-energy-water".equals(c.getId())));
        assertNull(afterLetter.getPendingDecision(), "Professor's Letter resolves directly — no selection required");

        String cassiusGameId = "b02-cassius-" + UUID.randomUUID();
        TrainerCard cassius = supporter("xy1-115", "Cassius");
        PokemonInPlay benchMon = simplePokemon("bench-pokemon-0", "Bench Mon", "Colorless", 100);
        benchMon.getAttachedEnergies().add(basicEnergy("Colorless", "bench-energy-0"));
        GameState.PlayerState p1Cassius = freshPlayerState(P1, simplePokemon("own-active-6", "Own Active", "Colorless", 200),
                new ArrayList<>(List.of(benchMon)), new ArrayList<>(List.of(cassius)), fillerDeck("cassius-deck", 4), false);
        persistGame(assembleGame(cassiusGameId, p1Cassius, defenderPlayerState(), seed));

        GameState afterCassius = applyAction(cassiusGameId, playTrainer(P1, 0, 0));
        assertTrue(afterCassius.getPlayer1().getBench().isEmpty(), "the targeted bench Pokémon must be removed");
        assertTrue(afterCassius.getPlayer1().getDeck().stream().anyMatch(c -> "bench-pokemon-0".equals(c.getId())));
        assertTrue(afterCassius.getPlayer1().getDeck().stream().anyMatch(c -> "bench-energy-0".equals(c.getId())));
        assertNull(afterCassius.getPendingDecision(), "Cassius resolves directly — no selection required");
    }

    // ════════════════════════════════════════════════════════════════════
    // Family 7 — the two Pokémon Tools: passive attacker-bonus wiring
    // ════════════════════════════════════════════════════════════════════

    @Test
    @DisplayName("Pokémon Tool passives: Muscle Band (xy1-121) adds a flat +20 to the bearer's attacks against "
            + "the opponent's Active, and Silver Bangle (bw10-88) adds +30 specifically against Pokémon-EX "
            + "(excluding EX bearers) — both proven through `modifyAttackerBonus` wiring in real attack resolution")
    void pokemonTools_modifyAttackerBonusWiring_addsBonusBeforeWeaknessResistance() {
        long seed = 41L;

        String muscleBandGameId = "b02-muscleband-" + UUID.randomUUID();
        PokemonInPlay muscleBandBearer = pokemon("test-muscleband-bearer", "Muscle Band Bearer", "Colorless", 120,
                new Attack("Tackle", "20", List.of(), null));
        muscleBandBearer.setAttachedTool(item("xy1-121", "Muscle Band"));
        persistGame(buildSinglePokemonGame(muscleBandGameId, muscleBandBearer, defender(), seed));

        GameState afterMuscleBand = applyAction(muscleBandGameId, attack(P1, 0));
        assertEquals(4, afterMuscleBand.getPlayer2().getActivePokemon().getDamageCounters(),
                "20 base + 20 Muscle Band bonus = 40 dmg = 4 counters — modifyAttackerBonus must feed the real damage calc");

        String silverBangleGameId = "b02-silverbangle-" + UUID.randomUUID();
        PokemonInPlay silverBangleBearer = pokemon("test-silverbangle-bearer", "Silver Bangle Bearer", "Colorless", 120,
                new Attack("Tackle", "20", List.of(), null));
        silverBangleBearer.setAttachedTool(item("bw10-88", "Silver Bangle"));
        PokemonCard exDefenderCard = simplePokemonCard("test-ex-defender", "EX Defender");
        exDefenderCard.setSubtypes(List.of("Basic", "EX"));
        exDefenderCard.setEx(true);
        exDefenderCard.setHp(DEFENDER_HP);
        PokemonInPlay exDefender = new PokemonInPlay();
        exDefender.setCard(exDefenderCard);
        exDefender.setAttachedEnergies(new ArrayList<>());
        exDefender.setTurnsInPlay(1);
        persistGame(buildSinglePokemonGame(silverBangleGameId, silverBangleBearer, defenderState(exDefender), seed));

        GameState afterSilverBangle = applyAction(silverBangleGameId, attack(P1, 0));
        assertEquals(5, afterSilverBangle.getPlayer2().getActivePokemon().getDamageCounters(),
                "20 base + 30 Silver Bangle bonus (defender is Pokémon-EX, bearer is not) = 50 dmg = 5 counters");
    }

    // ════════════════════════════════════════════════════════════════════
    // Family 7 — integration-evidence gap closers: bw10-12, bw10-30, bw10-73,
    // xy1-70, xy1-81, xy1-114 lacked an integrationTests citation after Task 7's
    // promotion (CardCertificationManifestCoverageTest.isComplete() requires one).
    // Each scenario drives its own cardId's printed attack through the real
    // pipeline and asserts a genuine, card-specific outcome — never a vacuous
    // "damage > 0" check, since Cut Down (xy1-81) prints 0 base damage and would
    // make such a check meaningless for that card.
    // ════════════════════════════════════════════════════════════════════

    @ParameterizedTest(name = "{0}")
    @MethodSource("gapCoverageScenarios")
    @DisplayName("integration-evidence gap closer: drives the cardId's printed attack through the real "
            + "action -> AttackPipeline -> EffectRegistry -> persisted-state flow and asserts a genuine "
            + "per-card outcome — guaranteed self-Energy discard (bw10-12 Ember, bw10-30 Giga Frost) or "
            + "ifHeads opponent-Energy discard (bw10-73 Destructive Beam, xy1-70 Crunch, xy1-81 Cut Down, "
            + "xy1-114 Energy Cutoff) — proving the wiring independently of each card's contract test")
    void gapCoverage_resolvesThroughRealPipelineWithGenuineOutcome(GapCoverageScenario s) {
        long seed = s.kind() == GapEffectKind.SELF_ENERGY_DISCARD_GUARANTEED ? 0L : headsSeed();
        String gameId = "b02-gap-" + s.cardId() + "-" + UUID.randomUUID();

        PokemonInPlay attacker = pokemon(s.cardId(), s.pokemonName(), s.attackerType(), 150,
                new Attack(s.attackName(), s.baseDamage(), List.of(), null));
        GameState.PlayerState defenderPlayer = defender();

        switch (s.kind()) {
            case SELF_ENERGY_DISCARD_GUARANTEED -> attacker.getAttachedEnergies().addAll(List.of(
                    basicEnergy(s.attackerType(), s.cardId() + "-energy-0"),
                    basicEnergy(s.attackerType(), s.cardId() + "-energy-1"),
                    basicEnergy("Colorless", s.cardId() + "-energy-2")));
            case OPPONENT_ENERGY_DISCARD_ON_HEADS -> defenderPlayer.getActivePokemon().getAttachedEnergies()
                    .add(basicEnergy("Colorless", s.cardId() + "-defender-energy-0"));
        }

        persistGame(buildSinglePokemonGame(gameId, attacker, defenderPlayer, seed));
        GameState after = applyAction(gameId, attack(P1, 0));

        switch (s.kind()) {
            case SELF_ENERGY_DISCARD_GUARANTEED -> {
                assertTrue(after.getPlayer1().getActivePokemon().getAttachedEnergies().size() < 3,
                        s.label() + ": must unconditionally discard at least one of the attacker's own "
                                + "attached Energy — proving the guaranteed self-discard rider is wired "
                                + "through the real pipeline");
                assertFalse(after.getPlayer1().getDiscardPile().isEmpty(),
                        s.label() + ": the discarded Energy must land in the attacker's discard pile, not vanish");
            }
            case OPPONENT_ENERGY_DISCARD_ON_HEADS -> {
                assertTrue(after.getPlayer2().getActivePokemon().getAttachedEnergies().isEmpty(),
                        s.label() + ": a heads flip must discard the defender's only attached Energy — "
                                + "proving the ifHeads(discardEnergyFromDefender) composition is wired through "
                                + "the real pipeline regardless of the attack's printed base damage "
                                + "(Cut Down prints 0 — this assertion does not depend on damage dealt)");
                assertFalse(after.getPlayer2().getDiscardPile().isEmpty(),
                        s.label() + ": the discarded Energy must land in the defender's discard pile, not vanish");
            }
        }
    }

    private enum GapEffectKind { SELF_ENERGY_DISCARD_GUARANTEED, OPPONENT_ENERGY_DISCARD_ON_HEADS }

    private record GapCoverageScenario(String cardId, String pokemonName, String attackerType,
                                       String attackName, String baseDamage, GapEffectKind kind) {
        String label() {
            return cardId + " — " + pokemonName + "'s " + attackName + " (" + baseDamage + " base dmg)";
        }

        @Override
        public String toString() {
            return label();
        }
    }

    private static Stream<Arguments> gapCoverageScenarios() {
        return Stream.of(
                gap("bw10-12", "Larvesta", "Fire", "Ember", "30", GapEffectKind.SELF_ENERGY_DISCARD_GUARANTEED),
                gap("bw10-30", "Kyurem-EX", "Water", "Giga Frost", "120", GapEffectKind.SELF_ENERGY_DISCARD_GUARANTEED),
                gap("bw10-73", "Porygon2", "Colorless", "Destructive Beam", "60", GapEffectKind.OPPONENT_ENERGY_DISCARD_ON_HEADS),
                gap("xy1-70", "Krokorok", "Darkness", "Crunch", "50", GapEffectKind.OPPONENT_ENERGY_DISCARD_ON_HEADS),
                gap("xy1-81", "Pawniard", "Metal", "Cut Down", "0", GapEffectKind.OPPONENT_ENERGY_DISCARD_ON_HEADS),
                gap("xy1-114", "Furfrou", "Colorless", "Energy Cutoff", "10", GapEffectKind.OPPONENT_ENERGY_DISCARD_ON_HEADS)
        );
    }

    private static Arguments gap(String cardId, String pokemonName, String attackerType,
                                 String attackName, String baseDamage, GapEffectKind kind) {
        GapCoverageScenario s = new GapCoverageScenario(cardId, pokemonName, attackerType, attackName, baseDamage, kind);
        return Arguments.of(Named.of(s.label(), s));
    }

    // ════════════════════════════════════════════════════════════════════
    // Shared fixtures
    // ════════════════════════════════════════════════════════════════════

    private GameState buildSinglePokemonGame(String gameId, PokemonInPlay attacker, GameState.PlayerState p2, long seed) {
        return buildGame(gameId, attacker, List.of(), p2, List.of(), seed);
    }

    private GameState buildSinglePokemonGame(String gameId, PokemonInPlay attacker, PokemonInPlay defenderActive, long seed) {
        return buildGame(gameId, attacker, List.of(), defenderState(defenderActive), List.of(), seed);
    }

    private GameState buildGame(String gameId, PokemonInPlay p1Active, List<PokemonInPlay> p1Bench,
                                GameState.PlayerState p2, List<Card> p1Hand, long seed) {
        GameState.PlayerState p1 = freshPlayerState(P1, p1Active, p1Bench, new ArrayList<>(p1Hand),
                fillerDeck("p1-deck", 6), false);
        return assembleGame(gameId, p1, p2, seed);
    }

    private GameState assembleGame(String gameId, GameState.PlayerState p1, GameState.PlayerState p2, long seed) {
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

    private GameState.PlayerState freshPlayerState(String playerId, PokemonInPlay active, List<PokemonInPlay> bench,
                                                    List<Card> hand, List<Card> deck, boolean firstPlayer) {
        GameState.PlayerState p = new GameState.PlayerState();
        p.setPlayerId(playerId);
        p.setPlayerName(playerId.equals(P1) ? "Player 1" : "Player 2");
        p.setActivePokemon(active);
        p.setBench(new ArrayList<>(bench));
        p.setHand(new ArrayList<>(hand));
        p.setDeck(new ArrayList<>(deck));
        p.setDiscardPile(new ArrayList<>());
        p.setPrizeCards(buildPrizeCards(playerId, 6));
        p.setFirstPlayer(firstPlayer);
        p.setHasPlayedFirstTurn(true);
        return p;
    }

    /** A durable Colorless punching-bag Active that survives every hit in this suite (DEFENDER_HP). */
    private GameState.PlayerState defender() {
        return defenderState(simplePokemon("test-defender-active", "Defender Active", "Colorless", DEFENDER_HP));
    }

    private GameState.PlayerState defenderState(PokemonInPlay active) {
        return defenderPlayerStateWithActive(active);
    }

    private GameState.PlayerState defenderPlayerState() {
        return defenderPlayerStateWithActive(simplePokemon("test-defender-active", "Defender Active", "Colorless", DEFENDER_HP));
    }

    private GameState.PlayerState defenderPlayerStateWithActive(PokemonInPlay active) {
        GameState.PlayerState p2 = new GameState.PlayerState();
        p2.setPlayerId(P2);
        p2.setPlayerName("Player 2");
        p2.setActivePokemon(active);
        p2.setBench(new ArrayList<>());
        p2.setHand(new ArrayList<>());
        p2.setDeck(fillerDeck("p2-deck", 6));
        p2.setDiscardPile(new ArrayList<>());
        p2.setPrizeCards(buildPrizeCards(P2, 6));
        p2.setFirstPlayer(true);
        p2.setHasPlayedFirstTurn(true);
        return p2;
    }

    /** An attacker Pokémon (real cardId/attack name so the EffectRegistry resolves the actual effect under test). */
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

    private PokemonInPlay pokemonWithEnergies(String cardId, String name, String type, int hp, Attack attack, int energyCount) {
        PokemonInPlay pip = pokemon(cardId, name, type, hp, attack);
        for (int i = 0; i < energyCount; i++) {
            pip.getAttachedEnergies().add(basicEnergy(type, cardId + "-energy-" + i));
        }
        return pip;
    }

    /** A no-attacks filler Pokémon (defender / bench padding) — never the subject of any assertion. */
    private PokemonInPlay simplePokemon(String cardId, String name, String type, int hp) {
        PokemonCard card = simplePokemonCard(cardId, name);
        card.setHp(hp);
        card.setTypes(List.of(type));

        PokemonInPlay pip = new PokemonInPlay();
        pip.setCard(card);
        pip.setAttachedEnergies(new ArrayList<>());
        pip.setTurnsInPlay(1);
        return pip;
    }

    private PokemonCard simplePokemonCard(String cardId, String name) {
        PokemonCard card = new PokemonCard();
        card.setId(cardId);
        card.setName(name);
        card.setSupertype("Pokémon");
        card.setHp(100);
        card.setStage(CardStage.BASIC);
        card.setSubtypes(new ArrayList<>(List.of("Basic")));
        card.setTypes(List.of("Colorless"));
        card.setRetreatCost(List.of());
        card.setWeaknesses(List.of());
        card.setResistances(List.of());
        card.setAttacks(List.of());
        return card;
    }

    private PokemonInPlay fillerBench(String cardId) {
        return simplePokemon(cardId, "Filler Bench", "Colorless", 100);
    }

    private TrainerCard item(String cardId, String name) {
        TrainerCard t = new TrainerCard();
        t.setId(cardId);
        t.setName(name);
        t.setSupertype("Trainer");
        t.setSubtypes(List.of("Item"));
        t.setTrainerType(ar.edu.utn.frc.tup.piii.engine.enums.TrainerType.ITEM);
        return t;
    }

    private TrainerCard supporter(String cardId, String name) {
        TrainerCard t = new TrainerCard();
        t.setId(cardId);
        t.setName(name);
        t.setSupertype("Trainer");
        t.setSubtypes(List.of("Supporter"));
        t.setTrainerType(ar.edu.utn.frc.tup.piii.engine.enums.TrainerType.SUPPORTER);
        return t;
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

    private EnergyCard basicEnergy(String type, String id) {
        EnergyCard energy = new EnergyCard();
        energy.setId(id);
        energy.setName(type + " Energy");
        energy.setSupertype("Energy");
        energy.setSubtypes(List.of("Basic"));
        return energy;
    }

    // ── Coin-flip helpers (mirrors EffectsG10Test's brute-force seed search over CoinFlipper's exact RNG chain) ──

    private long headsSeed() {
        for (long s = 0L; s < 100_000L; s++) {
            if (murmur3Flip(s)) {
                return s;
            }
        }
        throw new IllegalStateException("No heads seed found");
    }

    private int countHeads(long startSeed, int n) {
        long seed = startSeed;
        int heads = 0;
        for (int i = 0; i < n; i++) {
            if (murmur3Flip(seed)) {
                heads++;
            }
            seed++;
        }
        return heads;
    }

    // ── Action builders ──────────────────────────────────────────────────

    private ActionRequest attack(String playerId, int attackIndex) {
        return new ActionRequest("ATTACK", playerId, null, null, attackIndex, null, null, null, null, null, null, null, null);
    }

    private ActionRequest playTrainer(String playerId, int handIndex, Integer targetBenchIndex) {
        return new ActionRequest("PLAY_TRAINER", playerId, handIndex, targetBenchIndex, null, null, null, null, null, null, null, null, null);
    }

    private ActionRequest resolveSelection(String playerId, String selectedCardId) {
        return new ActionRequest("RESOLVE_SELECTION", playerId, null, null, null, null, null, null, null, null, selectedCardId, null, null);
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
