package ar.edu.utn.frc.tup.piii.engine.effects;

import ar.edu.utn.frc.tup.piii.engine.attack.AttackContext;
import ar.edu.utn.frc.tup.piii.engine.attack.handlers.AttackFailFlipHandler;
import ar.edu.utn.frc.tup.piii.engine.damage.DamageCalculator;
import ar.edu.utn.frc.tup.piii.engine.effects.registry.EffectRegistry;
import ar.edu.utn.frc.tup.piii.engine.effects.registry.EffectRegistryFactory;
import ar.edu.utn.frc.tup.piii.engine.energy.EnergyCostMatcher;
import ar.edu.utn.frc.tup.piii.engine.enums.EnergyType;
import ar.edu.utn.frc.tup.piii.engine.enums.ExclusiveStatusCondition;
import ar.edu.utn.frc.tup.piii.engine.events.GameEvent;
import ar.edu.utn.frc.tup.piii.engine.setup.CoinFlipper;
import ar.edu.utn.frc.tup.piii.engine.state.GameState;
import ar.edu.utn.frc.tup.piii.engine.state.PokemonInPlay;
import ar.edu.utn.frc.tup.piii.engine.state.StatusEffectSet;
import ar.edu.utn.frc.tup.piii.engine.status.StatusEffectManager;
import ar.edu.utn.frc.tup.piii.engine.victory.KnockoutResolver;
import ar.edu.utn.frc.tup.piii.engine.victory.VictoryConditionChecker;
import ar.edu.utn.frc.tup.piii.exceptions.RuleViolationException;
import ar.edu.utn.frc.tup.piii.models.Attack;
import ar.edu.utn.frc.tup.piii.models.Card;
import ar.edu.utn.frc.tup.piii.models.EnergyCard;
import ar.edu.utn.frc.tup.piii.models.PokemonCard;
import ar.edu.utn.frc.tup.piii.models.TrainerCard;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Contract tests for G27 effects: Batch 14 — sv3pt5 Kanto evolutions (abilities & structural effects).
 * Certified: sv3pt5-12 Butterfree, 85 Dodrio, 93 Haunter, 97 Hypno, 101 Electrode, 104 Cubone,
 *            107 Hitmonchan, 110 Weezing, 113 Chansey, 117 Seadra, 121 Starmie,
 *            122/179 Mr. Mime, 130 Gyarados, 143 Snorlax.
 * Certified in G29/Batch 16: sv3pt5-137 Porygon — Conversion 4 (dynamic Weakness-type override).
 */
class EffectsG27Test {

    private EffectRegistry registry;
    private GameState state;
    private PokemonInPlay p1Active;
    private PokemonInPlay p2Active;
    private List<GameEvent> events;
    private CoinFlipper flipper;
    private StatusEffectManager statusMgr;

    @BeforeEach
    void setUp() {
        registry = EffectRegistryFactory.build();
        flipper = new CoinFlipper();
        statusMgr = new StatusEffectManager(flipper);
        events = new ArrayList<>();
        p1Active = pokemon("g27-attacker", 200);
        p2Active = pokemon("g27-defender", 200);
        state = buildState();
        state.getPlayer1().setActivePokemon(p1Active);
        state.getPlayer2().setActivePokemon(p2Active);
    }

    // ── Butterfree Whirlwind (forced opponent bench switch) ──────────────────

    @Test
    @DisplayName("Whirlwind — switches the opponent's Active with the chosen Benched Pokémon")
    void whirlwind_switchesOpponentActive() {
        PokemonInPlay benched = pokemon("opp-bench", 100);
        state.getPlayer2().getBench().add(benched);
        AttackContext ctx = buildCtx("sv3pt5-12", "Whirlwind", "60");
        ctx.setAttackTargetBenchIndex(0);
        registry.forAttack("sv3pt5-12", "Whirlwind").ifPresent(e -> e.applyAfterDamage(ctx));
        assertSame(benched, state.getPlayer2().getActivePokemon(), "Benched Pokémon promoted");
        assertTrue(state.getPlayer2().getBench().contains(p2Active), "Old Active moved to Bench");
    }

    @Test
    @DisplayName("Whirlwind (sv3pt5-12) registered")
    void whirlwind_registrationSmoke() {
        assertTrue(registry.forAttack("sv3pt5-12", "Whirlwind").isPresent());
    }

    // ── Butterfree Bye-Bye Flight ─────────────────────────────────────────────

