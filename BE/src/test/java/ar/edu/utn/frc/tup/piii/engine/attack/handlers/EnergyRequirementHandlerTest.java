package ar.edu.utn.frc.tup.piii.engine.attack.handlers;

import ar.edu.utn.frc.tup.piii.engine.attack.AttackContext;
import ar.edu.utn.frc.tup.piii.engine.effects.registry.EffectRegistry;
import ar.edu.utn.frc.tup.piii.engine.energy.EnergyCostMatcher;
import ar.edu.utn.frc.tup.piii.engine.enums.CardStage;
import ar.edu.utn.frc.tup.piii.engine.state.GameState;
import ar.edu.utn.frc.tup.piii.engine.state.PokemonInPlay;
import ar.edu.utn.frc.tup.piii.models.Attack;
import ar.edu.utn.frc.tup.piii.models.PokemonCard;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

class EnergyRequirementHandlerTest {

    @Test
    void handle_defaultConstructorWithPresetAttack_returnsTrue() {
        AttackContext ctx = ctxWithState();
        ctx.setAttacker(pokemon("attacker"));
        ctx.setAttack(new Attack("Free Attack", "10", List.of(), ""));

        boolean result = new EnergyRequirementHandler().handle(ctx);

        assertTrue(result);
    }

    @Test
    void handle_missingAttackerAndAttack_hydratesFromState() {
        AttackContext ctx = ctxWithState();
        PokemonInPlay active = pokemon("active-card");
        Attack attack = new Attack("Hydrated Attack", "10", List.of(), "");
        ((PokemonCard) active.getCard()).setAttacks(new ArrayList<>(List.of(attack)));
        ctx.getState().getPlayer1().setActivePokemon(active);
        ctx.setAttackIndex(0);

        boolean result = new EnergyRequirementHandler(new EffectRegistry()).handle(ctx);

        assertTrue(result);
        assertSame(active, ctx.getAttacker());
        assertSame(attack, ctx.getAttack());
    }

    private AttackContext ctxWithState() {
        GameState state = new GameState();
        state.setPlayer1(player("p1"));
        state.setPlayer2(player("p2"));
        AttackContext ctx = new AttackContext();
        ctx.setState(state);
        ctx.setAttackingPlayerId("p1");
        ctx.setEnergyMatcher(new EnergyCostMatcher());
        return ctx;
    }

    private GameState.PlayerState player(String id) {
        GameState.PlayerState player = new GameState.PlayerState();
        player.setPlayerId(id);
        player.setActivePokemon(pokemon(id + "-active"));
        player.setBench(new ArrayList<>());
        player.setHand(new ArrayList<>());
        player.setDeck(new ArrayList<>());
        player.setDiscardPile(new ArrayList<>());
        player.setPrizeCards(new ArrayList<>());
        return player;
    }

    private PokemonInPlay pokemon(String id) {
        PokemonCard card = new PokemonCard();
        card.setId(id);
        card.setName(id);
        card.setHp(60);
        card.setStage(CardStage.BASIC);
        card.setAttacks(new ArrayList<>(List.of(new Attack("Tackle", "10", List.of(), ""))));
        card.setWeaknesses(new ArrayList<>());
        card.setResistances(new ArrayList<>());
        PokemonInPlay pip = new PokemonInPlay();
        pip.setCard(card);
        pip.setAttachedEnergies(new ArrayList<>());
        pip.setAttachedTools(new ArrayList<>());
        return pip;
    }
}
