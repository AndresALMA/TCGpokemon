package ar.edu.utn.frc.tup.piii.engine.effects;

/** Extension point for trainer card effects. */
public interface TrainerEffectStrategy {
    void apply(TrainerContext ctx);
}