    @Test
    @DisplayName("Bye-Bye Flight — shuffles target and self (with attachments) into the decks")
    void byeByeFlight_shufflesTargetAndSelfIntoDecks() {
        PokemonInPlay oppBenched = pokemon("opp-bench", 100);
        oppBenched.getAttachedEnergies().add(waterEnergy("ob-e1"));
        state.getPlayer2().getBench().add(oppBenched);
        PokemonInPlay ownBenched = pokemon("own-bench", 100);
        state.getPlayer1().getBench().add(ownBenched);
        p1Active.getAttachedEnergies().add(waterEnergy("self-e1"));

        AttackContext ctx = buildCtx("sv3pt5-12", "Bye-Bye Flight", "");
        ctx.setAttackTargetBenchIndex(0);
        registry.forAttack("sv3pt5-12", "Bye-Bye Flight").ifPresent(e -> e.applyAfterDamage(ctx));

        assertTrue(state.getPlayer2().getBench().isEmpty(), "Opponent bench slot vacated");
        assertEquals(2, state.getPlayer2().getDeck().size(), "Target card + its energy in opponent deck");
        assertEquals(2, state.getPlayer1().getDeck().size(), "Self card + its energy in own deck");
        assertSame(ownBenched, state.getPlayer1().getActivePokemon(),
                "First Benched Pokémon auto-promoted after self leaves play");
    }

    @Test
    @DisplayName("Bye-Bye Flight — opponent has no Benched Pokémon: attack does nothing")
    void byeByeFlight_noOpponentBench_doesNothing() {
        AttackContext ctx = buildCtx("sv3pt5-12", "Bye-Bye Flight", "");
        registry.forAttack("sv3pt5-12", "Bye-Bye Flight").ifPresent(e -> e.applyAfterDamage(ctx));
        assertSame(p1Active, state.getPlayer1().getActivePokemon(), "Self stays in play");
        assertEquals(0, state.getPlayer1().getDeck().size(), "Nothing shuffled into own deck");
        assertEquals(0, state.getPlayer2().getDeck().size(), "Nothing shuffled into opponent deck");
    }

    @Test
    @DisplayName("Bye-Bye Flight (sv3pt5-12) registered")
    void byeByeFlight_registrationSmoke() {
        assertTrue(registry.forAttack("sv3pt5-12", "Bye-Bye Flight").isPresent());
    }

    // ── Dodrio Zooming Draw (ability) + Ballistic Beak ───────────────────────

    @Test
    @DisplayName("Zooming Draw — puts 1 damage counter on self and draws a card")
    void zoomingDraw_counterAndDraw() {
        state.getPlayer1().getDeck().add(waterEnergy("deck-1"));
        registry.forAbility("sv3pt5-85").ifPresent(a -> a.apply(abilityCtx(p1Active, null)));
        assertEquals(1, p1Active.getDamageCounters(), "1 damage counter placed on self");
        assertEquals(1, state.getPlayer1().getHand().size(), "1 card drawn");
        assertEquals(0, state.getPlayer1().getDeck().size());
    }

    @Test
    @DisplayName("Zooming Draw — empty deck: counter still placed, no draw")
    void zoomingDraw_emptyDeck_noDraw() {
        registry.forAbility("sv3pt5-85").ifPresent(a -> a.apply(abilityCtx(p1Active, null)));
        assertEquals(1, p1Active.getDamageCounters());
        assertEquals(0, state.getPlayer1().getHand().size(), "No card drawn from empty deck");
    }

    @Test
    @DisplayName("Ballistic Beak — +30 per damage counter on this Pokémon")
    void ballisticBeak_plus30PerOwnCounter() {
        p1Active.setDamageCounters(4);
        AttackContext ctx = buildCtx("sv3pt5-85", "Ballistic Beak", "10");
        registry.forAttack("sv3pt5-85", "Ballistic Beak").ifPresent(e -> e.modifyDamage(ctx));
        assertEquals(120, ctx.getBonusDamage(), "4 counters × 30 = 120 bonus");
    }

    @Test
    @DisplayName("Ballistic Beak — no counters: no bonus")
    void ballisticBeak_noCounters_noBonus() {
        AttackContext ctx = buildCtx("sv3pt5-85", "Ballistic Beak", "10");
        registry.forAttack("sv3pt5-85", "Ballistic Beak").ifPresent(e -> e.modifyDamage(ctx));
        assertEquals(0, ctx.getBonusDamage());
    }

    @Test
    @DisplayName("Dodrio (sv3pt5-85) ability and attack registered")
    void dodrio_registrationSmoke() {
        assertTrue(registry.forAbility("sv3pt5-85").isPresent());
        assertTrue(registry.forAttack("sv3pt5-85", "Ballistic Beak").isPresent());
    }

