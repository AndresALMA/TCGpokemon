package ar.edu.utn.frc.tup.piii.engine.effects.registry;

/**
 * Canonical damage and counter values sourced directly from official TCG card text.
 *
 * <p>All values are fixed by the printed card — they are NOT tunable game parameters.
 * If an official errata changes a value, update the constant AND the card's certification
 * test in the corresponding batch test class.
 */
final class DamageConstants {
    private DamageConstants() {}

    /** 10-damage unit — recoil, bench spread, "×N heads" multipliers. */
    static final int TEN     = 10;
    /** 20-damage unit — common base/bonus step (Muscle Band, Hard Charm, etc.). */
    static final int TWENTY  = 20;
    /** 30-damage unit — standard "×N heads" multiplier base (Pin Missile, Spike Cannon…). */
    static final int THIRTY  = 30;
    /** 40-damage unit — secondary bonus tier (Dynamic Punch, Tailspin Piledriver). */
    static final int FORTY   = 40;
    /** 50-damage unit — Rock Black per-head value. */
    static final int FIFTY   = 50;
    /** 60-damage unit — Super Potion heal amount; Wake-Up Slap condition bonus. */
    static final int SIXTY   = 60;
}
