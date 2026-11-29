package ar.edu.utn.frc.tup.piii.engine.effects.registry;

import ar.edu.utn.frc.tup.piii.engine.effects.AbilityStrategy;
import ar.edu.utn.frc.tup.piii.engine.effects.AttackEffect;
import ar.edu.utn.frc.tup.piii.engine.effects.PassiveEffect;
import ar.edu.utn.frc.tup.piii.engine.effects.StadiumActionStrategy;
import ar.edu.utn.frc.tup.piii.engine.effects.TrainerEffectStrategy;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.HashMap;
import java.util.Map;
import java.util.Optional;

/** Pure POJO registry — no Spring, no JPA. Keyed by cardId#attackName (attacks) or cardId (trainers/abilities). */
public final class EffectRegistry {

    private static final Logger log = LoggerFactory.getLogger(EffectRegistry.class);

    private final Map<String, AttackEffect> attacks = new HashMap<>();
    private final Map<String, TrainerEffectStrategy> trainers = new HashMap<>();
    private final Map<String, AbilityStrategy> abilities = new HashMap<>();
    private final Map<String, PassiveEffect> passives = new HashMap<>();
    /** G31: player-activated Stadium effects, keyed by the Stadium trainer card id. */
    private final Map<String, StadiumActionStrategy> stadiumActions = new HashMap<>();

    static String attackKey(String cardId, String attackName) {
        return cardId + "#" + attackName;
    }

    public void registerAttack(String cardId, String attackName, AttackEffect effect) {
        attacks.put(attackKey(cardId, attackName), effect);
    }

    public void registerTrainer(String cardId, TrainerEffectStrategy effect) {
        trainers.put(cardId, effect);
    }

    public void registerAbility(String cardId, AbilityStrategy effect) {
        abilities.put(cardId, effect);
    }

    public void registerPassive(String cardId, PassiveEffect effect) {
        passives.put(cardId, effect);
    }

    public void registerStadiumAction(String cardId, StadiumActionStrategy effect) {
        stadiumActions.put(cardId, effect);
    }

    public Optional<AttackEffect> forAttack(String cardId, String attackName) {
        String key = attackKey(cardId, attackName);
        AttackEffect effect = attacks.get(key);
        if (effect == null) {
            log.debug("No attack effect registered for key '{}'", key);
        }
        return Optional.ofNullable(effect);
    }

    public Optional<TrainerEffectStrategy> forTrainer(String cardId) {
        TrainerEffectStrategy effect = trainers.get(cardId);
        if (effect == null) {
            log.debug("No trainer effect registered for cardId '{}'", cardId);
        }
        return Optional.ofNullable(effect);
    }

    public Optional<AbilityStrategy> forAbility(String cardId) {
        AbilityStrategy effect = abilities.get(cardId);
        if (effect == null) {
            log.debug("No ability effect registered for cardId '{}'", cardId);
        }
        return Optional.ofNullable(effect);
    }

    public Optional<PassiveEffect> forPassive(String cardId) {
        return Optional.ofNullable(passives.get(cardId));
    }

    public Optional<StadiumActionStrategy> forStadiumAction(String cardId) {
        StadiumActionStrategy effect = stadiumActions.get(cardId);
        if (effect == null) {
            log.debug("No stadium action registered for cardId '{}'", cardId);
        }
        return Optional.ofNullable(effect);
    }

    // ── Package-private size accessors for smoke-test use only ───────────────

    int attackCount()       { return attacks.size(); }
    int trainerCount()      { return trainers.size(); }
    int abilityCount()      { return abilities.size(); }
    int passiveCount()      { return passives.size(); }
    int stadiumActionCount(){ return stadiumActions.size(); }
}