    // ── Haunter (Spirit Return not dispatched; Mumble pure damage) ───────────

    @Test
    @DisplayName("Haunter — Mumble is pure damage (no effect registered); Spirit Return not dispatched")
    void haunter_mumble_noRegisteredEffect() {
        assertFalse(registry.forAttack("sv3pt5-93", "Mumble").isPresent(),
                "Mumble is fixed damage; base damage applies");
        assertFalse(registry.forAbility("sv3pt5-93").isPresent(),
                "Spirit Return (optional evolve trigger with discard selection) not dispatched");
    }

    // ── Hypno Here for Hypnosis (onEvolvePlayed → opponent Active Asleep) ────

    @Test
    @DisplayName("Here for Hypnosis — evolving makes the opponent's Active Pokémon Asleep")
    void hereForHypnosis_opponentActiveAsleep() {
        PokemonInPlay hypno = pokemon("sv3pt5-97", 110);
        state.getPlayer1().getBench().add(hypno);
        registry.forPassive("sv3pt5-97")
                .ifPresent(pe -> pe.onEvolvePlayed(hypno, state, events::add));
        assertEquals(ExclusiveStatusCondition.ASLEEP,
                p2Active.getStatusConditions().getExclusiveCondition(),
                "Opponent's Active should be Asleep");
    }

    @Test
    @DisplayName("Here for Hypnosis — no opponent Active: no exception")
    void hereForHypnosis_noOpponentActive_noop() {
        state.getPlayer2().setActivePokemon(null);
        PokemonInPlay hypno = pokemon("sv3pt5-97", 110);
        state.getPlayer1().getBench().add(hypno);
        assertDoesNotThrow(() -> registry.forPassive("sv3pt5-97")
                .ifPresent(pe -> pe.onEvolvePlayed(hypno, state, events::add)));
    }

    @Test
    @DisplayName("Hypno — Super Psy Bolt is pure damage (no effect registered)")
    void hypno_superPsyBolt_noRegisteredEffect() {
        assertFalse(registry.forAttack("sv3pt5-97", "Super Psy Bolt").isPresent());
        assertTrue(registry.forPassive("sv3pt5-97").isPresent(), "Here for Hypnosis registered");
    }

    // ── Electrode Bang Boom Chain ─────────────────────────────────────────────

    @Test
    @DisplayName("Bang Boom Chain — discards 2 selected Tools: +80 and Tools in discard pile")
    void bangBoomChain_discardsTwoTools_plus80() {
        p1Active.getAttachedTools().add(tool("t1"));
        PokemonInPlay benched = pokemon("own-bench", 100);
        benched.getAttachedTools().add(tool("t2"));
        state.getPlayer1().getBench().add(benched);

        AttackContext ctx = buildCtx("sv3pt5-101", "Bang Boom Chain", "20");
        ctx.setSelectedCardIds(List.of("t1", "t2"));
        registry.forAttack("sv3pt5-101", "Bang Boom Chain").ifPresent(e -> e.modifyDamage(ctx));

        assertEquals(80, ctx.getBonusDamage(), "2 Tools × 40 = 80 bonus");
        assertEquals(2, state.getPlayer1().getDiscardPile().size(), "Both Tools discarded");
        assertTrue(p1Active.getAttachedTools().isEmpty());
        assertTrue(benched.getAttachedTools().isEmpty());
    }

    @Test
    @DisplayName("Bang Boom Chain — no selection: no bonus, nothing discarded")
    void bangBoomChain_noSelection_noBonus() {
        p1Active.getAttachedTools().add(tool("t1"));
        AttackContext ctx = buildCtx("sv3pt5-101", "Bang Boom Chain", "20");
        registry.forAttack("sv3pt5-101", "Bang Boom Chain").ifPresent(e -> e.modifyDamage(ctx));
        assertEquals(0, ctx.getBonusDamage());
        assertEquals(1, p1Active.getAttachedTools().size(), "Tool stays attached");
    }

    @Test
    @DisplayName("Electrode — Electro Ball is pure damage (no effect registered)")
    void electrode_electroBall_noRegisteredEffect() {
        assertFalse(registry.forAttack("sv3pt5-101", "Electro Ball").isPresent());
        assertTrue(registry.forAttack("sv3pt5-101", "Bang Boom Chain").isPresent());
    }

    // ── Cubone Cheering Bone (allyAttackBonus) + Hit Twice ───────────────────

