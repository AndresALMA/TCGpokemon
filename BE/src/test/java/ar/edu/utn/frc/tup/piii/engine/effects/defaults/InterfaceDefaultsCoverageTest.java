package ar.edu.utn.frc.tup.piii.engine.effects.defaults;

import ar.edu.utn.frc.tup.piii.engine.attack.AttackContext;
import ar.edu.utn.frc.tup.piii.engine.effects.PassiveEffect;
import ar.edu.utn.frc.tup.piii.engine.effects.StadiumActionContext;
import ar.edu.utn.frc.tup.piii.engine.effects.StadiumActionStrategy;
import ar.edu.utn.frc.tup.piii.engine.enums.CardStage;
import ar.edu.utn.frc.tup.piii.engine.enums.GameStatus;
import ar.edu.utn.frc.tup.piii.engine.enums.TurnPhase;
import ar.edu.utn.frc.tup.piii.engine.state.GameState;
import ar.edu.utn.frc.tup.piii.engine.state.PokemonInPlay;
import ar.edu.utn.frc.tup.piii.models.PokemonCard;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;

import static org.junit.jupiter.api.Assertions.*;

@SuppressWarnings("checkstyle:MagicNumber")

/**
 * Covers all default methods in {@link PassiveEffect} and {@link StadiumActionStrategy}
 * using minimal anonymous implementations. No Spring context needed.
 */
class InterfaceDefaultsCoverageTest {

    // ── PassiveEffect defaults ────────────────────────────────────────────────

    @Nested
    @DisplayName("PassiveEffect default methods")
    class PassiveEffectDefaultsTests {

        /** Minimal anonymous PassiveEffect — only abstract-enough to compile. */
        private final PassiveEffect effect = new PassiveEffect() {
            // no abstract methods to override — interface has only defaults
        };

        private AttackContext minimalCtx() {
            GameState state = buildState();
            AttackContext ctx = new AttackContext(state, "p1", 0, e -> { }, null, null, null, null, null);
            ctx.setAttacker(buildPip("Pikachu"));
            ctx.setDefender(buildPip("Charmander"));
            return ctx;
        }

        private PokemonInPlay buildPip(String name) {
            PokemonCard card = new PokemonCard();
            card.setId("xy1-1");
            card.setName(name);
            card.setHp(60);
            card.setStage(CardStage.BASIC);
            PokemonInPlay pip = new PokemonInPlay();
            pip.setCard(card);
            return pip;
        }

        private GameState buildState() {
            GameState state = new GameState();
            state.setGameId("test-game");
            state.setStatus(GameStatus.ACTIVE);
            state.setTurnPhase(TurnPhase.MAIN);

            GameState.PlayerState p1 = new GameState.PlayerState();
            p1.setPlayerId("p1");
            p1.setHand(new ArrayList<>());
            p1.setDeck(new ArrayList<>());
            p1.setDiscardPile(new ArrayList<>());
            p1.setBench(new ArrayList<>());
            p1.setPrizeCards(new ArrayList<>());
            p1.setActivePokemon(buildPip("Pikachu"));

            GameState.PlayerState p2 = new GameState.PlayerState();
            p2.setPlayerId("p2");
            p2.setHand(new ArrayList<>());
            p2.setDeck(new ArrayList<>());
            p2.setDiscardPile(new ArrayList<>());
            p2.setBench(new ArrayList<>());
            p2.setPrizeCards(new ArrayList<>());
            p2.setActivePokemon(buildPip("Charmander"));

            state.setPlayer1(p1);
            state.setPlayer2(p2);
            state.setCurrentPlayerId("p1");
            return state;
        }

        private PokemonCard pokemonCard(String name) {
            PokemonCard card = new PokemonCard();
            card.setId(name.toLowerCase());
            card.setName(name);
            card.setHp(60);
            card.setStage(CardStage.BASIC);
            return card;
        }

        @Test
        @DisplayName("modifyAttackerBonus returns 0")
        void modifyAttackerBonus_returnsZero() {
            assertEquals(0, effect.modifyAttackerBonus(minimalCtx()));
        }

        @Test
        @DisplayName("modifyIncomingDamage returns damage unchanged")
        void modifyIncomingDamage_returnsDamageUnchanged() {
            assertEquals(50, effect.modifyIncomingDamage(50, minimalCtx()));
        }

        @Test
        @DisplayName("blocksOpponentItems returns false")
        void blocksOpponentItems_returnsFalse() {
            assertFalse(effect.blocksOpponentItems());
        }

        @Test
        @DisplayName("processBetweenTurns does not throw")
        void processBetweenTurns_doesNotThrow() {
            GameState state = buildState();
            PokemonInPlay pip = buildPip("Pikachu");
            assertDoesNotThrow(() -> effect.processBetweenTurns(pip, state));
        }

