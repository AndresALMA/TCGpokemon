package ar.edu.utn.frc.tup.piii.engine.effects;

import ar.edu.utn.frc.tup.piii.engine.attack.AttackContext;
import ar.edu.utn.frc.tup.piii.engine.damage.DamageCalculator;
import ar.edu.utn.frc.tup.piii.engine.effects.registry.EffectRegistry;
import ar.edu.utn.frc.tup.piii.engine.effects.registry.EffectRegistryFactory;
import ar.edu.utn.frc.tup.piii.engine.energy.EnergyCostMatcher;
import ar.edu.utn.frc.tup.piii.engine.events.GameEvent;
import ar.edu.utn.frc.tup.piii.engine.setup.CoinFlipper;
import ar.edu.utn.frc.tup.piii.engine.state.GameState;
import ar.edu.utn.frc.tup.piii.engine.state.PokemonInPlay;
import ar.edu.utn.frc.tup.piii.engine.state.StatusEffectSet;
import ar.edu.utn.frc.tup.piii.engine.status.StatusEffectManager;
import ar.edu.utn.frc.tup.piii.engine.victory.KnockoutResolver;
import ar.edu.utn.frc.tup.piii.engine.victory.VictoryConditionChecker;
import ar.edu.utn.frc.tup.piii.models.Attack;
import ar.edu.utn.frc.tup.piii.models.EnergyCard;
import ar.edu.utn.frc.tup.piii.models.PokemonCard;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Behavioral tests for G14 effects: bw10-86 Reversal Trigger, bw10-89 Silver Mirror,
 * bw10-92 G Booster.
 */
class EffectsG14Test {

    private EffectRegistry registry;
    private GameState state;
    private CoinFlipper flipper;
    private StatusEffectManager statusMgr;
    private List<GameEvent> events;

    @BeforeEach
    void setUp() {
        registry = EffectRegistryFactory.build();
        flipper = new CoinFlipper();
        statusMgr = new StatusEffectManager(flipper);
        events = new ArrayList<>();
        state = buildState();
    }

    // ── bw10-86 Reversal Trigger ─────────────────────────────────────────────

    @Test
    @DisplayName("reversalTrigger: Team Plasma Pokémon KO'd — sets SEARCH_DECK_ANY_CARD decision for loser")
    void reversalTrigger_teamPlasmaKO_issuesDeckSearch() {
        // Loser is p2 (opponent of currentPlayer p1)
        PokemonInPlay pip = pokemon("defender", "p2");
        PokemonCard card = (PokemonCard) pip.getCard();
        card.setSubtypes(List.of("Team Plasma"));
        // p2 deck has one card
        state.getPlayer2().getDeck().add(energyCard("some-card"));

        PassiveEffect effect = registry.forPassive("bw10-86")
                .orElseThrow(() -> new AssertionError("bw10-86 not registered"));
        effect.onKnockoutByOpponentAttack(pip, state);

        assertNotNull(state.getPendingDecision(), "SEARCH_DECK_ANY_CARD must be pending");
        assertEquals("SEARCH_DECK_ANY_CARD", state.getPendingDecision().getType());
        assertEquals("p2", state.getPendingDecision().getPlayerId(),
                "decision must target the loser (p2)");
        assertFalse(state.getPendingDecision().getRevealedOptions().isEmpty(),
                "revealed options must contain deck card ids");
    }

    @Test
    @DisplayName("reversalTrigger: non-Team Plasma Pokémon KO'd — no pending decision")
    void reversalTrigger_nonTeamPlasma_noDecision() {
        PokemonInPlay pip = pokemon("defender", "p2");
        // No Team Plasma subtype
        ((PokemonCard) pip.getCard()).setSubtypes(List.of("Basic"));
        state.getPlayer2().getDeck().add(energyCard("some-card"));

        PassiveEffect effect = registry.forPassive("bw10-86").orElseThrow();
        effect.onKnockoutByOpponentAttack(pip, state);

        assertNull(state.getPendingDecision(), "no decision when KO'd Pokémon is not Team Plasma");
    }

    @Test
    @DisplayName("reversalTrigger: Team Plasma KO but loser deck empty — no pending decision")
    void reversalTrigger_emptyDeck_noDecision() {
        PokemonInPlay pip = pokemon("defender", "p2");
        ((PokemonCard) pip.getCard()).setSubtypes(List.of("Team Plasma"));
        // p2 deck is empty
        state.getPlayer2().getDeck().clear();

        PassiveEffect effect = registry.forPassive("bw10-86").orElseThrow();
        effect.onKnockoutByOpponentAttack(pip, state);

        assertNull(state.getPendingDecision(), "no decision when loser deck is empty");
    }

    // ── bw10-89 Silver Mirror ────────────────────────────────────────────────