    @Test
    @DisplayName("Cheering Bone — Cubone on Bench, Marowak attacking the opponent's Active: +30")
    void cheeringBone_benchedCubone_marowakAttacker_plus30() {
        PokemonInPlay cubone = pokemon("sv3pt5-104", 70);
        state.getPlayer1().getBench().add(cubone);
        p1Active.getCard().setName("Marowak");
        AttackContext ctx = buildCtx("sv3pt5-105", "Bone Beatdown", "60");
        int bonus = registry.forPassive("sv3pt5-104")
                .map(pe -> pe.allyAttackBonus(cubone, ctx)).orElse(0);
        assertEquals(30, bonus);
    }

    @Test
    @DisplayName("Cheering Bone — Cubone in the Active Spot: no bonus")
    void cheeringBone_activeCubone_noBonus() {
        PokemonInPlay cubone = pokemon("sv3pt5-104", 70);
        state.getPlayer1().setActivePokemon(cubone);
        cubone.getCard().setName("Marowak"); // even if the attacker matched, holder must be benched
        AttackContext ctx = buildCtx("sv3pt5-105", "Bone Beatdown", "60");
        ctx.setAttacker(cubone);
        int bonus = registry.forPassive("sv3pt5-104")
                .map(pe -> pe.allyAttackBonus(cubone, ctx)).orElse(0);
        assertEquals(0, bonus, "Holder must be on the Bench");
    }

    @Test
    @DisplayName("Cheering Bone — non-Marowak attacker: no bonus")
    void cheeringBone_nonMarowakAttacker_noBonus() {
        PokemonInPlay cubone = pokemon("sv3pt5-104", 70);
        state.getPlayer1().getBench().add(cubone);
        AttackContext ctx = buildCtx("g27-attacker", "Tackle", "20");
        int bonus = registry.forPassive("sv3pt5-104")
                .map(pe -> pe.allyAttackBonus(cubone, ctx)).orElse(0);
        assertEquals(0, bonus);
    }

    @Test
    @DisplayName("Hit Twice — 2 heads: 20 damage")
    void hitTwice_twoHeads_20damage() {
        state.setRngSeed(findSeedForNHeads(2, 2));
        AttackContext ctx = buildCtx("sv3pt5-104", "Hit Twice", "10");
        registry.forAttack("sv3pt5-104", "Hit Twice").ifPresent(e -> e.modifyDamage(ctx));
        assertEquals(20, ctx.getBaseDamageOverride(), "2 heads × 10 = 20");
    }

    @Test
    @DisplayName("Hit Twice — 0 heads: 0 damage")
    void hitTwice_zeroHeads_zeroDamage() {
        state.setRngSeed(findSeedForNHeads(0, 2));
        AttackContext ctx = buildCtx("sv3pt5-104", "Hit Twice", "10");
        registry.forAttack("sv3pt5-104", "Hit Twice").ifPresent(e -> e.modifyDamage(ctx));
        assertEquals(0, ctx.getBaseDamageOverride());
    }

    @Test
    @DisplayName("Cubone (sv3pt5-104) passive and attack registered")
    void cubone_registrationSmoke() {
        assertTrue(registry.forPassive("sv3pt5-104").isPresent());
        assertTrue(registry.forAttack("sv3pt5-104", "Hit Twice").isPresent());
    }

    // ── Hitmonchan Counterattack + Excited Punch ─────────────────────────────

    @Test
    @DisplayName("Counterattack — Active Hitmonchan damaged: 3 counters on the attacker")
    void counterattack_activeDamaged_threeCountersOnAttacker() {
        PokemonInPlay hitmonchan = pokemon("sv3pt5-107", 120);
        state.getPlayer2().setActivePokemon(hitmonchan);
        AttackContext ctx = buildCtx("g27-attacker", "Tackle", "60");
        ctx.setDefender(hitmonchan);
        ctx.setFinalDamage(60);
        registry.forPassive("sv3pt5-107")
                .ifPresent(pe -> pe.afterDamagedByAttack(hitmonchan, ctx));
        assertEquals(3, p1Active.getDamageCounters(), "Attacker takes 3 damage counters");
    }

    @Test
    @DisplayName("Counterattack — Benched Hitmonchan damaged: no counters")
    void counterattack_benchedDamaged_noCounters() {
        PokemonInPlay hitmonchan = pokemon("sv3pt5-107", 120);
        state.getPlayer2().getBench().add(hitmonchan);
        AttackContext ctx = buildCtx("g27-attacker", "Snipe", "30");
        ctx.setDefender(hitmonchan);
        ctx.setFinalDamage(30);
        registry.forPassive("sv3pt5-107")
                .ifPresent(pe -> pe.afterDamagedByAttack(hitmonchan, ctx));
        assertEquals(0, p1Active.getDamageCounters(), "Only fires in the Active Spot");
    }