        @Test
        @DisplayName("onKnockoutByOpponentAttack does not throw")
        void onKnockoutByOpponentAttack_doesNotThrow() {
            GameState state = buildState();
            PokemonInPlay pip = buildPip("Pikachu");
            assertDoesNotThrow(() -> effect.onKnockoutByOpponentAttack(pip, state));
        }

        @Test
        @DisplayName("interceptFatalDamage returns false")
        void interceptFatalDamage_returnsFalse() {
            assertFalse(effect.interceptFatalDamage(buildPip("Pikachu"), minimalCtx()));
        }

        @Test
        @DisplayName("immuneToAttack returns false")
        void immuneToAttack_returnsFalse() {
            assertFalse(effect.immuneToAttack(minimalCtx()));
        }

        @Test
        @DisplayName("getGrantedAttacks returns empty list")
        void getGrantedAttacks_returnsEmptyList() {
            assertTrue(effect.getGrantedAttacks(buildPip("Pikachu")).isEmpty());
        }

        @Test
        @DisplayName("afterDamagedByAttack does not throw")
        void afterDamagedByAttack_doesNotThrow() {
            assertDoesNotThrow(() -> effect.afterDamagedByAttack(buildPip("Pikachu"), minimalCtx()));
        }

        @Test
        @DisplayName("preventsSpecialConditionsFor returns false")
        void preventsSpecialConditionsFor_returnsFalse() {
            GameState state = buildState();
            assertFalse(effect.preventsSpecialConditionsFor(buildPip("A"), buildPip("B"), state));
        }

        @Test
        @DisplayName("blocksOpponentSpecialEnergyAttach returns false")
        void blocksOpponentSpecialEnergyAttach_returnsFalse() {
            assertFalse(effect.blocksOpponentSpecialEnergyAttach());
        }

        @Test
        @DisplayName("ignoresDefenderResistance returns false")
        void ignoresDefenderResistance_returnsFalse() {
            assertFalse(effect.ignoresDefenderResistance(minimalCtx()));
        }

        @Test
        @DisplayName("suppressesAllyWeakness returns false")
        void suppressesAllyWeakness_returnsFalse() {
            GameState state = buildState();
            assertFalse(effect.suppressesAllyWeakness(buildPip("A"), buildPip("B"), state));
        }

        @Test
        @DisplayName("suppressesHolderWeakness returns false")
        void suppressesHolderWeakness_returnsFalse() {
            assertFalse(effect.suppressesHolderWeakness(minimalCtx()));
        }

        @Test
        @DisplayName("onBenchPlayed does not throw")
        void onBenchPlayed_doesNotThrow() {
            GameState state = buildState();
            PokemonInPlay pip = buildPip("Pikachu");
            assertDoesNotThrow(() -> effect.onBenchPlayed(pip, state, e -> { }));
        }

        @Test
        @DisplayName("onEvolvePlayed does not throw")
        void onEvolvePlayed_doesNotThrow() {
            GameState state = buildState();
            PokemonInPlay pip = buildPip("Pikachu");
            assertDoesNotThrow(() -> effect.onEvolvePlayed(pip, state, e -> { }));
        }

        @Test
        @DisplayName("attackCostColorlessDiscount returns 0")
        void attackCostColorlessDiscount_returnsZero() {
            GameState state = buildState();
            PokemonInPlay pip = buildPip("Pikachu");
            assertEquals(0, effect.attackCostColorlessDiscount(pip, state));
        }

        @Test
        @DisplayName("allyAttackBonus returns 0")
        void allyAttackBonus_returnsZero() {
            assertEquals(0, effect.allyAttackBonus(buildPip("A"), minimalCtx()));
        }

        @Test
        @DisplayName("maxToolsAllowed returns 1")
        void maxToolsAllowed_returnsOne() {
            assertEquals(1, effect.maxToolsAllowed());
        }

        @Test
        @DisplayName("grantsHolderFreeRetreat returns false")
        void grantsHolderFreeRetreat_returnsFalse() {
            GameState state = buildState();
            assertFalse(effect.grantsHolderFreeRetreat(buildPip("Pikachu"), state));
        }

        @Test
        @DisplayName("grantsAllyFreeRetreat returns false")
        void grantsAllyFreeRetreat_returnsFalse() {
            GameState state = buildState();
            assertFalse(effect.grantsAllyFreeRetreat(buildPip("A"), buildPip("B"), state));
        }

        @Test
        @DisplayName("blocksOpponentActiveRetreat returns false")
        void blocksOpponentActiveRetreat_returnsFalse() {
            GameState state = buildState();
            assertFalse(effect.blocksOpponentActiveRetreat(buildPip("A"), state));
        }

        @Test
        @DisplayName("opponentActiveWeaknessMultiplier returns 0")
        void opponentActiveWeaknessMultiplier_returnsZero() {
            assertEquals(0, effect.opponentActiveWeaknessMultiplier(buildPip("A"), minimalCtx()));
        }