    @Test
    @DisplayName("silverMirror: non-EX holder is immune to Team Plasma attacker")
    void silverMirror_immuneFromTeamPlasmaAttacker_nonEX() {
        PokemonInPlay attackerPip = pokemon("attacker", "p1");
        ((PokemonCard) attackerPip.getCard()).setSubtypes(List.of("Team Plasma"));

        PokemonInPlay defenderPip = pokemon("defender", "p2");
        // defender is not EX
        ((PokemonCard) defenderPip.getCard()).setEx(false);

        AttackContext ctx = buildCtx(attackerPip, defenderPip);

        PassiveEffect effect = registry.forPassive("bw10-89").orElseThrow();
        assertTrue(effect.immuneToAttack(ctx),
                "non-EX holder must be immune to Team Plasma attacker");
    }

    @Test
    @DisplayName("silverMirror: EX holder is NOT immune to Team Plasma attacker")
    void silverMirror_notImmuneIfDefenderIsEX() {
        PokemonInPlay attackerPip = pokemon("attacker", "p1");
        ((PokemonCard) attackerPip.getCard()).setSubtypes(List.of("Team Plasma"));

        PokemonInPlay defenderPip = pokemon("defender", "p2");
        ((PokemonCard) defenderPip.getCard()).setEx(true);

        AttackContext ctx = buildCtx(attackerPip, defenderPip);

        PassiveEffect effect = registry.forPassive("bw10-89").orElseThrow();
        assertFalse(effect.immuneToAttack(ctx),
                "EX defender must NOT be immune even with Silver Mirror");
    }

    @Test
    @DisplayName("silverMirror: non-EX holder is NOT immune to non-Team Plasma attacker")
    void silverMirror_notImmuneIfAttackerNotTeamPlasma() {
        PokemonInPlay attackerPip = pokemon("attacker", "p1");
        // attacker is NOT Team Plasma
        ((PokemonCard) attackerPip.getCard()).setSubtypes(List.of("Basic"));

        PokemonInPlay defenderPip = pokemon("defender", "p2");
        ((PokemonCard) defenderPip.getCard()).setEx(false);

        AttackContext ctx = buildCtx(attackerPip, defenderPip);

        PassiveEffect effect = registry.forPassive("bw10-89").orElseThrow();
        assertFalse(effect.immuneToAttack(ctx),
                "non-Team Plasma attacker must not trigger Silver Mirror immunity");
    }

    // ── bw10-92 G Booster — passive (getGrantedAttacks) ──────────────────────

    @Test
    @DisplayName("gBooster: grants G Booster attack to Genesect-EX (bw10-11)")
    void gBooster_grantsAttackToGenesectEX() {
        PokemonInPlay genesect = pokemon("bw10-11", "p1");

        PassiveEffect effect = registry.forPassive("bw10-92").orElseThrow();
        List<Attack> granted = effect.getGrantedAttacks(genesect);

        assertEquals(1, granted.size(), "exactly one attack must be granted to Genesect-EX");
        assertEquals("G Booster", granted.get(0).getName(), "granted attack must be named G Booster");
        assertEquals("200", granted.get(0).getDamage(), "G Booster must have 200 damage");
    }

    @Test
    @DisplayName("gBooster: grants no attack to any other Pokémon")
    void gBooster_grantedAttack_wrongPokemon_empty() {
        PokemonInPlay other = pokemon("xy1-11", "p1");

        PassiveEffect effect = registry.forPassive("bw10-92").orElseThrow();
        List<Attack> granted = effect.getGrantedAttacks(other);

        assertTrue(granted.isEmpty(), "non-Genesect-EX Pokémon must not receive G Booster");
    }

    // ── bw10-92 G Booster — attack effect ────────────────────────────────────

    @Test
    @DisplayName("gBooster payCost: discards 2 energies from attacker")
    void gBooster_payCost_discards2Energies() {
        PokemonInPlay attackerPip = pokemon("bw10-11", "p1");
        EnergyCard e1 = energyCard("grass-1");
        EnergyCard e2 = energyCard("grass-2");
        EnergyCard e3 = energyCard("colorless-1");
        attackerPip.setAttachedEnergies(new ArrayList<>(List.of(e1, e2, e3)));
        state.getPlayer1().setActivePokemon(attackerPip);

        AttackContext ctx = buildCtxForAttack(attackerPip, pokemon("defender", "p2"), "G Booster", "200");

        AttackEffect attackEffect = registry.forAttack("bw10-92", "G Booster")
                .orElseThrow(() -> new AssertionError("G Booster attack effect not registered"));
        attackEffect.payCost(ctx);

        assertEquals(1, attackerPip.getAttachedEnergies().size(),
                "exactly 2 energies must be discarded from attacker");
        assertEquals(2, state.getPlayer1().getDiscardPile().size(),
                "2 discarded energies must appear in owner's discard pile");
    }

