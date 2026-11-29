package ar.edu.utn.frc.tup.piii.engine.effects.registry;

import ar.edu.utn.frc.tup.piii.engine.attack.AttackContext;
import ar.edu.utn.frc.tup.piii.engine.effects.AbilityContext;
import ar.edu.utn.frc.tup.piii.engine.effects.AttackEffect;
import ar.edu.utn.frc.tup.piii.engine.enums.CardStage;
import ar.edu.utn.frc.tup.piii.engine.setup.CoinFlipper;
import ar.edu.utn.frc.tup.piii.engine.state.GameState;
import ar.edu.utn.frc.tup.piii.engine.state.PokemonInPlay;
import ar.edu.utn.frc.tup.piii.exceptions.RuleViolationException;
import ar.edu.utn.frc.tup.piii.models.EnergyCard;
import ar.edu.utn.frc.tup.piii.models.PokemonCard;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class EffectHelpersTest {

    @Test
    void shufflePlayerDeck_nullSeed_initializesSeed() {
        GameState state = state();
        state.setRngSeed(null);
        state.getPlayer1().getDeck().add(card("a"));
        state.getPlayer1().getDeck().add(card("b"));

        EffectHelpers.shufflePlayerDeck(state.getPlayer1(), state);

        assertNotNull(state.getRngSeed());
    }

    @Test
    void isBasicEnergy_specialSubtype_returnsFalse() {
        EnergyCard energy = new EnergyCard();
        energy.setSupertype("Energy");
        energy.setSubtypes(List.of("Special"));

        assertFalse(EffectHelpers.isBasicEnergy(energy));
    }

    @Test
    void ownTarget_invalidBenchIndex_throwsRuleViolation() {
        GameState state = state();

        assertThrows(RuleViolationException.class,
                () -> EffectHelpers.ownTarget(state.getPlayer1(), 1));
    }

    @Test
    void fossilSelfDiscard_nonFossil_sourceIsLeftInPlay() {
        GameState state = state();
        PokemonInPlay source = state.getPlayer1().getActivePokemon();
        AbilityContext ctx = new AbilityContext(state, "p1", source, null, null, new CoinFlipper(), e -> {});

        EffectHelpers.fossilSelfDiscard(ctx);

        assertSame(source, state.getPlayer1().getActivePokemon());
    }

    @Test
    void costAndRider_payCost_invokesCostConsumer() {
        boolean[] costPaid = {false};
        AttackEffect effect = EffectBuilders.costAndRider(ctx -> costPaid[0] = true, ctx -> {});

        effect.payCost(new AttackContext());

        assertTrue(costPaid[0]);
    }

    private GameState state() {
        GameState state = new GameState();
        state.setPlayer1(player("p1"));
        state.setPlayer2(player("p2"));
        return state;
    }

    private GameState.PlayerState player(String id) {
        GameState.PlayerState player = new GameState.PlayerState();
        player.setPlayerId(id);
        player.setActivePokemon(pip(id + "-active"));
        player.setBench(new ArrayList<>());
        player.setHand(new ArrayList<>());
        player.setDeck(new ArrayList<>());
        player.setDiscardPile(new ArrayList<>());
        player.setPrizeCards(new ArrayList<>());
        return player;
    }

    private PokemonInPlay pip(String id) {
        PokemonInPlay pip = new PokemonInPlay();
        pip.setCard(card(id));
        pip.setAttachedEnergies(new ArrayList<>());
        pip.setAttachedTools(new ArrayList<>());
        return pip;
    }

    private PokemonCard card(String id) {
        PokemonCard card = new PokemonCard();
        card.setId(id);
        card.setName(id);
        card.setHp(60);
        card.setStage(CardStage.BASIC);
        card.setAttacks(new ArrayList<>());
        card.setWeaknesses(new ArrayList<>());
        card.setResistances(new ArrayList<>());
        return card;
    }
}
