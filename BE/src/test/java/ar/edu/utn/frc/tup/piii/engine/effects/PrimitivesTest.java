package ar.edu.utn.frc.tup.piii.engine.effects;

import ar.edu.utn.frc.tup.piii.engine.attack.AttackContext;
import ar.edu.utn.frc.tup.piii.engine.effects.primitives.Primitives;
import ar.edu.utn.frc.tup.piii.engine.enums.CardStage;
import ar.edu.utn.frc.tup.piii.engine.enums.EnergyType;
import ar.edu.utn.frc.tup.piii.engine.enums.ExclusiveStatusCondition;
import ar.edu.utn.frc.tup.piii.engine.enums.TrainerType;
import ar.edu.utn.frc.tup.piii.engine.setup.CoinFlipper;
import ar.edu.utn.frc.tup.piii.engine.state.GameState;
import ar.edu.utn.frc.tup.piii.engine.state.PokemonInPlay;
import ar.edu.utn.frc.tup.piii.engine.status.StatusEffectManager;
import ar.edu.utn.frc.tup.piii.engine.victory.KnockoutResolver;
import ar.edu.utn.frc.tup.piii.engine.victory.VictoryConditionChecker;
import ar.edu.utn.frc.tup.piii.exceptions.RuleViolationException;
import ar.edu.utn.frc.tup.piii.models.Attack;
import ar.edu.utn.frc.tup.piii.models.EnergyCard;
import ar.edu.utn.frc.tup.piii.models.PokemonCard;
import ar.edu.utn.frc.tup.piii.models.TrainerCard;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class PrimitivesTest {

    // ── isType ─────────────────────────────────────────────────────────────

    @Test
    void isType_nullCard_returnsFalse() {
        assertFalse(Primitives.isType(null, "Fire"));
    }

    @Test
    void isType_pokemonCardNameContainsTypeName_returnsFalse() {
        PokemonCard card = new PokemonCard();
        card.setName("Fire Ant");
        card.setSupertype("Pokémon");
        card.setStage(CardStage.BASIC);

        assertFalse(Primitives.isType(card, "Fire"),
                "A Pokémon card must never match isType even if name contains the type");
    }

    @Test
    void isType_trainerCard_returnsFalse() {
        TrainerCard card = new TrainerCard();
        card.setName("Fire Trainer");
        card.setSupertype("Trainer");
        card.setTrainerType(TrainerType.ITEM);

        assertFalse(Primitives.isType(card, "Fire"),
                "A Trainer card must never match isType");
    }

    @Test
    void isType_energyCardWithMatchingType_returnsTrue() {
        EnergyCard card = new EnergyCard();
        card.setName("Fire Energy");
        card.setSupertype("Energy");

        assertTrue(Primitives.isType(card, "Fire"));
    }

    @Test
    void isType_energyCardWithTypeOnlyAsSubstring_returnsFalse() {
        EnergyCard card = new EnergyCard();
        card.setName("Firefly Energy");
        card.setSupertype("Energy");

        assertFalse(Primitives.isType(card, "Fire"));
    }

    @Test
    void isType_energyCardWithWrongType_returnsFalse() {
        EnergyCard card = new EnergyCard();
        card.setName("Water Energy");
        card.setSupertype("Energy");

        assertFalse(Primitives.isType(card, "Fire"));
    }

    @Test
    void isType_energyCardWithNullName_returnsFalse() {
        EnergyCard card = new EnergyCard();
        card.setName(null);
        card.setSupertype("Energy");

        assertFalse(Primitives.isType(card, "Fire"));
    }

    // ── healSelf ────────────────────────────────────────────────────────────

    @Test
    void healSelf_removesCounters() {
        AttackContext ctx = ctx();
        ctx.getAttacker().setDamageCounters(5);

        Primitives.healSelf(ctx, 30); // 30 HP = 3 counters

        assertEquals(2, ctx.getAttacker().getDamageCounters());
    }

    @Test
    void healSelf_floorsAtZero() {
        AttackContext ctx = ctx();
        ctx.getAttacker().setDamageCounters(1);

        Primitives.healSelf(ctx, 100); // more than enough

        assertEquals(0, ctx.getAttacker().getDamageCounters());
    }

    // ── damageSelf ──────────────────────────────────────────────────────────

    @Test
    void damageSelf_addsCounters() {
        AttackContext ctx = ctx();
        ctx.getAttacker().setDamageCounters(0);

        Primitives.damageSelf(ctx, 20); // 2 counters

        assertEquals(2, ctx.getAttacker().getDamageCounters());
    }

    // ── discardOneEnergy ────────────────────────────────────────────────────

    @Test
    void discardOneEnergy_removesFirstEnergy() {
        AttackContext ctx = ctx();
        EnergyCard e1 = energy("Fire Energy");
        EnergyCard e2 = energy("Water Energy");
        ctx.getAttacker().getAttachedEnergies().add(e1);
        ctx.getAttacker().getAttachedEnergies().add(e2);

        Primitives.discardOneEnergy(ctx);

        assertEquals(1, ctx.getAttacker().getAttachedEnergies().size());
        assertEquals(1, ctx.getState().getPlayer1().getDiscardPile().size());
        assertSame(e1, ctx.getState().getPlayer1().getDiscardPile().get(0));
    }

    @Test
    void discardOneEnergy_noOp_whenNoneAttached() {
        AttackContext ctx = ctx();
        assertTrue(ctx.getAttacker().getAttachedEnergies().isEmpty());

        Primitives.discardOneEnergy(ctx); // must not throw

        assertTrue(ctx.getState().getPlayer1().getDiscardPile().isEmpty());
    }

    // ── discardAllEnergy ────────────────────────────────────────────────────

    @Test
    void discardAllEnergy_removesAllAndSendsToDiscard() {
        AttackContext ctx = ctx();
        ctx.getAttacker().getAttachedEnergies().add(energy("Fire Energy"));
        ctx.getAttacker().getAttachedEnergies().add(energy("Fire Energy"));
        ctx.getAttacker().getAttachedEnergies().add(energy("Water Energy"));

        Primitives.discardAllEnergy(ctx);

        assertTrue(ctx.getAttacker().getAttachedEnergies().isEmpty());
        assertEquals(3, ctx.getState().getPlayer1().getDiscardPile().size());
    }

    // ── healAll ─────────────────────────────────────────────────────────────

    @Test
    void healAll_healsActiveAndBench() {
        AttackContext ctx = ctx();
        // healAll targets attackingPlayer().getActivePokemon() — must wire it to the attacker
        ctx.getAttacker().setDamageCounters(4);
        ctx.getState().getPlayer1().setActivePokemon(ctx.getAttacker());

        PokemonInPlay benched = new PokemonInPlay();
        benched.setCard(new PokemonCard());
        benched.setDamageCounters(3);
        benched.setAttachedEnergies(new ArrayList<>());
        ctx.getState().getPlayer1().getBench().add(benched);

        Primitives.healAll(ctx, 20); // 2 counters

        assertEquals(2, ctx.getAttacker().getDamageCounters());
        assertEquals(1, benched.getDamageCounters());
    }

    // ── Helpers ─────────────────────────────────────────────────────────────

    private AttackContext ctx() {
        GameState state = new GameState();
        state.setPlayer1(player("p1"));
        state.setPlayer2(player("p2"));
        state.setCurrentPlayerId("p1");

        AttackContext ctx = new AttackContext();
        ctx.setState(state);
        ctx.setAttackingPlayerId("p1");

        PokemonInPlay attacker = new PokemonInPlay();
        PokemonCard card = new PokemonCard();
        card.setId("attacker-id");
        card.setName("Attacker");
        attacker.setCard(card);
        attacker.setAttachedEnergies(new ArrayList<>());
        ctx.setAttacker(attacker);

        PokemonInPlay defender = new PokemonInPlay();
        PokemonCard defCard = new PokemonCard();
        defCard.setId("defender-id");
        defCard.setName("Defender");
        defender.setCard(defCard);
        defender.setAttachedEnergies(new ArrayList<>());
        ctx.setDefender(defender);

        ctx.setStatusMgr(new ar.edu.utn.frc.tup.piii.engine.status.StatusEffectManager(
                new ar.edu.utn.frc.tup.piii.engine.setup.CoinFlipper()));
        ctx.setCoinFlipper(new ar.edu.utn.frc.tup.piii.engine.setup.CoinFlipper());
        ctx.setPub(e -> { });
        return ctx;
    }

    private GameState.PlayerState player(String id) {
        GameState.PlayerState p = new GameState.PlayerState();
        p.setPlayerId(id);
        p.setHand(new ArrayList<>());
        p.setDeck(new ArrayList<>());
        p.setDiscardPile(new ArrayList<>());
        p.setBench(new ArrayList<>());
        return p;
    }

    private EnergyCard energy(String name) {
        EnergyCard e = new EnergyCard();
        e.setName(name);
        e.setSupertype("Energy");
        return e;
    }

    // ── fullState / fullCtx helpers ──────────────────────────────────────────

    private GameState fullState() {
        GameState state = new GameState();
        state.setGameId("test");
        state.setTurn(1);
        state.setCurrentPlayerId("p1");
        state.setRngSeed(1L);
        state.setPlayer1(fullPlayer("p1"));
        state.setPlayer2(fullPlayer("p2"));
        return state;
    }

    private GameState.PlayerState fullPlayer(String id) {
        GameState.PlayerState p = new GameState.PlayerState();
        p.setPlayerId(id);
        p.setHand(new ArrayList<>());
        p.setDeck(new ArrayList<>());
        p.setDiscardPile(new ArrayList<>());
        p.setBench(new ArrayList<>());
        p.setPrizeCards(new ArrayList<>());
        PokemonInPlay active = new PokemonInPlay();
        PokemonCard pc = new PokemonCard();
        pc.setId(id + "-active");
        pc.setName(id + "-active");
        pc.setHp(100);
        pc.setStage(CardStage.BASIC);
        pc.setTypes(new ArrayList<>(List.of("Colorless")));
        pc.setRetreatCost(new ArrayList<>());
        pc.setAttacks(new ArrayList<>(List.of(new Attack("Tackle", "10", List.of(), ""))));
        pc.setWeaknesses(new ArrayList<>());
        pc.setResistances(new ArrayList<>());
        active.setCard(pc);
        active.setAttachedEnergies(new ArrayList<>());
        active.setAttachedTools(new ArrayList<>());
        p.setActivePokemon(active);
        return p;
    }

    private AttackContext fullCtx(GameState state) {
        AttackContext ctx = new AttackContext();
        ctx.setState(state);
        ctx.setAttackingPlayerId("p1");
        ctx.setAttacker(state.getPlayer1().getActivePokemon());
        ctx.setDefender(state.getPlayer2().getActivePokemon());
        ctx.setStatusMgr(new StatusEffectManager(new CoinFlipper()));
        ctx.setCoinFlipper(new CoinFlipper());
        ctx.setKnockoutResolver(new KnockoutResolver(new VictoryConditionChecker()));
        ctx.setAttack(new Attack("TestAttack", "10", List.of(), ""));
        ctx.setEvents(new ArrayList<>());
        ctx.setPub(e -> {});
        return ctx;
    }

    private EnergyCard typedEnergy(String name, EnergyType type) {
        EnergyCard e = new EnergyCard();
        e.setId(name);
        e.setName(name);
        e.setSupertype("Energy");
        e.setEnergyType(type);
        return e;
    }

    private PokemonInPlay benchPokemon(String name) {
        PokemonInPlay pip = new PokemonInPlay();
        PokemonCard pc = new PokemonCard();
        pc.setId(name);
        pc.setName(name);
        pc.setHp(60);
        pc.setStage(CardStage.BASIC);
        pc.setTypes(new ArrayList<>(List.of("Colorless")));
        pc.setRetreatCost(new ArrayList<>());
        pc.setWeaknesses(new ArrayList<>());
        pc.setResistances(new ArrayList<>());
        pip.setCard(pc);
        pip.setAttachedEnergies(new ArrayList<>());
        pip.setAttachedTools(new ArrayList<>());
        return pip;
    }

    // ── Status effects on defender ───────────────────────────────────────────

    @Test
    void poison_noRegistry_appliesPoisoned() {
        GameState state = fullState();
        AttackContext ctx = fullCtx(state);
        // no effectRegistry set → isStatusBlocked returns false
        Primitives.poison(ctx);
        assertTrue(ctx.getDefender().getStatusConditions().hasAnyCondition());
    }

    @Test
    void confuse_noRegistry_appliesConfused() {
        GameState state = fullState();
        AttackContext ctx = fullCtx(state);
        Primitives.confuse(ctx);
        assertEquals(ExclusiveStatusCondition.CONFUSED,
                ctx.getDefender().getStatusConditions().getExclusiveCondition());
    }

    @Test
    void paralyze_noRegistry_appliesParalyzed() {
        GameState state = fullState();
        AttackContext ctx = fullCtx(state);
        Primitives.paralyze(ctx);
        assertEquals(ExclusiveStatusCondition.PARALYZED,
                ctx.getDefender().getStatusConditions().getExclusiveCondition());
    }

    @Test
    void sleep_noRegistry_appliesAsleep() {
        GameState state = fullState();
        AttackContext ctx = fullCtx(state);
        Primitives.sleep(ctx);
        assertEquals(ExclusiveStatusCondition.ASLEEP,
                ctx.getDefender().getStatusConditions().getExclusiveCondition());
    }

    @Test
    void burn_noRegistry_appliesBurned() {
        GameState state = fullState();
        AttackContext ctx = fullCtx(state);
        Primitives.burn(ctx);
        assertTrue(ctx.getDefender().getStatusConditions().hasAnyCondition());
    }

    @Test
    void confuseSelf_appliesConfusedToAttacker() {
        GameState state = fullState();
        AttackContext ctx = fullCtx(state);
        Primitives.confuseSelf(ctx);
        assertEquals(ExclusiveStatusCondition.CONFUSED,
                ctx.getAttacker().getStatusConditions().getExclusiveCondition());
    }

    @Test
    void sleepSelf_appliesAsleepToAttacker() {
        GameState state = fullState();
        AttackContext ctx = fullCtx(state);
        Primitives.sleepSelf(ctx);
        assertEquals(ExclusiveStatusCondition.ASLEEP,
                ctx.getAttacker().getStatusConditions().getExclusiveCondition());
    }

    // ── Coin flips ───────────────────────────────────────────────────────────

    @Test
    void ifHeads_headsResult_runsAction() {
        GameState state = fullState();
        state.setRngSeed(2L); // seed=2 → Murmur3 hash → true (heads)
        AttackContext ctx = fullCtx(state);
        boolean[] ran = {false};
        Primitives.ifHeads(ctx, () -> ran[0] = true);
        assertTrue(ran[0]);
    }

    @Test
    void ifHeads_tailsResult_doesNotRunAction() {
        GameState state = fullState();
        state.setRngSeed(0L); // seed=0 → Murmur3 hash → false (tails)
        AttackContext ctx = fullCtx(state);
        boolean[] ran = {false};
        Primitives.ifHeads(ctx, () -> ran[0] = true);
        assertFalse(ran[0]);
    }

    @Test
    void ifTails_tailsResult_runsAction() {
        GameState state = fullState();
        state.setRngSeed(0L); // seed=0 → Murmur3 hash → false (tails)
        AttackContext ctx = fullCtx(state);
        boolean[] ran = {false};
        Primitives.ifTails(ctx, () -> ran[0] = true);
        assertTrue(ran[0]);
    }

    @Test
    void ifTails_headsResult_doesNotRunAction() {
        GameState state = fullState();
        state.setRngSeed(2L); // seed=2 → Murmur3 hash → true (heads)
        AttackContext ctx = fullCtx(state);
        boolean[] ran = {false};
        Primitives.ifTails(ctx, () -> ran[0] = true);
        assertFalse(ran[0]);
    }

    @Test
    void flipNHeads_zeroFlips_returnsZero() {
        GameState state = fullState();
        AttackContext ctx = fullCtx(state);
        assertEquals(0, Primitives.flipNHeads(ctx, 0));
    }

    @Test
    void flipUntilTails_tailsOnFirstFlip_returnsZero() {
        GameState state = fullState();
        state.setRngSeed(0L); // seed=0 → Murmur3 hash → false (tails)
        AttackContext ctx = fullCtx(state);
        assertEquals(0, Primitives.flipUntilTails(ctx));
    }

    // ── Healing ──────────────────────────────────────────────────────────────

    @Test
    void healSelfAll_setsCountersToZero() {
        AttackContext ctx = ctx();
        ctx.getAttacker().setDamageCounters(7);
        Primitives.healSelfAll(ctx);
        assertEquals(0, ctx.getAttacker().getDamageCounters());
    }

    @Test
    void healSelfAndClearStatus_reducesCountersAndClearsStatus() {
        AttackContext ctx = ctx();
        ctx.getAttacker().setDamageCounters(5);
        ctx.getAttacker().getStatusConditions().applyExclusive(ExclusiveStatusCondition.PARALYZED, 1);
        Primitives.healSelfAndClearStatus(ctx, 30); // 3 counters removed
        assertEquals(2, ctx.getAttacker().getDamageCounters());
        assertFalse(ctx.getAttacker().getStatusConditions().hasAnyCondition());
    }

    @Test
    void healAll_nullActivePokemon_healsOnlyBench() {
        GameState state = fullState();
        AttackContext ctx = fullCtx(state);
        // Set active to null on attacking player
        state.getPlayer1().setActivePokemon(null);
        PokemonInPlay benched = benchPokemon("Bench1");
        benched.setDamageCounters(4);
        state.getPlayer1().getBench().add(benched);

        Primitives.healAll(ctx, 20); // 2 counters removed

        assertEquals(2, benched.getDamageCounters());
    }

    // ── Energy discard ───────────────────────────────────────────────────────

    @Test
    void discardFirstTypedEnergy_matchingFound_removesOnlyThat() {
        GameState state = fullState();
        AttackContext ctx = fullCtx(state);
        EnergyCard fire = typedEnergy("Fire Energy", EnergyType.BASIC_FIRE);
        EnergyCard water = typedEnergy("Water Energy", EnergyType.BASIC_WATER);
        ctx.getAttacker().getAttachedEnergies().add(fire);
        ctx.getAttacker().getAttachedEnergies().add(water);

        fire.setSupertype("Energy");
        water.setSupertype("Energy");

        Primitives.discardFirstTypedEnergy(ctx, "Fire");

        assertEquals(1, ctx.getAttacker().getAttachedEnergies().size());
        assertSame(water, ctx.getAttacker().getAttachedEnergies().get(0));
        assertTrue(state.getPlayer1().getDiscardPile().contains(fire));
    }

    @Test
    void discardFirstTypedEnergy_noMatch_fallsBackToDiscardOne() {
        GameState state = fullState();
        AttackContext ctx = fullCtx(state);
        EnergyCard water = typedEnergy("Water Energy", EnergyType.BASIC_WATER);
        water.setSupertype("Energy");
        ctx.getAttacker().getAttachedEnergies().add(water);

        Primitives.discardFirstTypedEnergy(ctx, "Fire"); // no fire → fallback

        assertTrue(ctx.getAttacker().getAttachedEnergies().isEmpty());
        assertTrue(state.getPlayer1().getDiscardPile().contains(water));
    }

    @Test
    void discardAllTypedEnergy_removesMatchingKeepsOthers() {
        GameState state = fullState();
        AttackContext ctx = fullCtx(state);
        EnergyCard fire1 = typedEnergy("Fire Energy", EnergyType.BASIC_FIRE);
        EnergyCard fire2 = typedEnergy("Fire Energy 2", EnergyType.BASIC_FIRE);
        EnergyCard water = typedEnergy("Water Energy", EnergyType.BASIC_WATER);
        fire1.setSupertype("Energy");
        fire2.setSupertype("Energy");
        water.setSupertype("Energy");
        ctx.getAttacker().getAttachedEnergies().addAll(List.of(fire1, fire2, water));

        Primitives.discardAllTypedEnergy(ctx, "Fire");

        assertEquals(1, ctx.getAttacker().getAttachedEnergies().size());
        assertSame(water, ctx.getAttacker().getAttachedEnergies().get(0));
        assertEquals(2, state.getPlayer1().getDiscardPile().size());
    }

    @Test
    void discardNEnergies_lessThanAttached_removesExactly() {
        GameState state = fullState();
        AttackContext ctx = fullCtx(state);
        ctx.getAttacker().getAttachedEnergies().add(energy("E1"));
        ctx.getAttacker().getAttachedEnergies().add(energy("E2"));
        ctx.getAttacker().getAttachedEnergies().add(energy("E3"));

        Primitives.discardNEnergies(ctx, 2);

        assertEquals(1, ctx.getAttacker().getAttachedEnergies().size());
        assertEquals(2, state.getPlayer1().getDiscardPile().size());
    }

    @Test
    void discardNEnergies_moreThanAttached_removesAll() {
        GameState state = fullState();
        AttackContext ctx = fullCtx(state);
        ctx.getAttacker().getAttachedEnergies().add(energy("E1"));
        ctx.getAttacker().getAttachedEnergies().add(energy("E2"));

        Primitives.discardNEnergies(ctx, 10);

        assertTrue(ctx.getAttacker().getAttachedEnergies().isEmpty());
        assertEquals(2, state.getPlayer1().getDiscardPile().size());
    }

    // ── OLA 2 ───────────────────────────────────────────────────────────────

    @Test
    void millNCards_millsUpToN() {
        GameState state = fullState();
        AttackContext ctx = fullCtx(state);
        PokemonCard c1 = new PokemonCard(); c1.setId("d1"); c1.setName("d1");
        PokemonCard c2 = new PokemonCard(); c2.setId("d2"); c2.setName("d2");
        PokemonCard c3 = new PokemonCard(); c3.setId("d3"); c3.setName("d3");
        state.getPlayer2().getDeck().addAll(List.of(c1, c2, c3));

        Primitives.millNCards(ctx, 2);

        assertEquals(1, state.getPlayer2().getDeck().size());
        assertEquals(2, state.getPlayer2().getDiscardPile().size());
    }

    @Test
    void millNCards_moreThanDeck_millsAll() {
        GameState state = fullState();
        AttackContext ctx = fullCtx(state);
        PokemonCard c1 = new PokemonCard(); c1.setId("d1"); c1.setName("d1");
        state.getPlayer2().getDeck().add(c1);

        Primitives.millNCards(ctx, 5);

        assertTrue(state.getPlayer2().getDeck().isEmpty());
        assertEquals(1, state.getPlayer2().getDiscardPile().size());
    }

    @Test
    void discardRandomOpponentHand_emptyHand_noOp() {
        GameState state = fullState();
        AttackContext ctx = fullCtx(state);
        // opponent hand is empty → no-op
        Primitives.discardRandomOpponentHand(ctx);
        assertTrue(state.getPlayer2().getHand().isEmpty());
        assertTrue(state.getPlayer2().getDiscardPile().isEmpty());
    }

    @Test
    void discardRandomOpponentHand_withCards_removesOne() {
        GameState state = fullState();
        AttackContext ctx = fullCtx(state);
        PokemonCard c = new PokemonCard(); c.setId("h1"); c.setName("h1");
        state.getPlayer2().getHand().add(c);

        Primitives.discardRandomOpponentHand(ctx);

        assertTrue(state.getPlayer2().getHand().isEmpty());
        assertEquals(1, state.getPlayer2().getDiscardPile().size());
    }

    @Test
    void damageEachBothSidesBenched_applyToBothSides() {
        GameState state = fullState();
        AttackContext ctx = fullCtx(state);
        PokemonInPlay b1 = benchPokemon("B1");
        PokemonInPlay b2 = benchPokemon("B2");
        state.getPlayer1().getBench().add(b1);
        state.getPlayer2().getBench().add(b2);

        Primitives.damageEachBothSidesBenched(ctx, 20);

        assertEquals(2, b1.getDamageCounters());
        assertEquals(2, b2.getDamageCounters());
    }

    @Test
    void discardSpecialEnergyFromDefender_specialFound_removed() {
        GameState state = fullState();
        AttackContext ctx = fullCtx(state);
        EnergyCard special = typedEnergy("Double Colorless", EnergyType.SPECIAL);
        special.setSupertype("Energy");
        special.setSubtypes(List.of("Special"));
        ctx.getDefender().getAttachedEnergies().add(special);

        Primitives.discardSpecialEnergyFromDefender(ctx);

        assertTrue(ctx.getDefender().getAttachedEnergies().isEmpty());
        assertTrue(state.getPlayer2().getDiscardPile().contains(special));
    }

    @Test
    void discardSpecialEnergyFromDefender_noSpecial_noOp() {
        GameState state = fullState();
        AttackContext ctx = fullCtx(state);
        EnergyCard basic = typedEnergy("Fire Energy", EnergyType.BASIC_FIRE);
        basic.setSupertype("Energy");
        ctx.getDefender().getAttachedEnergies().add(basic);

        Primitives.discardSpecialEnergyFromDefender(ctx);

        assertEquals(1, ctx.getDefender().getAttachedEnergies().size());
        assertTrue(state.getPlayer2().getDiscardPile().isEmpty());
    }

    @Test
    void selfAttackBoostNextTurn_accumulates() {
        GameState state = fullState();
        AttackContext ctx = fullCtx(state);
        ctx.getAttacker().setNextTurnAttackBoost(10);
        Primitives.selfAttackBoostNextTurn(ctx, 20);
        assertEquals(30, ctx.getAttacker().getNextTurnAttackBoost());
    }

    // ── Bench spread ─────────────────────────────────────────────────────────

    @Test
    void damageEachOpponentBenched_appliesCounters() {
        GameState state = fullState();
        AttackContext ctx = fullCtx(state);
        PokemonInPlay b = benchPokemon("Benched");
        state.getPlayer2().getBench().add(b);

        Primitives.damageEachOpponentBenched(ctx, 30);

        assertEquals(3, b.getDamageCounters());
    }

    @Test
    void damageEachOpponentPokemon_activeAndBench() {
        GameState state = fullState();
        AttackContext ctx = fullCtx(state);
        PokemonInPlay b = benchPokemon("Benched");
        state.getPlayer2().getBench().add(b);
        int activeBefore = ctx.getDefender().getDamageCounters();

        Primitives.damageEachOpponentPokemon(ctx, 20);

        assertEquals(activeBefore + 2, ctx.getDefender().getDamageCounters());
        assertEquals(2, b.getDamageCounters());
    }

    @Test
    void damageEachOpponentPokemon_nullActive_onlyBench() {
        GameState state = fullState();
        AttackContext ctx = fullCtx(state);
        state.getPlayer2().setActivePokemon(null);
        PokemonInPlay b = benchPokemon("Benched");
        state.getPlayer2().getBench().add(b);

        Primitives.damageEachOpponentPokemon(ctx, 20);

        assertEquals(2, b.getDamageCounters());
    }

    @Test
    void damageEachOwnBenched_appliesCounters() {
        GameState state = fullState();
        AttackContext ctx = fullCtx(state);
        PokemonInPlay b = benchPokemon("OwnBench");
        state.getPlayer1().getBench().add(b);

        Primitives.damageEachOwnBenched(ctx, 10);

        assertEquals(1, b.getDamageCounters());
    }

    // ── Counter helpers ──────────────────────────────────────────────────────

    @Test
    void selfDamageCounters_returnsCorrectValue() {
        AttackContext ctx = ctx();
        ctx.getAttacker().setDamageCounters(5);
        assertEquals(5, Primitives.selfDamageCounters(ctx));
    }

    @Test
    void defenderDamageCounters_returnsCorrectValue() {
        AttackContext ctx = ctx();
        ctx.getDefender().setDamageCounters(3);
        assertEquals(3, Primitives.defenderDamageCounters(ctx));
    }

    @Test
    void countTypedEnergies_countsMatchingEnergy() {
        GameState state = fullState();
        AttackContext ctx = fullCtx(state);
        EnergyCard fire1 = typedEnergy("Fire Energy", EnergyType.BASIC_FIRE);
        fire1.setSupertype("Energy");
        EnergyCard fire2 = typedEnergy("Fire Energy 2", EnergyType.BASIC_FIRE);
        fire2.setSupertype("Energy");
        EnergyCard water = typedEnergy("Water Energy", EnergyType.BASIC_WATER);
        water.setSupertype("Energy");
        ctx.getAttacker().getAttachedEnergies().addAll(List.of(fire1, fire2, water));

        assertEquals(2, Primitives.countTypedEnergies(ctx, "Fire"));
    }

    @Test
    void ownBenchCount_returnsBenchSize() {
        GameState state = fullState();
        AttackContext ctx = fullCtx(state);
        state.getPlayer1().getBench().add(benchPokemon("B1"));
        state.getPlayer1().getBench().add(benchPokemon("B2"));
        assertEquals(2, Primitives.ownBenchCount(ctx));
    }

    @Test
    void totalActiveEnergyCount_sumsBothActives() {
        GameState state = fullState();
        AttackContext ctx = fullCtx(state);
        ctx.getAttacker().getAttachedEnergies().add(energy("E1"));
        ctx.getAttacker().getAttachedEnergies().add(energy("E2"));
        ctx.getDefender().getAttachedEnergies().add(energy("E3"));
        assertEquals(3, Primitives.totalActiveEnergyCount(ctx));
    }

    // ── Flag setters ─────────────────────────────────────────────────────────

    @Test
    void ignoreResistance_setsFlag() {
        AttackContext ctx = ctx();
        Primitives.ignoreResistance(ctx);
        assertTrue(ctx.isIgnoreResistance());
    }

    @Test
    void cantUseThisAttackNextTurn_setsForbiddenAttack() {
        GameState state = fullState();
        AttackContext ctx = fullCtx(state);
        Primitives.cantUseThisAttackNextTurn(ctx);
        assertEquals("TestAttack", ctx.getAttacker().getForbiddenAttackNextTurn());
        assertEquals(1, ctx.getAttacker().getForbiddenAttackSetTurn());
    }

    @Test
    void cantRetreatOnDefender_setsFlag() {
        GameState state = fullState();
        AttackContext ctx = fullCtx(state);
        Primitives.cantRetreatOnDefender(ctx);
        assertTrue(ctx.getDefender().isCantRetreat());
    }

    @Test
    void delayedDamageCountersOnDefenderEndOfNextTurn_accumulates() {
        GameState state = fullState();
        AttackContext ctx = fullCtx(state);
        ctx.getDefender().setPendingDamageCountersEndOfTurn(2);
        Primitives.delayedDamageCountersOnDefenderEndOfNextTurn(ctx, 3);
        assertEquals(5, ctx.getDefender().getPendingDamageCountersEndOfTurn());
    }

    @Test
    void cantAttackOnDefender_setsFlag() {
        GameState state = fullState();
        AttackContext ctx = fullCtx(state);
        Primitives.cantAttackOnDefender(ctx);
        assertTrue(ctx.getDefender().isCantAttackNextTurn());
    }

    @Test
    void cantAttackOnSelf_setsFlag() {
        GameState state = fullState();
        AttackContext ctx = fullCtx(state);
        Primitives.cantAttackOnSelf(ctx);
        assertTrue(ctx.getAttacker().isCantAttackNextTurn());
    }

    // ── Player lookup ────────────────────────────────────────────────────────

    @Test
    void attackingPlayer_p2Attacking_returnsPlayer2() {
        GameState state = fullState();
        AttackContext ctx = fullCtx(state);
        ctx.setAttackingPlayerId("p2");
        assertSame(state.getPlayer2(), Primitives.attackingPlayer(ctx));
    }

    @Test
    void attackingPlayer_unknownId_throws() {
        GameState state = fullState();
        AttackContext ctx = fullCtx(state);
        ctx.setAttackingPlayerId("unknown");
        assertThrows(RuleViolationException.class, () -> Primitives.attackingPlayer(ctx));
    }

    @Test
    void defendingPlayer_p2Attacking_returnsPlayer1() {
        GameState state = fullState();
        AttackContext ctx = fullCtx(state);
        ctx.setAttackingPlayerId("p2");
        assertSame(state.getPlayer1(), Primitives.defendingPlayer(ctx));
    }

    @Test
    void defendingPlayer_unknownId_throws() {
        GameState state = fullState();
        AttackContext ctx = fullCtx(state);
        ctx.setAttackingPlayerId("unknown");
        assertThrows(RuleViolationException.class, () -> Primitives.defendingPlayer(ctx));
    }

    @Test
    void defendingPlayerId_p1Attacking_returnsP2Id() {
        GameState state = fullState();
        AttackContext ctx = fullCtx(state);
        assertEquals("p2", Primitives.defendingPlayerId(ctx));
    }

    // ── Batch 06 ─────────────────────────────────────────────────────────────

    @Test
    void damagePerExcessEnergyOfType_excessExists_addsBonusDamage() {
        GameState state = fullState();
        AttackContext ctx = fullCtx(state);
        EnergyCard fire1 = typedEnergy("Fire Energy 1", EnergyType.BASIC_FIRE);
        EnergyCard fire2 = typedEnergy("Fire Energy 2", EnergyType.BASIC_FIRE);
        EnergyCard fire3 = typedEnergy("Fire Energy 3", EnergyType.BASIC_FIRE);
        ctx.getAttacker().getAttachedEnergies().addAll(List.of(fire1, fire2, fire3));

        Primitives.damagePerExcessEnergyOfType(ctx, EnergyType.BASIC_FIRE, 1, 20);
        assertEquals(40, ctx.getBonusDamage()); // 2 excess × 20
    }

    @Test
    void damagePerExcessEnergyOfType_noExcess_noBonusDamage() {
        GameState state = fullState();
        AttackContext ctx = fullCtx(state);
        EnergyCard fire = typedEnergy("Fire Energy", EnergyType.BASIC_FIRE);
        ctx.getAttacker().getAttachedEnergies().add(fire);

        Primitives.damagePerExcessEnergyOfType(ctx, EnergyType.BASIC_FIRE, 2, 20); // need 2, have 1
        assertEquals(0, ctx.getBonusDamage());
    }

    @Test
    void damageSingleBenchTarget_nullIndex_throws() {
        GameState state = fullState();
        AttackContext ctx = fullCtx(state);
        // attackTargetBenchIndex is null
        assertThrows(RuleViolationException.class, () -> Primitives.damageSingleBenchTarget(ctx, 20));
    }

    @Test
    void damageSingleBenchTarget_validIndex_damagesBench() {
        GameState state = fullState();
        AttackContext ctx = fullCtx(state);
        PokemonInPlay b = benchPokemon("Target");
        state.getPlayer2().getBench().add(b);
        ctx.setAttackTargetBenchIndex(0);

        Primitives.damageSingleBenchTarget(ctx, 20);

        assertEquals(2, b.getDamageCounters());
    }

    @Test
    void damageSingleBenchTarget_outOfBounds_throws() {
        GameState state = fullState();
        AttackContext ctx = fullCtx(state);
        ctx.setAttackTargetBenchIndex(5); // bench is empty
        assertThrows(RuleViolationException.class, () -> Primitives.damageSingleBenchTarget(ctx, 20));
    }

    @Test
    void damageTwoBenchTargets_nullFirstIndex_throws() {
        GameState state = fullState();
        AttackContext ctx = fullCtx(state);
        assertThrows(RuleViolationException.class, () -> Primitives.damageTwoBenchTargets(ctx, 20));
    }

    @Test
    void damageTwoBenchTargets_bothValid_bothDamaged() {
        GameState state = fullState();
        AttackContext ctx = fullCtx(state);
        PokemonInPlay b1 = benchPokemon("B1");
        PokemonInPlay b2 = benchPokemon("B2");
        state.getPlayer2().getBench().addAll(List.of(b1, b2));
        ctx.setAttackTargetBenchIndex(0);
        ctx.setAttackSecondTargetBenchIndex(1);

        Primitives.damageTwoBenchTargets(ctx, 20);

        assertEquals(2, b1.getDamageCounters());
        assertEquals(2, b2.getDamageCounters());
    }

    @Test
    void forceOpponentBenchSwitch_nullIndex_throws() {
        GameState state = fullState();
        AttackContext ctx = fullCtx(state);
        assertThrows(RuleViolationException.class, () -> Primitives.forceOpponentBenchSwitch(ctx));
    }

    @Test
    void forceOpponentBenchSwitch_validIndex_switches() {
        GameState state = fullState();
        AttackContext ctx = fullCtx(state);
        PokemonInPlay b = benchPokemon("Benched");
        state.getPlayer2().getBench().add(b);
        ctx.setAttackTargetBenchIndex(0);
        PokemonInPlay oldActive = state.getPlayer2().getActivePokemon();

        Primitives.forceOpponentBenchSwitch(ctx);

        assertSame(b, state.getPlayer2().getActivePokemon());
        assertTrue(state.getPlayer2().getBench().contains(oldActive));
    }

    @Test
    void forceOpponentBenchSwitch_outOfBounds_throws() {
        GameState state = fullState();
        AttackContext ctx = fullCtx(state);
        ctx.setAttackTargetBenchIndex(5); // bench is empty
        assertThrows(RuleViolationException.class, () -> Primitives.forceOpponentBenchSwitch(ctx));
    }

    @Test
    void returnEnergiesOfTypeToHand_foundEnergy_movedToHand() {
        GameState state = fullState();
        AttackContext ctx = fullCtx(state);
        EnergyCard fire = typedEnergy("Fire Energy", EnergyType.BASIC_FIRE);
        ctx.getAttacker().getAttachedEnergies().add(fire);

        Primitives.returnEnergiesOfTypeToHand(ctx, EnergyType.BASIC_FIRE, 1);

        assertTrue(ctx.getAttacker().getAttachedEnergies().isEmpty());
        assertTrue(state.getPlayer1().getHand().contains(fire));
    }

    @Test
    void returnEnergiesOfTypeToHand_notFound_handUnchanged() {
        GameState state = fullState();
        AttackContext ctx = fullCtx(state);
        // no energies attached
        Primitives.returnEnergiesOfTypeToHand(ctx, EnergyType.BASIC_FIRE, 1);
        assertTrue(state.getPlayer1().getHand().isEmpty());
    }

    @Test
    void lockOpponentStadiumNextTurn_setsFlag() {
        GameState state = fullState();
        AttackContext ctx = fullCtx(state);
        Primitives.lockOpponentStadiumNextTurn(ctx);
        assertTrue(state.getPlayer2().isCannotPlayStadiumNextTurn());
    }

    @Test
    void discardActiveStadium_setsStadiumToNull() {
        GameState state = fullState();
        AttackContext ctx = fullCtx(state);
        TrainerCard stadium = new TrainerCard();
        stadium.setId("s1");
        stadium.setName("Stadium");
        state.setStadium(stadium);

        Primitives.discardActiveStadium(ctx);
        assertNull(state.getStadium());
    }

    @Test
    void lockThisAttackNextTurn_setsForbiddenAttack() {
        GameState state = fullState();
        AttackContext ctx = fullCtx(state);
        Primitives.lockThisAttackNextTurn(ctx);
        assertEquals("TestAttack", ctx.getAttacker().getForbiddenAttackNextTurn());
        assertEquals(1, ctx.getAttacker().getForbiddenAttackSetTurn());
    }

    // ── Batch 07 ─────────────────────────────────────────────────────────────

    @Test
    void drawCards_drawsFromDeck() {
        GameState state = fullState();
        AttackContext ctx = fullCtx(state);
        PokemonCard c1 = new PokemonCard(); c1.setId("d1"); c1.setName("d1");
        PokemonCard c2 = new PokemonCard(); c2.setId("d2"); c2.setName("d2");
        state.getPlayer1().getDeck().addAll(List.of(c1, c2));

        Primitives.drawCards(ctx, 1);

        assertEquals(1, state.getPlayer1().getHand().size());
        assertEquals(1, state.getPlayer1().getDeck().size());
    }

    @Test
    void drawCards_fewerThanRequested_drawsAll() {
        GameState state = fullState();
        AttackContext ctx = fullCtx(state);
        PokemonCard c = new PokemonCard(); c.setId("d1"); c.setName("d1");
        state.getPlayer1().getDeck().add(c);

        Primitives.drawCards(ctx, 5);

        assertEquals(1, state.getPlayer1().getHand().size());
        assertTrue(state.getPlayer1().getDeck().isEmpty());
    }

    @Test
    void drawUntilHandSizeN_alreadyAtN_noOp() {
        GameState state = fullState();
        AttackContext ctx = fullCtx(state);
        PokemonCard c = new PokemonCard(); c.setId("h1"); c.setName("h1");
        state.getPlayer1().getHand().add(c);
        state.getPlayer1().getDeck().add(new PokemonCard());

        Primitives.drawUntilHandSizeN(ctx, 1); // already has 1

        assertEquals(1, state.getPlayer1().getHand().size());
    }

    @Test
    void drawUntilHandSizeN_handBelowN_draws() {
        GameState state = fullState();
        AttackContext ctx = fullCtx(state);
        PokemonCard c1 = new PokemonCard(); c1.setId("d1"); c1.setName("d1");
        PokemonCard c2 = new PokemonCard(); c2.setId("d2"); c2.setName("d2");
        state.getPlayer1().getDeck().addAll(List.of(c1, c2));

        Primitives.drawUntilHandSizeN(ctx, 2);

        assertEquals(2, state.getPlayer1().getHand().size());
    }

    @Test
    void bonusDamageIfDefendingIsTeamPlasma_matchingSubtype_addBonus() {
        GameState state = fullState();
        AttackContext ctx = fullCtx(state);
        PokemonCard defCard = (PokemonCard) ctx.getDefender().getCard();
        defCard.setSubtypes(List.of("Team Plasma"));

        Primitives.bonusDamageIfDefendingIsTeamPlasma(ctx, 30);

        assertEquals(30, ctx.getBonusDamage());
    }

    @Test
    void bonusDamageIfDefendingIsTeamPlasma_noSubtype_noBonus() {
        GameState state = fullState();
        AttackContext ctx = fullCtx(state);

        Primitives.bonusDamageIfDefendingIsTeamPlasma(ctx, 30);

        assertEquals(0, ctx.getBonusDamage());
    }

    @Test
    void bonusDamageIfDefendingIsEX_isEx_addBonus() {
        GameState state = fullState();
        AttackContext ctx = fullCtx(state);
        PokemonCard defCard = (PokemonCard) ctx.getDefender().getCard();
        defCard.setEx(true);

        Primitives.bonusDamageIfDefendingIsEX(ctx, 50);

        assertEquals(50, ctx.getBonusDamage());
    }

    @Test
    void bonusDamageIfDefendingIsEX_notEx_noBonus() {
        GameState state = fullState();
        AttackContext ctx = fullCtx(state);

        Primitives.bonusDamageIfDefendingIsEX(ctx, 50);

        assertEquals(0, ctx.getBonusDamage());
    }

    @Test
    void selfSwitchWithBench_nullIndex_noOp() {
        GameState state = fullState();
        AttackContext ctx = fullCtx(state);
        PokemonInPlay originalActive = state.getPlayer1().getActivePokemon();

        Primitives.selfSwitchWithBench(ctx); // null index

        assertSame(originalActive, state.getPlayer1().getActivePokemon());
    }

    @Test
    void selfSwitchWithBench_validIndex_switches() {
        GameState state = fullState();
        AttackContext ctx = fullCtx(state);
        PokemonInPlay b = benchPokemon("BenchPoke");
        state.getPlayer1().getBench().add(b);
        ctx.setAttackTargetBenchIndex(0);
        PokemonInPlay oldActive = state.getPlayer1().getActivePokemon();

        Primitives.selfSwitchWithBench(ctx);

        assertSame(b, state.getPlayer1().getActivePokemon());
        assertTrue(state.getPlayer1().getBench().contains(oldActive));
    }

    @Test
    void selfSwitchWithBench_outOfBounds_noOp() {
        GameState state = fullState();
        AttackContext ctx = fullCtx(state);
        ctx.setAttackTargetBenchIndex(5); // no bench pokémon
        PokemonInPlay original = state.getPlayer1().getActivePokemon();

        Primitives.selfSwitchWithBench(ctx); // should not throw, just no-op

        assertSame(original, state.getPlayer1().getActivePokemon());
    }

    @Test
    void healOneOfYourPokemon_nullIndex_healsActive() {
        GameState state = fullState();
        AttackContext ctx = fullCtx(state);
        state.getPlayer1().getActivePokemon().setDamageCounters(5);

        Primitives.healOneOfYourPokemon(ctx, 30); // 3 counters

        assertEquals(2, state.getPlayer1().getActivePokemon().getDamageCounters());
    }

    @Test
    void healOneOfYourPokemon_validBenchIndex_healsBench() {
        GameState state = fullState();
        AttackContext ctx = fullCtx(state);
        PokemonInPlay b = benchPokemon("Bench");
        b.setDamageCounters(4);
        state.getPlayer1().getBench().add(b);
        ctx.setAttackTargetBenchIndex(0);

        Primitives.healOneOfYourPokemon(ctx, 20); // 2 counters

        assertEquals(2, b.getDamageCounters());
    }

    @Test
    void healOneOfYourPokemon_outOfBounds_noOp() {
        GameState state = fullState();
        AttackContext ctx = fullCtx(state);
        ctx.setAttackTargetBenchIndex(5); // no bench pokémon

        // should not throw
        Primitives.healOneOfYourPokemon(ctx, 20);
    }

    @Test
    void healAllBenched_healsBench() {
        GameState state = fullState();
        AttackContext ctx = fullCtx(state);
        PokemonInPlay b = benchPokemon("Bench");
        b.setDamageCounters(3);
        state.getPlayer1().getBench().add(b);

        Primitives.healAllBenched(ctx, 20); // 2 counters

        assertEquals(1, b.getDamageCounters());
    }

    @Test
    void reduceDefenderDamageNextTurn_accumulates() {
        GameState state = fullState();
        AttackContext ctx = fullCtx(state);
        ctx.getDefender().setIncomingDamageReductionNextTurn(10);
        Primitives.reduceDefenderDamageNextTurn(ctx, 20);
        assertEquals(30, ctx.getDefender().getIncomingDamageReductionNextTurn());
    }

    @Test
    void bonusDamageIfHasTool_toolAttached_addBonus() {
        GameState state = fullState();
        AttackContext ctx = fullCtx(state);
        TrainerCard tool = new TrainerCard();
        tool.setId("t1");
        tool.setName("Tool");
        ctx.getAttacker().setAttachedTool(tool);

        Primitives.bonusDamageIfHasTool(ctx, 20);

        assertEquals(20, ctx.getBonusDamage());
    }

    @Test
    void bonusDamageIfHasTool_noTool_noBonus() {
        GameState state = fullState();
        AttackContext ctx = fullCtx(state);

        Primitives.bonusDamageIfHasTool(ctx, 20);

        assertEquals(0, ctx.getBonusDamage());
    }

    @Test
    void lockOpponentSupporterNextTurn_setsFlag() {
        GameState state = fullState();
        AttackContext ctx = fullCtx(state);
        Primitives.lockOpponentSupporterNextTurn(ctx);
        assertTrue(state.getPlayer2().isCannotPlaySupporterNextTurn());
    }

    @Test
    void discardTypedEnergyFromDefender_found_removed() {
        GameState state = fullState();
        AttackContext ctx = fullCtx(state);
        EnergyCard fire = typedEnergy("Fire Energy", EnergyType.BASIC_FIRE);
        ctx.getDefender().getAttachedEnergies().add(fire);

        Primitives.discardTypedEnergyFromDefender(ctx, EnergyType.BASIC_FIRE);

        assertTrue(ctx.getDefender().getAttachedEnergies().isEmpty());
        assertTrue(state.getPlayer2().getDiscardPile().contains(fire));
    }

    @Test
    void discardTypedEnergyFromDefender_notFound_noOp() {
        GameState state = fullState();
        AttackContext ctx = fullCtx(state);
        EnergyCard water = typedEnergy("Water Energy", EnergyType.BASIC_WATER);
        ctx.getDefender().getAttachedEnergies().add(water);

        Primitives.discardTypedEnergyFromDefender(ctx, EnergyType.BASIC_FIRE);

        assertEquals(1, ctx.getDefender().getAttachedEnergies().size());
        assertTrue(state.getPlayer2().getDiscardPile().isEmpty());
    }

    @Test
    void bonusDamagePerEnergyOnDefending_multiplied() {
        GameState state = fullState();
        AttackContext ctx = fullCtx(state);
        ctx.getDefender().getAttachedEnergies().add(energy("E1"));
        ctx.getDefender().getAttachedEnergies().add(energy("E2"));
        ctx.getDefender().getAttachedEnergies().add(energy("E3"));

        Primitives.bonusDamagePerEnergyOnDefending(ctx, 10);

        assertEquals(30, ctx.getBonusDamage());
    }

    @Test
    void bonusDamageIfDefendingIsType_typeMatches_addBonus() {
        GameState state = fullState();
        AttackContext ctx = fullCtx(state);
        // defender's active is p2-active with type "Colorless"
        Primitives.bonusDamageIfDefendingIsType(ctx, EnergyType.BASIC_COLORLESS, 20);
        assertEquals(20, ctx.getBonusDamage());
    }

    @Test
    void bonusDamageIfDefendingIsType_typeDoesNotMatch_noBonus() {
        GameState state = fullState();
        AttackContext ctx = fullCtx(state);
        Primitives.bonusDamageIfDefendingIsType(ctx, EnergyType.BASIC_FIRE, 20);
        assertEquals(0, ctx.getBonusDamage());
    }

    @Test
    void searchDeckForNBasicToBench_nullFilter_basicFound_benched() {
        GameState state = fullState();
        AttackContext ctx = fullCtx(state);
        PokemonCard basic = new PokemonCard();
        basic.setId("bp1");
        basic.setName("Pikachu");
        basic.setStage(CardStage.BASIC);
        basic.setTypes(List.of("Lightning"));
        state.getPlayer1().getDeck().add(basic);

        Primitives.searchDeckForNBasicToBench(ctx, null, 1);

        assertEquals(1, state.getPlayer1().getBench().size());
        assertSame(basic, state.getPlayer1().getBench().get(0).getCard());
    }

    @Test
    void abilitiesSuppressed_nullPip_returnsFalse() {
        GameState state = fullState();
        assertFalse(Primitives.abilitiesSuppressed(null, state));
    }

    @Test
    void abilitiesSuppressed_suppressedUntilCurrentTurn_returnsTrue() {
        GameState state = fullState();
        state.setTurn(5);
        PokemonInPlay pip = benchPokemon("Gastro");
        pip.setAbilitiesSuppressedUntilTurn(5);
        assertTrue(Primitives.abilitiesSuppressed(pip, state));
    }

    @Test
    void abilitiesSuppressed_turnExceeded_returnsFalse() {
        GameState state = fullState();
        state.setTurn(6);
        PokemonInPlay pip = benchPokemon("Gastro");
        pip.setAbilitiesSuppressedUntilTurn(5);
        assertFalse(Primitives.abilitiesSuppressed(pip, state));
    }

    @Test
    void discardAllToolsFromOpponent_discardsToolsFromActiveAndBench() {
        GameState state = fullState();
        AttackContext ctx = fullCtx(state);
        TrainerCard t1 = new TrainerCard(); t1.setId("t1"); t1.setName("Tool1");
        TrainerCard t2 = new TrainerCard(); t2.setId("t2"); t2.setName("Tool2");
        ctx.getDefender().getAttachedTools().add(t1);
        PokemonInPlay b = benchPokemon("Bench");
        b.getAttachedTools().add(t2);
        state.getPlayer2().getBench().add(b);

        Primitives.discardAllToolsFromOpponent(ctx);

        assertTrue(ctx.getDefender().getAttachedTools().isEmpty());
        assertTrue(b.getAttachedTools().isEmpty());
        assertEquals(2, state.getPlayer2().getDiscardPile().size());
    }

    @Test
    void discardAnyEnergyFromDefender_emptyEnergies_noOp() {
        GameState state = fullState();
        AttackContext ctx = fullCtx(state);
        Primitives.discardAnyEnergyFromDefender(ctx);
        assertTrue(state.getPlayer2().getDiscardPile().isEmpty());
    }

    @Test
    void discardAnyEnergyFromDefender_withEnergy_removesFirst() {
        GameState state = fullState();
        AttackContext ctx = fullCtx(state);
        EnergyCard e = energy("Fire Energy");
        ctx.getDefender().getAttachedEnergies().add(e);

        Primitives.discardAnyEnergyFromDefender(ctx);

        assertTrue(ctx.getDefender().getAttachedEnergies().isEmpty());
        assertTrue(state.getPlayer2().getDiscardPile().contains(e));
    }

    @Test
    void searchDeckForTypedEnergyAndAttachToSelf_found_attached() {
        GameState state = fullState();
        AttackContext ctx = fullCtx(state);
        EnergyCard fire = typedEnergy("Fire Energy", EnergyType.BASIC_FIRE);
        state.getPlayer1().getDeck().add(fire);

        Primitives.searchDeckForTypedEnergyAndAttachToSelf(ctx, EnergyType.BASIC_FIRE);

        assertTrue(ctx.getAttacker().getAttachedEnergies().contains(fire));
        assertFalse(state.getPlayer1().getDeck().contains(fire));
    }

    @Test
    void searchDeckForTypedEnergyAndAttachToSelf_notFound_noOp() {
        GameState state = fullState();
        AttackContext ctx = fullCtx(state);
        // deck is empty

        Primitives.searchDeckForTypedEnergyAndAttachToSelf(ctx, EnergyType.BASIC_FIRE);

        assertTrue(ctx.getAttacker().getAttachedEnergies().isEmpty());
    }

    @Test
    void searchDeckForBasicEnergyAndAttachToAny_nullIndex_attachesToActive() {
        GameState state = fullState();
        AttackContext ctx = fullCtx(state);
        EnergyCard water = typedEnergy("Water Energy", EnergyType.BASIC_WATER);
        state.getPlayer1().getDeck().add(water);

        Primitives.searchDeckForBasicEnergyAndAttachToAny(ctx);

        assertTrue(state.getPlayer1().getActivePokemon().getAttachedEnergies().contains(water));
    }

    @Test
    void searchDeckForBasicEnergyAndAttachToAny_benchIndex_attachesToBench() {
        GameState state = fullState();
        AttackContext ctx = fullCtx(state);
        EnergyCard water = typedEnergy("Water Energy", EnergyType.BASIC_WATER);
        state.getPlayer1().getDeck().add(water);
        PokemonInPlay b = benchPokemon("Bench");
        state.getPlayer1().getBench().add(b);
        ctx.setAttackTargetBenchIndex(0);

        Primitives.searchDeckForBasicEnergyAndAttachToAny(ctx);

        assertTrue(b.getAttachedEnergies().contains(water));
    }

    // ── Batch 08 Q-series ────────────────────────────────────────────────────

    @Test
    void preventAllDamageOnSelfNextTurnOnHeads_heads_setsFlag() {
        GameState state = fullState();
        state.setRngSeed(2L); // seed=2 → Murmur3 hash → true (heads)
        AttackContext ctx = fullCtx(state);
        Primitives.preventAllDamageOnSelfNextTurnOnHeads(ctx);
        assertTrue(ctx.getAttacker().isPreventAllIncomingDamageNextTurn());
    }

    @Test
    void preventAllDamageOnSelfNextTurnOnHeads_tails_flagNotSet() {
        GameState state = fullState();
        state.setRngSeed(0L); // seed=0 → Murmur3 hash → false (tails)
        AttackContext ctx = fullCtx(state);
        Primitives.preventAllDamageOnSelfNextTurnOnHeads(ctx);
        assertFalse(ctx.getAttacker().isPreventAllIncomingDamageNextTurn());
    }

    @Test
    void preventAllDamageOnSelfIfLastCoinWasHeads_true_setsFlag() {
        GameState state = fullState();
        AttackContext ctx = fullCtx(state);
        ctx.setLastCoinResult(Boolean.TRUE);
        Primitives.preventAllDamageOnSelfIfLastCoinWasHeads(ctx);
        assertTrue(ctx.getAttacker().isPreventAllIncomingDamageNextTurn());
    }

    @Test
    void preventAllDamageOnSelfIfLastCoinWasHeads_false_flagNotSet() {
        GameState state = fullState();
        AttackContext ctx = fullCtx(state);
        ctx.setLastCoinResult(Boolean.FALSE);
        Primitives.preventAllDamageOnSelfIfLastCoinWasHeads(ctx);
        assertFalse(ctx.getAttacker().isPreventAllIncomingDamageNextTurn());
    }

    @Test
    void preventAllDamageOnSelfIfLastCoinWasHeads_null_flagNotSet() {
        GameState state = fullState();
        AttackContext ctx = fullCtx(state);
        // lastCoinResult is null by default
        Primitives.preventAllDamageOnSelfIfLastCoinWasHeads(ctx);
        assertFalse(ctx.getAttacker().isPreventAllIncomingDamageNextTurn());
    }

    @Test
    void retrieveNTypedEnergyFromDiscardToHand_foundN_movedToHand() {
        GameState state = fullState();
        AttackContext ctx = fullCtx(state);
        EnergyCard fire1 = typedEnergy("Fire Energy 1", EnergyType.BASIC_FIRE);
        EnergyCard fire2 = typedEnergy("Fire Energy 2", EnergyType.BASIC_FIRE);
        state.getPlayer1().getDiscardPile().addAll(List.of(fire1, fire2));

        Primitives.retrieveNTypedEnergyFromDiscardToHand(ctx, EnergyType.BASIC_FIRE, 1);

        assertEquals(1, state.getPlayer1().getHand().size());
        assertEquals(1, state.getPlayer1().getDiscardPile().size());
    }

    @Test
    void bonusDamagePerDamageCounterOnDefender_multiplied() {
        GameState state = fullState();
        AttackContext ctx = fullCtx(state);
        ctx.getDefender().setDamageCounters(3);
        Primitives.bonusDamagePerDamageCounterOnDefender(ctx, 10);
        assertEquals(30, ctx.getBonusDamage());
    }

    @Test
    void bonusDamageIfDefenderHasDamageCounters_hasCounters_addBonus() {
        GameState state = fullState();
        AttackContext ctx = fullCtx(state);
        ctx.getDefender().setDamageCounters(1);
        Primitives.bonusDamageIfDefenderHasDamageCounters(ctx, 30);
        assertEquals(30, ctx.getBonusDamage());
    }

    @Test
    void bonusDamageIfDefenderHasDamageCounters_noCounters_noBonus() {
        GameState state = fullState();
        AttackContext ctx = fullCtx(state);
        Primitives.bonusDamageIfDefenderHasDamageCounters(ctx, 30);
        assertEquals(0, ctx.getBonusDamage());
    }

    @Test
    void bonusDamageIfSelfHasDamageCounters_hasCounters_addBonus() {
        GameState state = fullState();
        AttackContext ctx = fullCtx(state);
        ctx.getAttacker().setDamageCounters(2);
        Primitives.bonusDamageIfSelfHasDamageCounters(ctx, 20);
        assertEquals(20, ctx.getBonusDamage());
    }

    @Test
    void bonusDamageIfSelfHasDamageCounters_noCounters_noBonus() {
        GameState state = fullState();
        AttackContext ctx = fullCtx(state);
        Primitives.bonusDamageIfSelfHasDamageCounters(ctx, 20);
        assertEquals(0, ctx.getBonusDamage());
    }

    @Test
    void bonusDamageIfSameHandCount_same_addBonus() {
        GameState state = fullState();
        AttackContext ctx = fullCtx(state);
        // both players have 0 cards in hand by default
        Primitives.bonusDamageIfSameHandCount(ctx, 20);
        assertEquals(20, ctx.getBonusDamage());
    }

    @Test
    void bonusDamageIfSameHandCount_different_noBonus() {
        GameState state = fullState();
        AttackContext ctx = fullCtx(state);
        state.getPlayer1().getHand().add(energy("E"));
        Primitives.bonusDamageIfSameHandCount(ctx, 20);
        assertEquals(0, ctx.getBonusDamage());
    }

    @Test
    void discardNRandomFromOpponentHand_discardsN() {
        GameState state = fullState();
        AttackContext ctx = fullCtx(state);
        PokemonCard c1 = new PokemonCard(); c1.setId("h1"); c1.setName("h1");
        PokemonCard c2 = new PokemonCard(); c2.setId("h2"); c2.setName("h2");
        state.getPlayer2().getHand().addAll(List.of(c1, c2));

        Primitives.discardNRandomFromOpponentHand(ctx, 1);

        assertEquals(1, state.getPlayer2().getHand().size());
        assertEquals(1, state.getPlayer2().getDiscardPile().size());
    }

    @Test
    void preventDamageFromBasicNextTurn_setsFlag() {
        GameState state = fullState();
        AttackContext ctx = fullCtx(state);
        Primitives.preventDamageFromBasicNextTurn(ctx);
        assertTrue(ctx.getAttacker().isPreventDamageFromBasicNextTurn());
    }

    @Test
    void lockOpponentItemNextTurn_setsFlag() {
        GameState state = fullState();
        AttackContext ctx = fullCtx(state);
        Primitives.lockOpponentItemNextTurn(ctx);
        assertTrue(state.getPlayer2().isCannotPlayItemNextTurn());
    }

    @Test
    void lockOpponentCoinFlipsToTails_setsFlag() {
        GameState state = fullState();
        AttackContext ctx = fullCtx(state);
        Primitives.lockOpponentCoinFlipsToTails(ctx);
        assertTrue(state.getPlayer2().isCoinFlipsAreForcedTails());
    }

    @Test
    void searchDeckForNPokemonToHand_found_movedAndShuffled() {
        GameState state = fullState();
        AttackContext ctx = fullCtx(state);
        PokemonCard p1 = new PokemonCard(); p1.setId("p1"); p1.setName("p1");
        PokemonCard p2 = new PokemonCard(); p2.setId("p2"); p2.setName("p2");
        EnergyCard e = energy("Fire Energy");
        state.getPlayer1().getDeck().addAll(List.of(p1, e, p2));

        Primitives.searchDeckForNPokemonToHand(ctx, 1);

        assertEquals(1, state.getPlayer1().getHand().size());
        assertEquals(2, state.getPlayer1().getDeck().size());
    }

    @Test
    void searchDeckForNamedPokemonToBench_found_benched() {
        GameState state = fullState();
        AttackContext ctx = fullCtx(state);
        PokemonCard pikachu = new PokemonCard();
        pikachu.setId("pk1");
        pikachu.setName("Pikachu");
        pikachu.setStage(CardStage.BASIC);
        state.getPlayer1().getDeck().add(pikachu);

        Primitives.searchDeckForNamedPokemonToBench(ctx, "Pikachu", 1);

        assertEquals(1, state.getPlayer1().getBench().size());
        assertSame(pikachu, state.getPlayer1().getBench().get(0).getCard());
        assertFalse(state.getPlayer1().getDeck().contains(pikachu));
    }

    @Test
    void searchDeckForSupporterToHand_found_movedToHand() {
        GameState state = fullState();
        AttackContext ctx = fullCtx(state);
        TrainerCard supporter = new TrainerCard();
        supporter.setId("sup1");
        supporter.setName("Professor's Research");
        supporter.setTrainerType(TrainerType.SUPPORTER);
        state.getPlayer1().getDeck().add(supporter);

        Primitives.searchDeckForSupporterToHand(ctx);

        assertTrue(state.getPlayer1().getHand().contains(supporter));
        assertFalse(state.getPlayer1().getDeck().contains(supporter));
    }

    @Test
    void searchDeckForSupporterToHand_notFound_noOp() {
        GameState state = fullState();
        AttackContext ctx = fullCtx(state);
        // deck is empty
        Primitives.searchDeckForSupporterToHand(ctx);
        assertTrue(state.getPlayer1().getHand().isEmpty());
    }

    @Test
    void retrieveNPokemonFromDiscard_foundN_movedToHand() {
        GameState state = fullState();
        AttackContext ctx = fullCtx(state);
        PokemonCard p1 = new PokemonCard(); p1.setId("p1"); p1.setName("p1");
        PokemonCard p2 = new PokemonCard(); p2.setId("p2"); p2.setName("p2");
        state.getPlayer1().getDiscardPile().addAll(List.of(p1, p2));

        Primitives.retrieveNPokemonFromDiscard(ctx, 1);

        assertEquals(1, state.getPlayer1().getHand().size());
        assertEquals(1, state.getPlayer1().getDiscardPile().size());
    }

    @Test
    void singleFlipHeadsBonusTailsSelfDamage_heads_addBonus() {
        GameState state = fullState();
        state.setRngSeed(2L); // seed=2 → Murmur3 hash → true (heads)
        AttackContext ctx = fullCtx(state);
        Primitives.singleFlipHeadsBonusTailsSelfDamage(ctx, 30, 20);
        assertEquals(30, ctx.getBonusDamage());
        assertEquals(0, ctx.getAttacker().getDamageCounters());
    }

    @Test
    void singleFlipHeadsBonusTailsSelfDamage_tails_selfDamage() {
        GameState state = fullState();
        state.setRngSeed(0L); // seed=0 → Murmur3 hash → false (tails)
        AttackContext ctx = fullCtx(state);
        Primitives.singleFlipHeadsBonusTailsSelfDamage(ctx, 30, 20);
        assertEquals(0, ctx.getBonusDamage());
        assertEquals(2, ctx.getAttacker().getDamageCounters()); // 20/10=2
    }

    @Test
    void requiresSelfConfusedOrDoNothing_notConfused_setsBaseDamageZero() {
        GameState state = fullState();
        AttackContext ctx = fullCtx(state);
        // attacker is not confused
        Primitives.requiresSelfConfusedOrDoNothing(ctx);
        assertEquals(0, ctx.getBaseDamageOverride());
    }

    @Test
    void requiresSelfConfusedOrDoNothing_confused_doesNothing() {
        GameState state = fullState();
        AttackContext ctx = fullCtx(state);
        ctx.getAttacker().getStatusConditions().applyExclusive(ExclusiveStatusCondition.CONFUSED, 1);
        ctx.setBaseDamageOverride(50);
        Primitives.requiresSelfConfusedOrDoNothing(ctx);
        assertEquals(50, ctx.getBaseDamageOverride()); // unchanged
    }

    @Test
    void attachNTypedEnergyFromDiscardToSelf_foundN_attached() {
        GameState state = fullState();
        AttackContext ctx = fullCtx(state);
        EnergyCard fire1 = typedEnergy("Fire Energy 1", EnergyType.BASIC_FIRE);
        EnergyCard fire2 = typedEnergy("Fire Energy 2", EnergyType.BASIC_FIRE);
        state.getPlayer1().getDiscardPile().addAll(List.of(fire1, fire2));

        Primitives.attachNTypedEnergyFromDiscardToSelf(ctx, EnergyType.BASIC_FIRE, 1);

        assertEquals(1, ctx.getAttacker().getAttachedEnergies().size());
        assertEquals(1, state.getPlayer1().getDiscardPile().size());
    }

    @Test
    void discardNTypedEnergiesFromSelf_foundN_discarded() {
        GameState state = fullState();
        AttackContext ctx = fullCtx(state);
        EnergyCard fire1 = typedEnergy("Fire Energy 1", EnergyType.BASIC_FIRE);
        EnergyCard fire2 = typedEnergy("Fire Energy 2", EnergyType.BASIC_FIRE);
        ctx.getAttacker().getAttachedEnergies().addAll(List.of(fire1, fire2));

        Primitives.discardNTypedEnergiesFromSelf(ctx, EnergyType.BASIC_FIRE, 1);

        assertEquals(1, ctx.getAttacker().getAttachedEnergies().size());
        assertEquals(1, state.getPlayer1().getDiscardPile().size());
    }

    @Test
    void bonusPrizeIfKO_knockedOut_takesExtraPrizes() {
        GameState state = fullState();
        AttackContext ctx = fullCtx(state);
        // Set defender HP to 30, 3 damage counters → KO
        PokemonCard defCard = (PokemonCard) ctx.getDefender().getCard();
        defCard.setHp(30);
        ctx.getDefender().setDamageCounters(3); // 30 damage = exactly KO

        PokemonCard prize = new PokemonCard(); prize.setId("pr1"); prize.setName("pr1");
        state.getPlayer1().getPrizeCards().add(prize);

        Primitives.bonusPrizeIfKO(ctx, 1);

        assertTrue(state.getPlayer1().getHand().contains(prize));
        assertTrue(state.getPlayer1().getPrizeCards().isEmpty());
    }

    @Test
    void bonusPrizeIfKO_notKO_noPrizes() {
        GameState state = fullState();
        AttackContext ctx = fullCtx(state);
        PokemonCard defCard = (PokemonCard) ctx.getDefender().getCard();
        defCard.setHp(100);
        ctx.getDefender().setDamageCounters(1); // only 10 damage, not KO

        PokemonCard prize = new PokemonCard(); prize.setId("pr1"); prize.setName("pr1");
        state.getPlayer1().getPrizeCards().add(prize);

        Primitives.bonusPrizeIfKO(ctx, 1);

        assertFalse(state.getPlayer1().getHand().contains(prize));
        assertEquals(1, state.getPlayer1().getPrizeCards().size());
    }

    @Test
    void searchDeckForNAnyCardsToHand_foundCards_shuffled() {
        GameState state = fullState();
        AttackContext ctx = fullCtx(state);
        PokemonCard c1 = new PokemonCard(); c1.setId("c1"); c1.setName("c1");
        PokemonCard c2 = new PokemonCard(); c2.setId("c2"); c2.setName("c2");
        state.getPlayer1().getDeck().addAll(List.of(c1, c2));

        Primitives.searchDeckForNAnyCardsToHand(ctx, 1);

        assertEquals(1, state.getPlayer1().getHand().size());
        assertEquals(1, state.getPlayer1().getDeck().size());
    }

    @Test
    void bonusDamageAndMultiStatusIfHandEmpty_handEmpty_addsBonusAndRunsEffects() {
        GameState state = fullState();
        AttackContext ctx = fullCtx(state);
        // hand is empty by default
        boolean[] effectRan = {false};
        Primitives.bonusDamageAndMultiStatusIfHandEmpty(ctx, 30, c -> effectRan[0] = true);
        assertEquals(30, ctx.getBonusDamage());
        assertTrue(effectRan[0]);
    }

    @Test
    void bonusDamageAndMultiStatusIfHandEmpty_handNotEmpty_noOp() {
        GameState state = fullState();
        AttackContext ctx = fullCtx(state);
        state.getPlayer1().getHand().add(energy("E"));
        boolean[] effectRan = {false};
        Primitives.bonusDamageAndMultiStatusIfHandEmpty(ctx, 30, c -> effectRan[0] = true);
        assertEquals(0, ctx.getBonusDamage());
        assertFalse(effectRan[0]);
    }

    // ── Batch 09 R-series ────────────────────────────────────────────────────

    @Test
    void flipUntilTailsOrConfuseIfFirstTails_firstTails_confusesDefender() {
        GameState state = fullState();
        state.setRngSeed(0L); // seed=0 → Murmur3 hash → false (tails)
        AttackContext ctx = fullCtx(state);
        Primitives.flipUntilTailsOrConfuseIfFirstTails(ctx, 20);
        assertEquals(0, ctx.getBaseDamageOverride());
        assertEquals(ExclusiveStatusCondition.CONFUSED,
                ctx.getDefender().getStatusConditions().getExclusiveCondition());
    }

    @Test
    void reduceIncomingDamageOnSelfNextTurn_accumulates() {
        GameState state = fullState();
        AttackContext ctx = fullCtx(state);
        ctx.getAttacker().setIncomingDamageReductionNextTurn(10);
        Primitives.reduceIncomingDamageOnSelfNextTurn(ctx, 20);
        assertEquals(30, ctx.getAttacker().getIncomingDamageReductionNextTurn());
    }

    @Test
    void retrieveNItemCardsFromDiscard_found_movedToHand() {
        GameState state = fullState();
        AttackContext ctx = fullCtx(state);
        TrainerCard item = new TrainerCard();
        item.setId("item1");
        item.setName("Potion");
        item.setTrainerType(TrainerType.ITEM);
        state.getPlayer1().getDiscardPile().add(item);

        Primitives.retrieveNItemCardsFromDiscard(ctx, 1);

        assertTrue(state.getPlayer1().getHand().contains(item));
        assertFalse(state.getPlayer1().getDiscardPile().contains(item));
    }

    @Test
    void bonusDamagePerDamageCounterOnSelf_multiplied() {
        GameState state = fullState();
        AttackContext ctx = fullCtx(state);
        ctx.getAttacker().setDamageCounters(4);
        Primitives.bonusDamagePerDamageCounterOnSelf(ctx, 10);
        assertEquals(40, ctx.getBonusDamage());
    }

    @Test
    void bonusDamageIfSupporterPlayedThisTurn_matches_addBonus() {
        GameState state = fullState();
        AttackContext ctx = fullCtx(state);
        state.getPlayer1().setLastSupporterPlayedThisTurn("Professor's Research");

        Primitives.bonusDamageIfSupporterPlayedThisTurn(ctx, "Professor's Research", 30);
        assertEquals(30, ctx.getBonusDamage());
    }

    @Test
    void bonusDamageIfSupporterPlayedThisTurn_doesNotMatch_noBonus() {
        GameState state = fullState();
        AttackContext ctx = fullCtx(state);
        state.getPlayer1().setLastSupporterPlayedThisTurn("Shauna");

        Primitives.bonusDamageIfSupporterPlayedThisTurn(ctx, "Professor's Research", 30);
        assertEquals(0, ctx.getBonusDamage());
    }

    @Test
    void bonusDamageIfSupporterPlayedThisTurn_null_noBonus() {
        GameState state = fullState();
        AttackContext ctx = fullCtx(state);
        Primitives.bonusDamageIfSupporterPlayedThisTurn(ctx, "Professor's Research", 30);
        assertEquals(0, ctx.getBonusDamage());
    }

    @Test
    void bonusDamageIfMorePrizesThanOpponent_more_addBonus() {
        GameState state = fullState();
        AttackContext ctx = fullCtx(state);
        PokemonCard prize = new PokemonCard(); prize.setId("p1"); prize.setName("p1");
        state.getPlayer1().getPrizeCards().add(prize); // p1 has 1, p2 has 0

        Primitives.bonusDamageIfMorePrizesThanOpponent(ctx, 20);
        assertEquals(20, ctx.getBonusDamage());
    }

    @Test
    void bonusDamageIfMorePrizesThanOpponent_same_noBonus() {
        GameState state = fullState();
        AttackContext ctx = fullCtx(state);
        // both have 0
        Primitives.bonusDamageIfMorePrizesThanOpponent(ctx, 20);
        assertEquals(0, ctx.getBonusDamage());
    }

    @Test
    void knockOutDefenderIfAsleep_asleep_setsCountersToKO() {
        GameState state = fullState();
        AttackContext ctx = fullCtx(state);
        PokemonCard defCard = (PokemonCard) ctx.getDefender().getCard();
        defCard.setHp(60);
        ctx.getDefender().getStatusConditions().applyExclusive(ExclusiveStatusCondition.ASLEEP, 1);

        Primitives.knockOutDefenderIfAsleep(ctx);

        assertEquals(6, ctx.getDefender().getDamageCounters()); // 60/10
    }

    @Test
    void knockOutDefenderIfAsleep_notAsleep_noOp() {
        GameState state = fullState();
        AttackContext ctx = fullCtx(state);
        int before = ctx.getDefender().getDamageCounters();

        Primitives.knockOutDefenderIfAsleep(ctx);

        assertEquals(before, ctx.getDefender().getDamageCounters());
    }

    @Test
    void bonusDamageIfNamedPokemonOnBench_found_addBonus() {
        GameState state = fullState();
        AttackContext ctx = fullCtx(state);
        PokemonInPlay b = benchPokemon("Pikachu");
        state.getPlayer1().getBench().add(b);

        Primitives.bonusDamageIfNamedPokemonOnBench(ctx, "Pikachu", 20);
        assertEquals(20, ctx.getBonusDamage());
    }

    @Test
    void bonusDamageIfNamedPokemonOnBench_notFound_noBonus() {
        GameState state = fullState();
        AttackContext ctx = fullCtx(state);

        Primitives.bonusDamageIfNamedPokemonOnBench(ctx, "Pikachu", 20);
        assertEquals(0, ctx.getBonusDamage());
    }

    @Test
    void ignoreWeakness_setsFlag() {
        GameState state = fullState();
        AttackContext ctx = fullCtx(state);
        Primitives.ignoreWeakness(ctx);
        assertTrue(ctx.isIgnoreWeakness());
    }

    @Test
    void attachTypedEnergyFromDiscardToBenched_nullIdx_noOp() {
        GameState state = fullState();
        AttackContext ctx = fullCtx(state);
        // attackTargetBenchIndex is null
        EnergyCard fire = typedEnergy("Fire Energy", EnergyType.BASIC_FIRE);
        state.getPlayer1().getDiscardPile().add(fire);

        Primitives.attachTypedEnergyFromDiscardToBenched(ctx, EnergyType.BASIC_FIRE);

        assertTrue(state.getPlayer1().getDiscardPile().contains(fire));
    }

    @Test
    void attachTypedEnergyFromDiscardToBenched_foundEnergy_attached() {
        GameState state = fullState();
        AttackContext ctx = fullCtx(state);
        EnergyCard fire = typedEnergy("Fire Energy", EnergyType.BASIC_FIRE);
        state.getPlayer1().getDiscardPile().add(fire);
        PokemonInPlay b = benchPokemon("Bench");
        state.getPlayer1().getBench().add(b);
        ctx.setAttackTargetBenchIndex(0);

        Primitives.attachTypedEnergyFromDiscardToBenched(ctx, EnergyType.BASIC_FIRE);

        assertTrue(b.getAttachedEnergies().contains(fire));
        assertFalse(state.getPlayer1().getDiscardPile().contains(fire));
    }

    @Test
    void returnEnergyFromDefenderToOpponentHand_empty_noOp() {
        GameState state = fullState();
        AttackContext ctx = fullCtx(state);
        Primitives.returnEnergyFromDefenderToOpponentHand(ctx);
        assertTrue(state.getPlayer2().getHand().isEmpty());
    }

    @Test
    void returnEnergyFromDefenderToOpponentHand_withEnergy_movedToHand() {
        GameState state = fullState();
        AttackContext ctx = fullCtx(state);
        EnergyCard e = energy("Fire Energy");
        ctx.getDefender().getAttachedEnergies().add(e);

        Primitives.returnEnergyFromDefenderToOpponentHand(ctx);

        assertTrue(ctx.getDefender().getAttachedEnergies().isEmpty());
        assertTrue(state.getPlayer2().getHand().contains(e));
    }

    // ── G18 / G20 / G21 / G22 / G23 / G24 / G25 ─────────────────────────────

    @Test
    void discardTopOrAttachIfTypedEnergy_deckEmpty_noOp() {
        GameState state = fullState();
        AttackContext ctx = fullCtx(state);
        // deck is empty
        Primitives.discardTopOrAttachIfTypedEnergy(ctx, EnergyType.BASIC_FIRE);
        assertTrue(ctx.getAttacker().getAttachedEnergies().isEmpty());
    }

    @Test
    void discardTopOrAttachIfTypedEnergy_topIsMatching_attached() {
        GameState state = fullState();
        AttackContext ctx = fullCtx(state);
        EnergyCard fire = typedEnergy("Fire Energy", EnergyType.BASIC_FIRE);
        state.getPlayer1().getDeck().add(fire);

        Primitives.discardTopOrAttachIfTypedEnergy(ctx, EnergyType.BASIC_FIRE);

        assertTrue(ctx.getAttacker().getAttachedEnergies().contains(fire));
        assertTrue(state.getPlayer1().getDeck().isEmpty());
    }

    @Test
    void discardTopOrAttachIfTypedEnergy_topNotMatching_discarded() {
        GameState state = fullState();
        AttackContext ctx = fullCtx(state);
        PokemonCard notEnergy = new PokemonCard(); notEnergy.setId("p1"); notEnergy.setName("p1");
        state.getPlayer1().getDeck().add(notEnergy);

        Primitives.discardTopOrAttachIfTypedEnergy(ctx, EnergyType.BASIC_FIRE);

        assertTrue(ctx.getAttacker().getAttachedEnergies().isEmpty());
        assertTrue(state.getPlayer1().getDiscardPile().contains(notEnergy));
    }

    @Test
    void searchDeckForTypedEnergyAndAttachToBenched_idxOutOfBounds_noOp() {
        GameState state = fullState();
        AttackContext ctx = fullCtx(state);
        EnergyCard fire = typedEnergy("Fire Energy", EnergyType.BASIC_FIRE);
        state.getPlayer1().getDeck().add(fire);

        Primitives.searchDeckForTypedEnergyAndAttachToBenched(ctx, EnergyType.BASIC_FIRE, 5); // no bench
        assertTrue(state.getPlayer1().getDeck().contains(fire));
    }

    @Test
    void searchDeckForTypedEnergyAndAttachToBenched_found_attachedAndShuffled() {
        GameState state = fullState();
        AttackContext ctx = fullCtx(state);
        EnergyCard fire = typedEnergy("Fire Energy", EnergyType.BASIC_FIRE);
        state.getPlayer1().getDeck().add(fire);
        PokemonInPlay b = benchPokemon("Bench");
        state.getPlayer1().getBench().add(b);

        Primitives.searchDeckForTypedEnergyAndAttachToBenched(ctx, EnergyType.BASIC_FIRE, 0);

        assertTrue(b.getAttachedEnergies().contains(fire));
        assertFalse(state.getPlayer1().getDeck().contains(fire));
    }

    @Test
    void moveTypedEnergyFromSelfToBenched_nullIdx_noOp() {
        GameState state = fullState();
        AttackContext ctx = fullCtx(state);
        EnergyCard fire = typedEnergy("Fire Energy", EnergyType.BASIC_FIRE);
        ctx.getAttacker().getAttachedEnergies().add(fire);

        Primitives.moveTypedEnergyFromSelfToBenched(ctx, EnergyType.BASIC_FIRE);

        assertTrue(ctx.getAttacker().getAttachedEnergies().contains(fire));
    }

    @Test
    void moveTypedEnergyFromSelfToBenched_foundEnergy_moved() {
        GameState state = fullState();
        AttackContext ctx = fullCtx(state);
        EnergyCard fire = typedEnergy("Fire Energy", EnergyType.BASIC_FIRE);
        ctx.getAttacker().getAttachedEnergies().add(fire);
        PokemonInPlay b = benchPokemon("Bench");
        state.getPlayer1().getBench().add(b);
        ctx.setAttackTargetBenchIndex(0);

        Primitives.moveTypedEnergyFromSelfToBenched(ctx, EnergyType.BASIC_FIRE);

        assertFalse(ctx.getAttacker().getAttachedEnergies().contains(fire));
        assertTrue(b.getAttachedEnergies().contains(fire));
    }

    @Test
    void reduceDamageByDefenderColorlessRetreatCost_twoColorless_reducesBy2x() {
        GameState state = fullState();
        AttackContext ctx = fullCtx(state);
        PokemonCard defCard = (PokemonCard) ctx.getDefender().getCard();
        defCard.setRetreatCost(new ArrayList<>(List.of("Colorless", "Colorless")));

        Primitives.reduceDamageByDefenderColorlessRetreatCost(ctx, 10);

        assertEquals(-20, ctx.getBonusDamage()); // -10 * 2
    }

    @Test
    void damageTwoOpponentTargets_activeAndBench() {
        GameState state = fullState();
        AttackContext ctx = fullCtx(state);
        PokemonInPlay b = benchPokemon("Bench");
        state.getPlayer2().getBench().add(b);
        ctx.setAttackTargetBenchIndex(-1); // -1 = active
        ctx.setAttackSecondTargetBenchIndex(0); // bench slot 0

        Primitives.damageTwoOpponentTargets(ctx, 20);

        assertEquals(2, ctx.getDefender().getDamageCounters());
        assertEquals(2, b.getDamageCounters());
    }

    @Test
    void putDamageCountersOnAllOpponentPokemon_activeAndBench() {
        GameState state = fullState();
        AttackContext ctx = fullCtx(state);
        PokemonInPlay b = benchPokemon("Bench");
        state.getPlayer2().getBench().add(b);

        Primitives.putDamageCountersOnAllOpponentPokemon(ctx, 2);

        assertEquals(2, ctx.getDefender().getDamageCounters());
        assertEquals(2, b.getDamageCounters());
    }

    @Test
    void putDamageCountersOnAllOpponentPokemon_nullActive_onlyBench() {
        GameState state = fullState();
        AttackContext ctx = fullCtx(state);
        state.getPlayer2().setActivePokemon(null);
        PokemonInPlay b = benchPokemon("Bench");
        state.getPlayer2().getBench().add(b);

        Primitives.putDamageCountersOnAllOpponentPokemon(ctx, 2);
        assertEquals(2, b.getDamageCounters());
    }

    @Test
    void setBothActivesToTenHpRemaining_bothOver10_reducedToTen() {
        GameState state = fullState();
        AttackContext ctx = fullCtx(state);
        // both actives have 100 HP and 0 damage counters → remaining HP = 100

        Primitives.setBothActivesToTenHpRemaining(ctx);

        // After: both should have (100-10)/10 = 9 counters
        assertEquals(9, state.getPlayer1().getActivePokemon().getDamageCounters());
        assertEquals(9, state.getPlayer2().getActivePokemon().getDamageCounters());
    }

    @Test
    void bonusDamageIfAnySupporterPlayedThisTurn_null_noBonus() {
        GameState state = fullState();
        AttackContext ctx = fullCtx(state);
        Primitives.bonusDamageIfAnySupporterPlayedThisTurn(ctx, 20);
        assertEquals(0, ctx.getBonusDamage());
    }

    @Test
    void bonusDamageIfAnySupporterPlayedThisTurn_anyValue_addBonus() {
        GameState state = fullState();
        AttackContext ctx = fullCtx(state);
        state.getPlayer1().setLastSupporterPlayedThisTurn("Shauna");

        Primitives.bonusDamageIfAnySupporterPlayedThisTurn(ctx, 20);
        assertEquals(20, ctx.getBonusDamage());
    }

    @Test
    void discardUpToNBasicWaterFromHandAndOverrideDamage_foundWater_discardedAndOverride() {
        GameState state = fullState();
        AttackContext ctx = fullCtx(state);
        EnergyCard water1 = typedEnergy("Water Energy 1", EnergyType.BASIC_WATER);
        EnergyCard water2 = typedEnergy("Water Energy 2", EnergyType.BASIC_WATER);
        state.getPlayer1().getHand().addAll(List.of(water1, water2));

        Primitives.discardUpToNBasicWaterFromHandAndOverrideDamage(ctx, 2, 50);

        assertTrue(state.getPlayer1().getHand().isEmpty());
        assertEquals(100, ctx.getBaseDamageOverride()); // 2 × 50
    }

    @Test
    void discardUpToNBasicWaterFromHandAndOverrideDamage_noneFound_overrideZero() {
        GameState state = fullState();
        AttackContext ctx = fullCtx(state);
        // hand has no water energy

        Primitives.discardUpToNBasicWaterFromHandAndOverrideDamage(ctx, 2, 50);

        assertEquals(0, ctx.getBaseDamageOverride());
    }

    @Test
    void discard5FromDeckAndDamage80PerRetreatCost4Pokemon_hasFourRetreat_countedCorrectly() {
        GameState state = fullState();
        AttackContext ctx = fullCtx(state);
        PokemonCard fatPoke = new PokemonCard(); fatPoke.setId("fat1"); fatPoke.setName("Fat");
        fatPoke.setStage(CardStage.BASIC);
        fatPoke.setRetreatCost(new ArrayList<>(List.of("C", "C", "C", "C"))); // 4 retreat
        PokemonCard thinPoke = new PokemonCard(); thinPoke.setId("thin1"); thinPoke.setName("Thin");
        thinPoke.setStage(CardStage.BASIC);
        thinPoke.setRetreatCost(new ArrayList<>(List.of("C"))); // 1 retreat
        state.getPlayer1().getDeck().addAll(List.of(fatPoke, thinPoke));

        Primitives.discard5FromDeckAndDamage80PerRetreatCost4Pokemon(ctx);

        assertEquals(80, ctx.getBaseDamageOverride()); // only 1 Pokémon with 4 retreat
    }

    @Test
    void sleepBothActives_bothGetAsleep() {
        GameState state = fullState();
        AttackContext ctx = fullCtx(state);
        Primitives.sleepBothActives(ctx);
        assertEquals(ExclusiveStatusCondition.ASLEEP,
                ctx.getDefender().getStatusConditions().getExclusiveCondition());
        assertEquals(ExclusiveStatusCondition.ASLEEP,
                ctx.getAttacker().getStatusConditions().getExclusiveCondition());
    }

    @Test
    void bonusDamagePerOpponentBenchedCount_benchSizeTimes() {
        GameState state = fullState();
        AttackContext ctx = fullCtx(state);
        state.getPlayer2().getBench().add(benchPokemon("B1"));
        state.getPlayer2().getBench().add(benchPokemon("B2"));

        Primitives.bonusDamagePerOpponentBenchedCount(ctx, 10);
        assertEquals(20, ctx.getBonusDamage());
    }

    @Test
    void damageBenchTargetIfHasCounters_noCounters_noOp() {
        GameState state = fullState();
        AttackContext ctx = fullCtx(state);
        PokemonInPlay b = benchPokemon("Bench");
        state.getPlayer2().getBench().add(b);
        ctx.setAttackTargetBenchIndex(0);
        // no damage counters on bench pokémon

        Primitives.damageBenchTargetIfHasCounters(ctx, 20);

        assertEquals(0, b.getDamageCounters());
    }

    @Test
    void damageBenchTargetIfHasCounters_hasCounters_damageDone() {
        GameState state = fullState();
        AttackContext ctx = fullCtx(state);
        PokemonInPlay b = benchPokemon("Bench");
        b.setDamageCounters(1); // has counters
        state.getPlayer2().getBench().add(b);
        ctx.setAttackTargetBenchIndex(0);

        Primitives.damageBenchTargetIfHasCounters(ctx, 20);

        assertEquals(3, b.getDamageCounters()); // 1 + 20/10 = 3
    }

    @Test
    void damageBenchTargetIfHasCounters_nullIdx_noOp() {
        GameState state = fullState();
        AttackContext ctx = fullCtx(state);
        // attackTargetBenchIndex is null

        Primitives.damageBenchTargetIfHasCounters(ctx, 20); // should not throw
    }

    // ── EffectRegistry-based: isStatusBlocked branches ──────────────────────

    /**
     * When effectRegistry is non-null but no passive in the defender's side blocks the status,
     * the status MUST still apply.
     */
    @Test
    void poison_withRegistryButNoBlockingPassive_appliesPoisoned() {
        GameState state = fullState();
        AttackContext ctx = fullCtx(state);
        // Use a real (non-null) registry that has no passive for any of the defender's Pokémon
        ar.edu.utn.frc.tup.piii.engine.effects.registry.EffectRegistry registry =
                new ar.edu.utn.frc.tup.piii.engine.effects.registry.EffectRegistry();
        ctx.setEffectRegistry(registry);

        Primitives.poison(ctx);

        assertTrue(ctx.getDefender().getStatusConditions().hasAnyCondition(),
                "Poison must apply when registry has no blocking passive");
    }

    @Test
    void confuse_withRegistryButNoBlockingPassive_appliesConfused() {
        GameState state = fullState();
        AttackContext ctx = fullCtx(state);
        ar.edu.utn.frc.tup.piii.engine.effects.registry.EffectRegistry registry =
                new ar.edu.utn.frc.tup.piii.engine.effects.registry.EffectRegistry();
        ctx.setEffectRegistry(registry);

        Primitives.confuse(ctx);

        assertEquals(ExclusiveStatusCondition.CONFUSED,
                ctx.getDefender().getStatusConditions().getExclusiveCondition());
    }

    @Test
    void paralyze_withRegistryButNoBlockingPassive_appliesParalyzed() {
        GameState state = fullState();
        AttackContext ctx = fullCtx(state);
        ar.edu.utn.frc.tup.piii.engine.effects.registry.EffectRegistry registry =
                new ar.edu.utn.frc.tup.piii.engine.effects.registry.EffectRegistry();
        ctx.setEffectRegistry(registry);

        Primitives.paralyze(ctx);

        assertEquals(ExclusiveStatusCondition.PARALYZED,
                ctx.getDefender().getStatusConditions().getExclusiveCondition());
    }

    @Test
    void sleep_withRegistryButNoBlockingPassive_appliesAsleep() {
        GameState state = fullState();
        AttackContext ctx = fullCtx(state);
        ar.edu.utn.frc.tup.piii.engine.effects.registry.EffectRegistry registry =
                new ar.edu.utn.frc.tup.piii.engine.effects.registry.EffectRegistry();
        ctx.setEffectRegistry(registry);

        Primitives.sleep(ctx);

        assertEquals(ExclusiveStatusCondition.ASLEEP,
                ctx.getDefender().getStatusConditions().getExclusiveCondition());
    }

    @Test
    void burn_withRegistryButNoBlockingPassive_appliesBurned() {
        GameState state = fullState();
        AttackContext ctx = fullCtx(state);
        ar.edu.utn.frc.tup.piii.engine.effects.registry.EffectRegistry registry =
                new ar.edu.utn.frc.tup.piii.engine.effects.registry.EffectRegistry();
        ctx.setEffectRegistry(registry);

        Primitives.burn(ctx);

        assertTrue(ctx.getDefender().getStatusConditions().hasAnyCondition(),
                "Burn must apply when registry has no blocking passive");
    }

    /**
     * When effectRegistry is non-null AND a passive blocks status for any of the defender's
     * Pokémon, the status must NOT apply.
     */
    @Test
    void poison_withRegistryBlockingPassive_doesNotApply() {
        GameState state = fullState();
        AttackContext ctx = fullCtx(state);
        // Defender's active card id is "p2-active"
        String defCardId = ctx.getDefender().getCard().getId(); // "p2-active"
        ar.edu.utn.frc.tup.piii.engine.effects.registry.EffectRegistry registry =
                new ar.edu.utn.frc.tup.piii.engine.effects.registry.EffectRegistry();
        // Register a passive that blocks special conditions for the holder itself
        registry.registerPassive(defCardId, new ar.edu.utn.frc.tup.piii.engine.effects.PassiveEffect() {
            @Override
            public boolean preventsSpecialConditionsFor(
                    ar.edu.utn.frc.tup.piii.engine.state.PokemonInPlay holder,
                    ar.edu.utn.frc.tup.piii.engine.state.PokemonInPlay target,
                    GameState gs) {
                return true; // always block
            }
        });
        ctx.setEffectRegistry(registry);

        Primitives.poison(ctx);

        assertFalse(ctx.getDefender().getStatusConditions().hasAnyCondition(),
                "Poison must NOT apply when a passive blocks special conditions");
    }

    @Test
    void confuse_withRegistryBlockingPassive_doesNotApply() {
        GameState state = fullState();
        AttackContext ctx = fullCtx(state);
        String defCardId = ctx.getDefender().getCard().getId();
        ar.edu.utn.frc.tup.piii.engine.effects.registry.EffectRegistry registry =
                new ar.edu.utn.frc.tup.piii.engine.effects.registry.EffectRegistry();
        registry.registerPassive(defCardId, new ar.edu.utn.frc.tup.piii.engine.effects.PassiveEffect() {
            @Override
            public boolean preventsSpecialConditionsFor(
                    ar.edu.utn.frc.tup.piii.engine.state.PokemonInPlay holder,
                    ar.edu.utn.frc.tup.piii.engine.state.PokemonInPlay target,
                    GameState gs) {
                return true;
            }
        });
        ctx.setEffectRegistry(registry);

        Primitives.confuse(ctx);

        assertNull(ctx.getDefender().getStatusConditions().getExclusiveCondition(),
                "Confuse must NOT apply when a passive blocks special conditions");
    }

    @Test
    void paralyze_withRegistryBlockingPassive_doesNotApply() {
        GameState state = fullState();
        AttackContext ctx = fullCtx(state);
        String defCardId = ctx.getDefender().getCard().getId();
        ar.edu.utn.frc.tup.piii.engine.effects.registry.EffectRegistry registry =
                new ar.edu.utn.frc.tup.piii.engine.effects.registry.EffectRegistry();
        registry.registerPassive(defCardId, new ar.edu.utn.frc.tup.piii.engine.effects.PassiveEffect() {
            @Override
            public boolean preventsSpecialConditionsFor(
                    ar.edu.utn.frc.tup.piii.engine.state.PokemonInPlay holder,
                    ar.edu.utn.frc.tup.piii.engine.state.PokemonInPlay target,
                    GameState gs) {
                return true;
            }
        });
        ctx.setEffectRegistry(registry);

        Primitives.paralyze(ctx);

        assertNull(ctx.getDefender().getStatusConditions().getExclusiveCondition());
    }

    @Test
    void sleep_withRegistryBlockingPassive_doesNotApply() {
        GameState state = fullState();
        AttackContext ctx = fullCtx(state);
        String defCardId = ctx.getDefender().getCard().getId();
        ar.edu.utn.frc.tup.piii.engine.effects.registry.EffectRegistry registry =
                new ar.edu.utn.frc.tup.piii.engine.effects.registry.EffectRegistry();
        registry.registerPassive(defCardId, new ar.edu.utn.frc.tup.piii.engine.effects.PassiveEffect() {
            @Override
            public boolean preventsSpecialConditionsFor(
                    ar.edu.utn.frc.tup.piii.engine.state.PokemonInPlay holder,
                    ar.edu.utn.frc.tup.piii.engine.state.PokemonInPlay target,
                    GameState gs) {
                return true;
            }
        });
        ctx.setEffectRegistry(registry);

        Primitives.sleep(ctx);

        assertNull(ctx.getDefender().getStatusConditions().getExclusiveCondition());
    }

    @Test
    void burn_withRegistryBlockingPassive_doesNotApply() {
        GameState state = fullState();
        AttackContext ctx = fullCtx(state);
        String defCardId = ctx.getDefender().getCard().getId();
        ar.edu.utn.frc.tup.piii.engine.effects.registry.EffectRegistry registry =
                new ar.edu.utn.frc.tup.piii.engine.effects.registry.EffectRegistry();
        registry.registerPassive(defCardId, new ar.edu.utn.frc.tup.piii.engine.effects.PassiveEffect() {
            @Override
            public boolean preventsSpecialConditionsFor(
                    ar.edu.utn.frc.tup.piii.engine.state.PokemonInPlay holder,
                    ar.edu.utn.frc.tup.piii.engine.state.PokemonInPlay target,
                    GameState gs) {
                return true;
            }
        });
        ctx.setEffectRegistry(registry);

        Primitives.burn(ctx);

        assertFalse(ctx.getDefender().getStatusConditions().hasAnyCondition(),
                "Burn must NOT apply when a passive blocks special conditions");
    }

    /**
     * Passive registered on a bench Pokémon (not the active) of the defending player —
     * the stream must still detect it.
     */
    @Test
    void poison_withBenchPassiveBlockingStatus_doesNotApply() {
        GameState state = fullState();
        AttackContext ctx = fullCtx(state);
        PokemonInPlay benchDefender = benchPokemon("BenchBlocker");
        state.getPlayer2().getBench().add(benchDefender);
        String benchCardId = benchDefender.getCard().getId(); // "BenchBlocker"

        ar.edu.utn.frc.tup.piii.engine.effects.registry.EffectRegistry registry =
                new ar.edu.utn.frc.tup.piii.engine.effects.registry.EffectRegistry();
        registry.registerPassive(benchCardId, new ar.edu.utn.frc.tup.piii.engine.effects.PassiveEffect() {
            @Override
            public boolean preventsSpecialConditionsFor(
                    ar.edu.utn.frc.tup.piii.engine.state.PokemonInPlay holder,
                    ar.edu.utn.frc.tup.piii.engine.state.PokemonInPlay target,
                    GameState gs) {
                return true;
            }
        });
        ctx.setEffectRegistry(registry);

        Primitives.poison(ctx);

        assertFalse(ctx.getDefender().getStatusConditions().hasAnyCondition(),
                "Poison must NOT apply when a bench passive blocks special conditions");
    }

    /**
     * Passive card has null id — the stream filter guards against NPE and the status still
     * applies (no blocking passive).
     */
    @Test
    void poison_withNullCardIdInDefenderSide_stillApplies() {
        GameState state = fullState();
        AttackContext ctx = fullCtx(state);
        // Bench pokémon with no card id
        PokemonInPlay noIdPip = new PokemonInPlay();
        PokemonCard noIdCard = new PokemonCard();
        noIdCard.setId(null);
        noIdCard.setName("NoId");
        noIdCard.setHp(60);
        noIdPip.setCard(noIdCard);
        noIdPip.setAttachedEnergies(new ArrayList<>());
        noIdPip.setAttachedTools(new ArrayList<>());
        state.getPlayer2().getBench().add(noIdPip);

        ar.edu.utn.frc.tup.piii.engine.effects.registry.EffectRegistry registry =
                new ar.edu.utn.frc.tup.piii.engine.effects.registry.EffectRegistry();
        ctx.setEffectRegistry(registry);

        Primitives.poison(ctx);

        assertTrue(ctx.getDefender().getStatusConditions().hasAnyCondition(),
                "Null-id bench Pokémon must not block status");
    }

    // ── overrideBaseDamage ───────────────────────────────────────────────────

    @Test
    void overrideBaseDamage_setsBaseDamageOverride() {
        GameState state = fullState();
        AttackContext ctx = fullCtx(state);
        Primitives.overrideBaseDamage(ctx, 80);
        assertEquals(80, ctx.getBaseDamageOverride());
    }

    // ── preventAllDamageOnSelfNextTurn ───────────────────────────────────────

    @Test
    void preventAllDamageOnSelfNextTurn_setsFlag() {
        GameState state = fullState();
        AttackContext ctx = fullCtx(state);
        Primitives.preventAllDamageOnSelfNextTurn(ctx);
        assertTrue(ctx.getAttacker().isPreventAllIncomingDamageNextTurn());
    }

    // ── searchDeckForNBasicToBench with filter ───────────────────────────────

    @Test
    void searchDeckForNBasicToBench_withTypeFilter_onlyMatchingTypesBenched() {
        GameState state = fullState();
        AttackContext ctx = fullCtx(state);
        PokemonCard fireBasic = new PokemonCard();
        fireBasic.setId("fbasic"); fireBasic.setName("Flareon"); fireBasic.setStage(CardStage.BASIC);
        fireBasic.setTypes(List.of("Fire"));
        PokemonCard waterBasic = new PokemonCard();
        waterBasic.setId("wbasic"); waterBasic.setName("Vaporeon"); waterBasic.setStage(CardStage.BASIC);
        waterBasic.setTypes(List.of("Water"));
        state.getPlayer1().getDeck().addAll(List.of(fireBasic, waterBasic));

        Primitives.searchDeckForNBasicToBench(ctx, EnergyType.BASIC_FIRE, 1);

        assertEquals(1, state.getPlayer1().getBench().size());
        assertEquals("Flareon", state.getPlayer1().getBench().get(0).getCard().getName());
    }

    // ── millNCards ───────────────────────────────────────────────────────────

    @Test
    void millNCards_deckLargerThanN_millsExactlyN() {
        GameState state = fullState();
        AttackContext ctx = fullCtx(state);
        for (int i = 0; i < 5; i++) {
            PokemonCard c = new PokemonCard(); c.setId("c" + i); c.setName("c" + i);
            state.getPlayer2().getDeck().add(c);
        }
        Primitives.millNCards(ctx, 3);
        assertEquals(2, state.getPlayer2().getDeck().size());
        assertEquals(3, state.getPlayer2().getDiscardPile().size());
    }

    @Test
    void millNCards_deckSmallerThanN_millsAll() {
        GameState state = fullState();
        AttackContext ctx = fullCtx(state);
        PokemonCard c = new PokemonCard(); c.setId("c1"); c.setName("c1");
        state.getPlayer2().getDeck().add(c);

        Primitives.millNCards(ctx, 5);
        assertTrue(state.getPlayer2().getDeck().isEmpty());
        assertEquals(1, state.getPlayer2().getDiscardPile().size());
    }

    // ── selfAttackBoostNextTurn ───────────────────────────────────────────────

    @Test
    void selfAttackBoostNextTurn_setsBoostOnAttacker() {
        GameState state = fullState();
        AttackContext ctx = fullCtx(state);
        Primitives.selfAttackBoostNextTurn(ctx, 30);
        assertEquals(30, ctx.getAttacker().getNextTurnAttackBoost());
    }

    @Test
    void selfAttackBoostNextTurn_accumulatesMultipleCalls() {
        GameState state = fullState();
        AttackContext ctx = fullCtx(state);
        Primitives.selfAttackBoostNextTurn(ctx, 20);
        Primitives.selfAttackBoostNextTurn(ctx, 10);
        assertEquals(30, ctx.getAttacker().getNextTurnAttackBoost());
    }

    // ── G27-P-1: byeByeFlight ────────────────────────────────────────────────

    @Test
    void byeByeFlight_noOpponentBench_doesNothing() {
        GameState state = fullState();
        AttackContext ctx = fullCtx(state);
        // No bench on opponent
        Primitives.byeByeFlight(ctx);
        assertNotNull(state.getPlayer2().getActivePokemon()); // active unchanged
    }

    @Test
    void byeByeFlight_nullBenchIndex_throwsRuleViolation() {
        GameState state = fullState();
        AttackContext ctx = fullCtx(state);
        state.getPlayer2().getBench().add(benchPokemon("BenchP2"));
        // attackTargetBenchIndex is null
        assertThrows(ar.edu.utn.frc.tup.piii.exceptions.RuleViolationException.class,
                () -> Primitives.byeByeFlight(ctx));
    }

    @Test
    void byeByeFlight_validTarget_shufflesTargetAndSelf() {
        GameState state = fullState();
        AttackContext ctx = fullCtx(state);
        state.getPlayer2().getBench().add(benchPokemon("BenchP2"));
        state.getPlayer1().getBench().add(benchPokemon("BenchP1"));
        ctx.setAttackTargetBenchIndex(0);

        Primitives.byeByeFlight(ctx);

        assertTrue(state.getPlayer2().getBench().isEmpty(), "opponent bench target removed");
        assertFalse(state.getPlayer1().getDeck().isEmpty(), "attacker's card should be in deck");
    }

    // ── G27-P-2: discardSelectedOwnToolsBonus ───────────────────────────────

    @Test
    void discardSelectedOwnToolsBonus_noMatchingTool_noBonus() {
        GameState state = fullState();
        AttackContext ctx = fullCtx(state);
        ctx.setSelectedCardIds(List.of("nonexistent-tool"));

        Primitives.discardSelectedOwnToolsBonus(ctx, 20);

        assertEquals(0, ctx.getBonusDamage());
    }

    // ── G27-P-3: defenderAttackFailFlipsNextTurn ─────────────────────────────

    @Test
    void defenderAttackFailFlipsNextTurn_setsFlag() {
        GameState state = fullState();
        AttackContext ctx = fullCtx(state);

        Primitives.defenderAttackFailFlipsNextTurn(ctx, 2);

        assertEquals(2, ctx.getDefender().getAttackFailCoinFlipsNextTurn());
    }

    // ── G28: reflectiveBarrierNextTurn ───────────────────────────────────────

    @Test
    void reflectiveBarrierNextTurn_setsUntilTurn() {
        GameState state = fullState();
        state.setTurn(5);
        AttackContext ctx = fullCtx(state);

        Primitives.reflectiveBarrierNextTurn(ctx);

        assertEquals(6, ctx.getAttacker().getReflectiveBarrierUntilTurn());
    }

    // ── G28: genomeHackingModify / genomeHackingAfter ──────────────────────

    @Test
    void genomeHackingModify_nullSelectedIds_throwsRuleViolation() {
        GameState state = fullState();
        AttackContext ctx = fullCtx(state);
        ctx.setSelectedCardIds(null);

        assertThrows(ar.edu.utn.frc.tup.piii.exceptions.RuleViolationException.class,
                () -> Primitives.genomeHackingModify(ctx));
    }

    @Test
    void genomeHackingModify_copiesGenomeHacking_throwsRuleViolation() {
        GameState state = fullState();
        AttackContext ctx = fullCtx(state);
        ctx.setSelectedCardIds(List.of("Genome Hacking"));

        assertThrows(ar.edu.utn.frc.tup.piii.exceptions.RuleViolationException.class,
                () -> Primitives.genomeHackingModify(ctx));
    }

    @Test
    void genomeHackingModify_validAttack_overridesBaseDamage() {
        GameState state = fullState();
        AttackContext ctx = fullCtx(state);
        // defender has Tackle attack (from fullPlayer helper)
        ctx.setSelectedCardIds(List.of("Tackle"));

        Primitives.genomeHackingModify(ctx);

        assertEquals(10, ctx.getBaseDamageOverride());
    }

    @Test
    void genomeHackingAfter_invalidAttackName_throwsRuleViolation() {
        GameState state = fullState();
        AttackContext ctx = fullCtx(state);
        ctx.setSelectedCardIds(List.of("NonExistentAttack"));

        assertThrows(ar.edu.utn.frc.tup.piii.exceptions.RuleViolationException.class,
                () -> Primitives.genomeHackingAfter(ctx));
    }

    // ── retrieveNItemsByNameFragmentFromDiscard ────────────────────────────────

    @Test
    void retrieveNItemsByNameFragmentFromDiscard_matchingItem_movedToHand() {
        GameState state = fullState();
        AttackContext ctx = fullCtx(state);
        TrainerCard potion = new TrainerCard();
        potion.setId("potion-1");
        potion.setName("Potion");
        potion.setSupertype("Trainer");
        potion.setTrainerType(TrainerType.ITEM);
        state.getPlayer1().getDiscardPile().add(potion);

        Primitives.retrieveNItemsByNameFragmentFromDiscard(ctx, "potion", 1);

        assertTrue(state.getPlayer1().getHand().contains(potion));
        assertFalse(state.getPlayer1().getDiscardPile().contains(potion));
    }

    @Test
    void retrieveNItemsByNameFragmentFromDiscard_noMatch_handUnchanged() {
        GameState state = fullState();
        AttackContext ctx = fullCtx(state);
        TrainerCard potion = new TrainerCard();
        potion.setId("potion-1");
        potion.setName("Potion");
        potion.setSupertype("Trainer");
        potion.setTrainerType(TrainerType.ITEM);
        state.getPlayer1().getDiscardPile().add(potion);

        Primitives.retrieveNItemsByNameFragmentFromDiscard(ctx, "revive", 1);

        assertTrue(state.getPlayer1().getHand().isEmpty());
        assertTrue(state.getPlayer1().getDiscardPile().contains(potion));
    }

    @Test
    void isType_energySubtypeMatch_returnsTrue() {
        EnergyCard card = new EnergyCard();
        card.setName("Special Fire Energy");
        card.setSupertype("Energy");
        card.setSubtypes(List.of("Fire"));

        assertTrue(Primitives.isType(card, "Fire"));
    }

    @Test
    void searchDeckForBasicEnergyAndAttachToAny_noEnergy_noOp() {
        GameState state = fullState();
        AttackContext ctx = fullCtx(state);
        PokemonCard nonEnergy = new PokemonCard();
        nonEnergy.setId("non-energy");
        state.getPlayer1().getDeck().add(nonEnergy);

        Primitives.searchDeckForBasicEnergyAndAttachToAny(ctx);

        assertTrue(ctx.getAttacker().getAttachedEnergies().isEmpty());
        assertEquals(1, state.getPlayer1().getDeck().size());
    }

    @Test
    void attachTypedEnergyFromDiscardToBenched_noMatchingEnergy_noOp() {
        GameState state = fullState();
        AttackContext ctx = fullCtx(state);
        PokemonInPlay bench = benchPokemon("bench");
        state.getPlayer1().getBench().add(bench);
        state.getPlayer1().getDiscardPile().add(typedEnergy("fire", EnergyType.BASIC_FIRE));
        ctx.setAttackTargetBenchIndex(0);

        Primitives.attachTypedEnergyFromDiscardToBenched(ctx, EnergyType.BASIC_WATER);

        assertTrue(bench.getAttachedEnergies().isEmpty());
    }

    @Test
    void searchDeckForTypedEnergyAndAttachToBenched_noMatchingEnergy_noOp() {
        GameState state = fullState();
        AttackContext ctx = fullCtx(state);
        PokemonInPlay bench = benchPokemon("bench");
        state.getPlayer1().getBench().add(bench);
        state.getPlayer1().getDeck().add(typedEnergy("fire", EnergyType.BASIC_FIRE));

        Primitives.searchDeckForTypedEnergyAndAttachToBenched(ctx, EnergyType.BASIC_WATER, 0);

        assertTrue(bench.getAttachedEnergies().isEmpty());
        assertEquals(1, state.getPlayer1().getDeck().size());
    }

    @Test
    void moveTypedEnergyFromSelfToBenched_noMatchingEnergy_noOp() {
        GameState state = fullState();
        AttackContext ctx = fullCtx(state);
        PokemonInPlay bench = benchPokemon("bench");
        state.getPlayer1().getBench().add(bench);
        ctx.getAttacker().getAttachedEnergies().add(typedEnergy("fire", EnergyType.BASIC_FIRE));
        ctx.setAttackTargetBenchIndex(0);

        Primitives.moveTypedEnergyFromSelfToBenched(ctx, EnergyType.BASIC_WATER);

        assertTrue(bench.getAttachedEnergies().isEmpty());
        assertEquals(1, ctx.getAttacker().getAttachedEnergies().size());
    }

    @Test
    void damageTwoOpponentTargets_invalidIndex_isIgnored() {
        GameState state = fullState();
        AttackContext ctx = fullCtx(state);
        ctx.setAttackTargetBenchIndex(99);

        Primitives.damageTwoOpponentTargets(ctx, 20);

        assertEquals(0, state.getPlayer2().getActivePokemon().getDamageCounters());
    }

    @Test
    void discardSelectedOwnEnergiesTimesDamage_unknownEnergyId_setsZeroDamage() {
        GameState state = fullState();
        AttackContext ctx = fullCtx(state);
        ctx.setSelectedCardIds(List.of("missing-energy"));

        Primitives.discardSelectedOwnEnergiesTimesDamage(ctx, 50);

        assertEquals(0, ctx.getBaseDamageOverride());
    }

    @Test
    void moveOpponentSpecialEnergiesBySelectedPairs_invalidPair_throws() {
        GameState state = fullState();
        AttackContext ctx = fullCtx(state);
        ctx.setSelectedCardIds(List.of("invalid"));

        assertThrows(RuleViolationException.class,
                () -> Primitives.moveOpponentSpecialEnergiesBySelectedPairs(ctx));
    }

    @Test
    void moveOpponentSpecialEnergiesBySelectedPairs_sameTarget_skipsMove() {
        GameState state = fullState();
        AttackContext ctx = fullCtx(state);
        EnergyCard special = typedEnergy("special-1", EnergyType.SPECIAL);
        state.getPlayer2().getActivePokemon().getAttachedEnergies().add(special);
        ctx.setSelectedCardIds(List.of("special-1>ACTIVE"));

        Primitives.moveOpponentSpecialEnergiesBySelectedPairs(ctx);

        assertTrue(state.getPlayer2().getActivePokemon().getAttachedEnergies().contains(special));
    }

    @Test
    void moveOpponentSpecialEnergiesBySelectedPairs_activeTokenWithoutActive_throws() {
        GameState state = fullState();
        AttackContext ctx = fullCtx(state);
        state.getPlayer2().setActivePokemon(null);
        ctx.setSelectedCardIds(List.of("special-1>ACTIVE"));

        assertThrows(RuleViolationException.class,
                () -> Primitives.moveOpponentSpecialEnergiesBySelectedPairs(ctx));
    }

    @Test
    void moveOpponentSpecialEnergiesBySelectedPairs_invalidBenchToken_throws() {
        GameState state = fullState();
        AttackContext ctx = fullCtx(state);
        EnergyCard special = typedEnergy("special-1", EnergyType.SPECIAL);
        state.getPlayer2().getActivePokemon().getAttachedEnergies().add(special);
        ctx.setSelectedCardIds(List.of("special-1>BENCH_99"));

        assertThrows(RuleViolationException.class,
                () -> Primitives.moveOpponentSpecialEnergiesBySelectedPairs(ctx));
    }

    @Test
    void moveOpponentSpecialEnergiesBySelectedPairs_unknownToken_throws() {
        GameState state = fullState();
        AttackContext ctx = fullCtx(state);
        EnergyCard special = typedEnergy("special-1", EnergyType.SPECIAL);
        state.getPlayer2().getActivePokemon().getAttachedEnergies().add(special);
        ctx.setSelectedCardIds(List.of("special-1>UNKNOWN"));

        assertThrows(RuleViolationException.class,
                () -> Primitives.moveOpponentSpecialEnergiesBySelectedPairs(ctx));
    }

    @Test
    void isTeamPlasmaCard_supportsTrainerAndEnergyAndUnknownCards() {
        TrainerCard trainer = new TrainerCard();
        trainer.setSubtypes(List.of("Team Plasma"));
        EnergyCard energy = new EnergyCard();
        energy.setSubtypes(List.of("Team Plasma"));
        ar.edu.utn.frc.tup.piii.models.Card unknown = new ar.edu.utn.frc.tup.piii.models.Card() {};

        assertTrue(Primitives.isTeamPlasmaCard(trainer));
        assertTrue(Primitives.isTeamPlasmaCard(energy));
        assertFalse(Primitives.isTeamPlasmaCard(unknown));
    }

    @Test
    void moveTypedEnergyFromSelfToBenchTarget_noMatchingEnergy_noOp() {
        GameState state = fullState();
        AttackContext ctx = fullCtx(state);
        PokemonInPlay bench = benchPokemon("bench");
        state.getPlayer1().getBench().add(bench);
        ctx.getAttacker().getAttachedEnergies().add(typedEnergy("fire", EnergyType.BASIC_FIRE));
        ctx.setAttackTargetBenchIndex(0);

        Primitives.moveTypedEnergyFromSelfToBenchTarget(ctx, "Water");

        assertTrue(bench.getAttachedEnergies().isEmpty());
    }

    @Test
    void selfRemainingHp_nonPokemonCard_returnsZero() {
        GameState state = fullState();
        AttackContext ctx = fullCtx(state);
        ctx.getAttacker().setCard(new TrainerCard());

        assertEquals(0, Primitives.selfRemainingHp(ctx));
    }
}