    @Test
    @DisplayName("gBooster modifyDamage: sets piercing flag on attack context")
    void gBooster_modifyDamage_setsPiercing() {
        PokemonInPlay attackerPip = pokemon("bw10-11", "p1");
        AttackContext ctx = buildCtxForAttack(attackerPip, pokemon("defender", "p2"), "G Booster", "200");

        AttackEffect attackEffect = registry.forAttack("bw10-92", "G Booster").orElseThrow();
        attackEffect.modifyDamage(ctx);

        assertTrue(ctx.isPiercing(), "G Booster must set the piercing flag");
    }

    @Test
    @DisplayName("gBooster applyAfterDamage: when costPaid=false, discards 2 energies as fallback")
    void gBooster_applyAfterDamage_costNotPaid_discards2() {
        PokemonInPlay attackerPip = pokemon("bw10-11", "p1");
        EnergyCard e1 = energyCard("grass-1");
        EnergyCard e2 = energyCard("grass-2");
        attackerPip.setAttachedEnergies(new ArrayList<>(List.of(e1, e2)));
        state.getPlayer1().setActivePokemon(attackerPip);

        AttackContext ctx = buildCtxForAttack(attackerPip, pokemon("defender", "p2"), "G Booster", "200");
        ctx.setCostPaid(false);

        AttackEffect attackEffect = registry.forAttack("bw10-92", "G Booster").orElseThrow();
        attackEffect.applyAfterDamage(ctx);

        assertTrue(attackerPip.getAttachedEnergies().isEmpty(),
                "applyAfterDamage fallback must discard 2 energies when costPaid=false");
        assertEquals(2, state.getPlayer1().getDiscardPile().size());
    }

    @Test
    @DisplayName("gBooster applyAfterDamage: when costPaid=true, no additional discard")
    void gBooster_applyAfterDamage_costPaid_noExtraDiscard() {
        PokemonInPlay attackerPip = pokemon("bw10-11", "p1");
        EnergyCard e1 = energyCard("grass-1");
        attackerPip.setAttachedEnergies(new ArrayList<>(List.of(e1)));
        state.getPlayer1().setActivePokemon(attackerPip);

        AttackContext ctx = buildCtxForAttack(attackerPip, pokemon("defender", "p2"), "G Booster", "200");
        ctx.setCostPaid(true);

        AttackEffect attackEffect = registry.forAttack("bw10-92", "G Booster").orElseThrow();
        attackEffect.applyAfterDamage(ctx);

        assertEquals(1, attackerPip.getAttachedEnergies().size(),
                "no extra discard when costPaid=true");
        assertTrue(state.getPlayer1().getDiscardPile().isEmpty());
    }

    // ── Helpers ──────────────────────────────────────────────────────────────

    private GameState buildState() {
        GameState s = new GameState();
        s.setGameId("g14");
        s.setTurn(1);
        s.setRngSeed(2L);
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

    private PokemonInPlay pokemon(String cardId, String ownerId) {
        PokemonCard card = new PokemonCard();
        card.setId(cardId);
        card.setName("Pokemon-" + cardId);
        card.setHp(100);
        card.setTypes(List.of("Colorless"));
        card.setSupertype("Pokémon");
        PokemonInPlay pip = new PokemonInPlay();
        pip.setCard(card);
        pip.setStatusConditions(new StatusEffectSet());
        pip.setAttachedEnergies(new ArrayList<>());
        pip.setAttachedTools(new ArrayList<>());
        return pip;
    }

    private EnergyCard energyCard(String id) {
        EnergyCard e = new EnergyCard();
        e.setId(id);
        e.setName("Energy-" + id);
        e.setSupertype("Energy");
        return e;
    }

    private AttackContext buildCtx(PokemonInPlay attacker, PokemonInPlay defender) {
        state.getPlayer1().setActivePokemon(attacker);
        state.getPlayer2().setActivePokemon(defender);
        AttackContext ctx = new AttackContext(state, "p1", 0, events::add,
                new DamageCalculator(), statusMgr, flipper,
                new EnergyCostMatcher(), new KnockoutResolver(new VictoryConditionChecker()));
        ctx.setAttacker(attacker);
        ctx.setDefender(defender);
        ctx.setAttack(new Attack("Test Attack", "50", List.of(), ""));
        return ctx;
    }

    private AttackContext buildCtxForAttack(PokemonInPlay attacker, PokemonInPlay defender,
                                             String attackName, String damage) {
        state.getPlayer1().setActivePokemon(attacker);
        state.getPlayer2().setActivePokemon(defender);
        AttackContext ctx = new AttackContext(state, "p1", 0, events::add,
                new DamageCalculator(), statusMgr, flipper,
                new EnergyCostMatcher(), new KnockoutResolver(new VictoryConditionChecker()));
        ctx.setAttacker(attacker);
        ctx.setDefender(defender);
        ctx.setAttack(new Attack(attackName, damage, List.of(), ""));
        return ctx;
    }
}