    @Test
    @DisplayName("Excited Punch — sets +60 self attack boost for next turn")
    void excitedPunch_setsNextTurnBoost60() {
        AttackContext ctx = buildCtx("sv3pt5-107", "Excited Punch", "60");
        registry.forAttack("sv3pt5-107", "Excited Punch").ifPresent(e -> e.applyAfterDamage(ctx));
        assertEquals(60, p1Active.getNextTurnAttackBoost());
    }

    @Test
    @DisplayName("Hitmonchan (sv3pt5-107) passive and attack registered")
    void hitmonchan_registrationSmoke() {
        assertTrue(registry.forPassive("sv3pt5-107").isPresent());
        assertTrue(registry.forAttack("sv3pt5-107", "Excited Punch").isPresent());
    }

    // ── Weezing Let's Have a Blast + Spinning Fumes ──────────────────────────

    @Test
    @DisplayName("Let's Have a Blast — heads: the Attacking Pokémon is Knocked Out (lethal counters)")
    void letsHaveABlast_heads_attackerLethalCounters() {
        state.setRngSeed(findSeedForNHeads(1, 1)); // heads
        PokemonInPlay weezing = pokemon("sv3pt5-110", 110);
        registry.forPassive("sv3pt5-110")
                .ifPresent(pe -> pe.onKnockoutByOpponentAttack(weezing, state));
        assertEquals(20, p1Active.getDamageCounters(),
                "Attacker (200 HP) is set to lethal 20 counters");
    }

    @Test
    @DisplayName("Let's Have a Blast — tails: attacker unchanged")
    void letsHaveABlast_tails_attackerUnchanged() {
        state.setRngSeed(findSeedForNHeads(0, 1)); // tails
        PokemonInPlay weezing = pokemon("sv3pt5-110", 110);
        registry.forPassive("sv3pt5-110")
                .ifPresent(pe -> pe.onKnockoutByOpponentAttack(weezing, state));
        assertEquals(0, p1Active.getDamageCounters());
    }

    @Test
    @DisplayName("Spinning Fumes — 10 damage to each of the opponent's Benched Pokémon")
    void spinningFumes_10ToEachOpponentBenched() {
        PokemonInPlay b1 = pokemon("opp-b1", 100);
        PokemonInPlay b2 = pokemon("opp-b2", 100);
        state.getPlayer2().getBench().add(b1);
        state.getPlayer2().getBench().add(b2);
        AttackContext ctx = buildCtx("sv3pt5-110", "Spinning Fumes", "50");
        registry.forAttack("sv3pt5-110", "Spinning Fumes").ifPresent(e -> e.applyAfterDamage(ctx));
        assertEquals(1, b1.getDamageCounters());
        assertEquals(1, b2.getDamageCounters());
    }

    @Test
    @DisplayName("Weezing (sv3pt5-110) passive and attack registered")
    void weezing_registrationSmoke() {
        assertTrue(registry.forPassive("sv3pt5-110").isPresent());
        assertTrue(registry.forAttack("sv3pt5-110", "Spinning Fumes").isPresent());
    }

    // ── Chansey (Lucky Bonus not dispatched; Gentle Slap pure damage) ────────

    @Test
    @DisplayName("Chansey — Gentle Slap is pure damage (no effect registered); Lucky Bonus not dispatched")
    void chansey_gentleSlap_noRegisteredEffect() {
        assertFalse(registry.forAttack("sv3pt5-113", "Gentle Slap").isPresent(),
                "Gentle Slap is fixed damage; base damage applies");
        assertFalse(registry.forAbility("sv3pt5-113").isPresent(),
                "Lucky Bonus (prize-taken trigger) not dispatched");
    }

    // ── Seadra Blinding Ink ───────────────────────────────────────────────────

    @Test
    @DisplayName("Blinding Ink — sets 2 attack-fail coin flips on the Defending Pokémon")
    void blindingInk_setsTwoFlipsOnDefender() {
        AttackContext ctx = buildCtx("sv3pt5-117", "Blinding Ink", "50");
        registry.forAttack("sv3pt5-117", "Blinding Ink").ifPresent(e -> e.applyAfterDamage(ctx));
        assertEquals(2, p2Active.getAttackFailCoinFlipsNextTurn());
    }

    @Test
    @DisplayName("AttackFailFlipHandler — 2 heads: attack proceeds")
    void attackFailFlipHandler_twoHeads_attackProceeds() {
        state.setRngSeed(findSeedForNHeads(2, 2));
        p1Active.setAttackFailCoinFlipsNextTurn(2);
        AttackContext ctx = buildCtx("g27-attacker", "Tackle", "20");
        assertTrue(new AttackFailFlipHandler().handle(ctx), "Both heads: attack happens");
    }

