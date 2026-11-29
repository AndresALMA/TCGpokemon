package ar.edu.utn.frc.tup.piii.engine.effects.registry;

/**
 * A single registration unit for card effects.
 * Each implementation registers one logical group of cards into the provided {@link EffectRegistry}.
 *
 * <p>All implementations are package-private and stateless. Order of registration is controlled
 * by {@link EffectRegistryFactory#build()}.
 */
interface CardEffectModule {
    void register(EffectRegistry registry);
}
