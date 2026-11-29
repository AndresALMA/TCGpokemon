package ar.edu.utn.frc.tup.piii.engine.attack.handlers;

import ar.edu.utn.frc.tup.piii.engine.attack.AttackContext;
import ar.edu.utn.frc.tup.piii.engine.attack.AttackHandler;
import ar.edu.utn.frc.tup.piii.engine.enums.ExclusiveStatusCondition;
import ar.edu.utn.frc.tup.piii.engine.events.DamageDealtEvent;
import ar.edu.utn.frc.tup.piii.engine.state.PokemonInPlay;
import ar.edu.utn.frc.tup.piii.models.PokemonCard;

import java.time.Instant;

public class ConfusionCheckHandler implements AttackHandler {

    @Override
    public boolean handle(AttackContext ctx) {
        if (ctx.getAttacker().getStatusConditions().getExclusiveCondition() != ExclusiveStatusCondition.CONFUSED) {
            return true;
        }
        if (ctx.getCoinFlipper().flip(ctx.getState())) {
            return true;
        }
        ctx.getAttacker().setDamageCounters(ctx.getAttacker().getDamageCounters() + 3);
        ctx.addEvent(new DamageDealtEvent(ctx.getState().getGameId(), ctx.getAttackingPlayerId(),
                ctx.getState().getTurn(), Instant.now(), cardId(ctx.getAttacker()), 30,
                ctx.getAttacker().getDamageCounters()));
        if (isKnockedOut(ctx.getAttacker())) {
            // Route through resolveKnockoutsSimultaneous (not resolveKnockout directly) so that,
            // in interactive games, the resulting CHOOSE_ACTIVE_PROMOTION decision actually gets
            // created — resolveKnockout alone only nulls the active and leaves the player stuck.
            ctx.getKnockoutResolver().resolveKnockoutsSimultaneous(ctx.getState(), ctx.getPub());
        }
        return false;
    }

    private boolean isKnockedOut(PokemonInPlay pip) {
        if (pip == null || !(pip.getCard() instanceof PokemonCard pokemon) || pokemon.getHp() == null) {
            return false;
        }
        return pip.getDamageCounters() * 10 >= pokemon.getHp();
    }

    private String cardId(PokemonInPlay pip) {
        return pip.getCard().getId() != null ? pip.getCard().getId() : pip.getCard().getName();
    }
}