    @Test
    @DisplayName("AttackFailFlipHandler — any tails: attack doesn't happen")
    void attackFailFlipHandler_anyTails_attackFails() {
        state.setRngSeed(findSeedForNHeads(0, 2));
        p1Active.setAttackFailCoinFlipsNextTurn(2);
        AttackContext ctx = buildCtx("g27-attacker", "Tackle", "20");
        assertFalse(new AttackFailFlipHandler().handle(ctx), "Tails: attack doesn't happen");
    }

    @Test
    @DisplayName("AttackFailFlipHandler — no lock: pass-through")
    void attackFailFlipHandler_noLock_passThrough() {
        AttackContext ctx = buildCtx("g27-attacker", "Tackle", "20");
        assertTrue(new AttackFailFlipHandler().handle(ctx));
    }

    @Test
    @DisplayName("Blinding Ink (sv3pt5-117) registered")
    void blindingInk_registrationSmoke() {
        assertTrue(registry.forAttack("sv3pt5-117", "Blinding Ink").isPresent());
    }

    // ── Starmie Mysterious Comet ──────────────────────────────────────────────

    @Test
    @DisplayName("Mysterious Comet — 2 counters on the opponent's Active; Starmie self-discards")
    void mysteriousComet_countersOnOpponent_selfDiscards() {
        PokemonInPlay starmie = pokemon("sv3pt5-121", 90);
        starmie.getAttachedEnergies().add(waterEnergy("st-e1"));
        state.getPlayer1().getBench().add(starmie);
        registry.forAbility("sv3pt5-121").ifPresent(a -> a.apply(abilityCtx(starmie, null)));
        assertEquals(2, p2Active.getDamageCounters(), "2 counters on the opponent's Active");
        assertFalse(state.getPlayer1().getBench().contains(starmie), "Starmie removed from Bench");
        assertEquals(2, state.getPlayer1().getDiscardPile().size(),
                "Starmie card + its energy discarded");
    }

    @Test
    @DisplayName("Mysterious Comet — Active Starmie: first Benched Pokémon auto-promoted")
    void mysteriousComet_activeStarmie_benchPromoted() {
        PokemonInPlay starmie = pokemon("sv3pt5-121", 90);
        state.getPlayer1().setActivePokemon(starmie);
        state.getPlayer1().getBench().add(p1Active);
        registry.forAbility("sv3pt5-121").ifPresent(a -> a.apply(abilityCtx(starmie, null)));
        assertSame(p1Active, state.getPlayer1().getActivePokemon(), "Bench Pokémon promoted");
        assertEquals(2, p2Active.getDamageCounters());
    }

    @Test
    @DisplayName("Starmie — Speed Attack is pure damage (no effect registered)")
    void starmie_speedAttack_noRegisteredEffect() {
        assertFalse(registry.forAttack("sv3pt5-121", "Speed Attack").isPresent());
        assertTrue(registry.forAbility("sv3pt5-121").isPresent());
    }

    // ── Mr. Mime Mimic Barrier + Psypower (sv3pt5-122 / sv3pt5-179) ──────────

    @Test
    @DisplayName("Mimic Barrier — equal Energy counts: incoming damage reduced to 0")
    void mimicBarrier_equalEnergy_damageZero() {
        p1Active.getAttachedEnergies().add(waterEnergy("a1"));
        p2Active.getAttachedEnergies().add(waterEnergy("d1"));
        AttackContext ctx = buildCtx("g27-attacker", "Tackle", "90");
        int damage = registry.forPassive("sv3pt5-122")
                .map(pe -> pe.modifyIncomingDamage(90, ctx)).orElse(90);
        assertEquals(0, damage, "Same Energy count on both Actives: all damage prevented");
    }

    @Test
    @DisplayName("Mimic Barrier — different Energy counts: damage unchanged")
    void mimicBarrier_differentEnergy_damageUnchanged() {
        p1Active.getAttachedEnergies().add(waterEnergy("a1"));
        p1Active.getAttachedEnergies().add(waterEnergy("a2"));
        p2Active.getAttachedEnergies().add(waterEnergy("d1"));
        AttackContext ctx = buildCtx("g27-attacker", "Tackle", "90");
        int damage = registry.forPassive("sv3pt5-122")
                .map(pe -> pe.modifyIncomingDamage(90, ctx)).orElse(90);
        assertEquals(90, damage);
    }

