package ar.edu.utn.frc.tup.piii.engine.actions;

import ar.edu.utn.frc.tup.piii.engine.effects.AbilityStrategy;

/**
 * Marker interface for AbilityStrategy implementations that target cards in the discard pile
 * (G20 — bw10-102 Propagation / Exeggcute). Promoted from a nested interface in
 * ActionDispatcher to enable use in UseAbilityCommand without a circular dependency.
 */
public interface DiscardAbilityMarker extends AbilityStrategy {}