        @Test
        @DisplayName("blocksOpponentStadiumPlay returns false")
        void blocksOpponentStadiumPlay_returnsFalse() {
            GameState state = buildState();
            assertFalse(effect.blocksOpponentStadiumPlay(buildPip("A"), state));
        }
    }

    // ── StadiumActionStrategy defaults ───────────────────────────────────────

    @Nested
    @DisplayName("StadiumActionStrategy default methods")
    class StadiumActionStrategyTests {

        /** Minimal anonymous strategy — only abstract apply() overridden. */
        private final StadiumActionStrategy strategy = new StadiumActionStrategy() {
            @Override
            public void apply(StadiumActionContext ctx) {
                // no-op for testing
            }
        };

        private GameState buildState() {
            GameState state = new GameState();
            state.setGameId("test");
            state.setStatus(GameStatus.ACTIVE);
            state.setTurnPhase(TurnPhase.MAIN);

            GameState.PlayerState p1 = new GameState.PlayerState();
            p1.setPlayerId("p1");
            p1.setHand(new ArrayList<>());
            p1.setDeck(new ArrayList<>());
            p1.setDiscardPile(new ArrayList<>());
            p1.setBench(new ArrayList<>());
            p1.setPrizeCards(new ArrayList<>());
            p1.setUsedStadiumActionThisTurn(false);

            GameState.PlayerState p2 = new GameState.PlayerState();
            p2.setPlayerId("p2");
            p2.setHand(new ArrayList<>());
            p2.setDeck(new ArrayList<>());
            p2.setDiscardPile(new ArrayList<>());
            p2.setBench(new ArrayList<>());
            p2.setPrizeCards(new ArrayList<>());

            state.setPlayer1(p1);
            state.setPlayer2(p2);
            state.setCurrentPlayerId("p1");
            return state;
        }

        @Test
        @DisplayName("canUse returns true when stadium action not yet used")
        void canUse_stadiumActionNotUsed_returnsTrue() {
            GameState state = buildState();
            GameState.PlayerState player = state.getPlayer1();
            player.setUsedStadiumActionThisTurn(false);

            assertTrue(strategy.canUse(state, player));
        }

        @Test
        @DisplayName("canUse returns false when stadium action already used")
        void canUse_stadiumActionAlreadyUsed_returnsFalse() {
            GameState state = buildState();
            GameState.PlayerState player = state.getPlayer1();
            player.setUsedStadiumActionThisTurn(true);

            assertFalse(strategy.canUse(state, player));
        }
    }

    // ── StadiumActionContext accessors ────────────────────────────────────────

    @Nested
    @DisplayName("StadiumActionContext accessors")
    class StadiumActionContextTests {

        private GameState buildState() {
            GameState state = new GameState();
            state.setGameId("ctx-test");
            state.setStatus(GameStatus.ACTIVE);
            state.setTurnPhase(TurnPhase.MAIN);

            GameState.PlayerState p1 = new GameState.PlayerState();
            p1.setPlayerId("p1");
            p1.setHand(new ArrayList<>());
            p1.setDeck(new ArrayList<>());
            p1.setDiscardPile(new ArrayList<>());
            p1.setBench(new ArrayList<>());
            p1.setPrizeCards(new ArrayList<>());

            GameState.PlayerState p2 = new GameState.PlayerState();
            p2.setPlayerId("p2");
            p2.setHand(new ArrayList<>());
            p2.setDeck(new ArrayList<>());
            p2.setDiscardPile(new ArrayList<>());
            p2.setBench(new ArrayList<>());
            p2.setPrizeCards(new ArrayList<>());

            state.setPlayer1(p1);
            state.setPlayer2(p2);
            state.setCurrentPlayerId("p1");
            return state;
        }

        @Test
        @DisplayName("currentPlayer returns player matching playerId")
        void currentPlayer_returnsMatchingPlayer() {
            GameState state = buildState();
            StadiumActionContext ctx = new StadiumActionContext(state, "p1", null, e -> { });

            assertEquals("p1", ctx.currentPlayer().getPlayerId());
        }

        @Test
        @DisplayName("opponentPlayer returns the other player")
        void opponentPlayer_returnsOtherPlayer() {
            GameState state = buildState();
            StadiumActionContext ctx = new StadiumActionContext(state, "p1", null, e -> { });

            assertEquals("p2", ctx.opponentPlayer().getPlayerId());
        }

        @Test
        @DisplayName("currentPlayer for p2 returns p2")
        void currentPlayer_forP2_returnsP2() {
            GameState state = buildState();
            StadiumActionContext ctx = new StadiumActionContext(state, "p2", "card-1", e -> { });

            assertEquals("p2", ctx.currentPlayer().getPlayerId());
            assertEquals("p1", ctx.opponentPlayer().getPlayerId());
            assertEquals("card-1", ctx.selectedCardId());
        }
    }
}