    @Test
    @DisplayName("Psypower — distributes 3 damage counters by selected tokens")
    void psypower_distributesThreeCounters() {
        PokemonInPlay benched = pokemon("opp-bench", 100);
        state.getPlayer2().getBench().add(benched);
        AttackContext ctx = buildCtx("sv3pt5-122", "Psypower", "");
        ctx.setSelectedCardIds(List.of("ACTIVE", "ACTIVE", "BENCH_0"));
        registry.forAttack("sv3pt5-122", "Psypower").ifPresent(e -> e.applyAfterDamage(ctx));
        assertEquals(2, p2Active.getDamageCounters());
        assertEquals(1, benched.getDamageCounters());
    }

    @Test
    @DisplayName("Mr. Mime (sv3pt5-122 and alternate sv3pt5-179) registered")
    void mrMime_registrationSmoke() {
        assertTrue(registry.forPassive("sv3pt5-122").isPresent());
        assertTrue(registry.forPassive("sv3pt5-179").isPresent());
        assertTrue(registry.forAttack("sv3pt5-122", "Psypower").isPresent());
        assertTrue(registry.forAttack("sv3pt5-179", "Psypower").isPresent());
    }

    // ── Gyarados Untamed One + Hyper Beam ────────────────────────────────────

    @Test
    @DisplayName("Untamed One — evolving discards the top 5 cards of the owner's deck")
    void untamedOne_discardsTop5() {
        for (int i = 0; i < 7; i++) {
            state.getPlayer1().getDeck().add(waterEnergy("deck-" + i));
        }
        PokemonInPlay gyarados = pokemon("sv3pt5-130", 190);
        state.getPlayer1().setActivePokemon(gyarados);
        registry.forPassive("sv3pt5-130")
                .ifPresent(pe -> pe.onEvolvePlayed(gyarados, state, events::add));
        assertEquals(2, state.getPlayer1().getDeck().size());
        assertEquals(5, state.getPlayer1().getDiscardPile().size());
    }

    @Test
    @DisplayName("Untamed One — deck smaller than 5: discards what's available")
    void untamedOne_smallDeck_discardsAll() {
        state.getPlayer1().getDeck().add(waterEnergy("deck-0"));
        PokemonInPlay gyarados = pokemon("sv3pt5-130", 190);
        state.getPlayer1().setActivePokemon(gyarados);
        registry.forPassive("sv3pt5-130")
                .ifPresent(pe -> pe.onEvolvePlayed(gyarados, state, events::add));
        assertEquals(0, state.getPlayer1().getDeck().size());
        assertEquals(1, state.getPlayer1().getDiscardPile().size());
    }

    @Test
    @DisplayName("Hyper Beam — discards an Energy from the opponent's Active Pokémon")
    void hyperBeam_discardsDefenderEnergy() {
        p2Active.getAttachedEnergies().add(waterEnergy("d-e1"));
        AttackContext ctx = buildCtx("sv3pt5-130", "Hyper Beam", "200");
        registry.forAttack("sv3pt5-130", "Hyper Beam").ifPresent(e -> e.applyAfterDamage(ctx));
        assertTrue(p2Active.getAttachedEnergies().isEmpty());
        assertEquals(1, state.getPlayer2().getDiscardPile().size());
    }

    @Test
    @DisplayName("Gyarados (sv3pt5-130) passive and attack registered")
    void gyarados_registrationSmoke() {
        assertTrue(registry.forPassive("sv3pt5-130").isPresent());
        assertTrue(registry.forAttack("sv3pt5-130", "Hyper Beam").isPresent());
    }

    // ── Porygon — Conversion 4 certified in G29 ──────────────────────────────

    @Test
    @DisplayName("Porygon — Conversion 4 registered (certified in G29 / Batch 16)")
    void porygon_conversion4_registered() {
        assertTrue(registry.forAttack("sv3pt5-137", "Conversion 4").isPresent());
    }

    // ── Snorlax Voraciousness + Thudding Press ───────────────────────────────

    @Test
    @DisplayName("Voraciousness — moves up to 2 Leftovers from discard pile to hand")
    void voraciousness_movesUpTo2Leftovers() {
        state.getPlayer1().getDiscardPile().add(tool2("lf1", "Leftovers"));
        state.getPlayer1().getDiscardPile().add(tool2("lf2", "Leftovers"));
        state.getPlayer1().getDiscardPile().add(tool2("lf3", "Leftovers"));
        registry.forAbility("sv3pt5-143").ifPresent(a -> a.apply(abilityCtx(p1Active, null)));
        assertEquals(2, state.getPlayer1().getHand().size(), "At most 2 Leftovers retrieved");
        assertEquals(1, state.getPlayer1().getDiscardPile().size());
    }

    @Test
    @DisplayName("Voraciousness — no Leftovers in discard: RuleViolationException")
    void voraciousness_noLeftovers_throws() {
        state.getPlayer1().getDiscardPile().add(tool2("x1", "Hard Charm"));
        var ability = registry.forAbility("sv3pt5-143").orElseThrow();
        assertThrows(RuleViolationException.class,
                () -> ability.apply(abilityCtx(p1Active, null)));
    }

    @Test
    @DisplayName("Thudding Press — this Pokémon also does 30 damage to itself")
    void thuddingPress_selfDamage30() {
        AttackContext ctx = buildCtx("sv3pt5-143", "Thudding Press", "130");
        registry.forAttack("sv3pt5-143", "Thudding Press").ifPresent(e -> e.applyAfterDamage(ctx));
        assertEquals(3, p1Active.getDamageCounters(), "30 self damage = 3 counters");
    }

    @Test
    @DisplayName("Snorlax (sv3pt5-143) ability and attack registered")
    void snorlax_registrationSmoke() {
        assertTrue(registry.forAbility("sv3pt5-143").isPresent());
        assertTrue(registry.forAttack("sv3pt5-143", "Thudding Press").isPresent());
    }

    // ── Helpers ───────────────────────────────────────────────────────────────

    private long findSeedForNHeads(int targetHeads, int flips) {
        // CoinFlipper derives each flip from new Random(seed + i), not a sequential stream.
        for (long s = 0; s < 100_000; s++) {
            int heads = 0;
            for (int i = 0; i < flips; i++) {
                if (murmur3Flip(s + i)) heads++;
            }
            if (heads == targetHeads) return s;
        }
        throw new IllegalStateException("No seed found for " + targetHeads + " heads in " + flips + " flips");
    }

    private AbilityContext abilityCtx(PokemonInPlay source, Integer targetBenchIndex) {
        return new AbilityContext(state, "p1", source, targetBenchIndex, null, flipper, events::add);
    }

    private EnergyCard waterEnergy(String id) {
        EnergyCard ec = new EnergyCard();
        ec.setId(id);
        ec.setName("Water Energy");
        ec.setSupertype("Energy");
        ec.setEnergyType(EnergyType.BASIC_WATER);
        ec.setSubtypes(List.of("Basic"));
        return ec;
    }

    private TrainerCard tool(String id) {
        return tool2(id, "Pokémon Tool " + id);
    }

    private TrainerCard tool2(String id, String name) {
        TrainerCard tc = new TrainerCard();
        tc.setId(id);
        tc.setName(name);
        tc.setSupertype("Trainer");
        tc.setSubtypes(List.of("Pokémon Tool"));
        return tc;
    }

    private AttackContext buildCtx(String cardId, String attackName, String damage) {
        AttackContext ctx = new AttackContext(state, "p1", 0, events::add,
                new DamageCalculator(), statusMgr, flipper,
                new EnergyCostMatcher(), new KnockoutResolver(new VictoryConditionChecker()));
        ctx.setAttacker(p1Active);
        ctx.setDefender(p2Active);
        ctx.setAttack(new Attack(attackName, damage, List.of(), ""));
        return ctx;
    }

    private GameState buildState() {
        GameState s = new GameState();
        s.setGameId("g27");
        s.setTurn(1);
        s.setRngSeed(0L);
        s.setCurrentPlayerId("p1");
        s.setPlayer1(playerState("p1"));
        s.setPlayer2(playerState("p2"));
        return s;
    }

    private GameState.PlayerState playerState(String id) {
        GameState.PlayerState ps = new GameState.PlayerState();
        ps.setPlayerId(id);
        ps.setHand(new ArrayList<>());
        ps.setDeck(new ArrayList<>());
        ps.setDiscardPile(new ArrayList<>());
        ps.setPrizeCards(new ArrayList<>());
        ps.setBench(new ArrayList<>());
        return ps;
    }

    private PokemonInPlay pokemon(String cardId, int hp) {
        PokemonCard card = new PokemonCard();
        card.setId(cardId);
        card.setName("Pokémon-" + cardId);
        card.setHp(hp);
        card.setSupertype("Pokémon");
        card.setTypes(List.of("Colorless"));
        card.setRetreatCost(List.of("Colorless", "Colorless"));
        PokemonInPlay pip = new PokemonInPlay();
        pip.setCard(card);
        pip.setStatusConditions(new StatusEffectSet());
        pip.setAttachedEnergies(new ArrayList<>());
        return pip;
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
