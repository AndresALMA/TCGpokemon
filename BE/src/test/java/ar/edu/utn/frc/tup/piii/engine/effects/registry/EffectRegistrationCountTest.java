package ar.edu.utn.frc.tup.piii.engine.effects.registry;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Baseline smoke test: asserts the total registration count across all 5 maps in
 * {@link EffectRegistry} never regresses during the module-extraction refactor.
 *
 * <p>EXPECTED_TOTAL was captured from a live {@code EffectRegistryFactory.build()} run
 * at the start of Phase 1 (2026-06-25), before any module extraction:
 * <ul>
 *   <li>attacks: 435</li>
 *   <li>trainers: 42</li>
 *   <li>abilities: 26</li>
 *   <li>passives: 54</li>
 *   <li>stadiumActions: 1</li>
 *   <li><b>total: 558</b></li>
 * </ul>
 */
class EffectRegistrationCountTest {

    /**
     * Baseline total captured 2026-06-25 before module extraction begins.
     * If this assertion fails after a refactor step, a registration was accidentally dropped or added.
     */
    private static final int EXPECTED_TOTAL = 558;

    @Test
    void buildRegistersExpectedTotalAcrossAllMaps() {
        EffectRegistry r = EffectRegistryFactory.build();
        int total = r.attackCount() + r.trainerCount() + r.abilityCount()
                  + r.passiveCount() + r.stadiumActionCount();
        assertThat(total)
                .as("Total effect registrations must equal the Phase-1 baseline of %d "
                        + "(attacks=%d, trainers=%d, abilities=%d, passives=%d, stadiumActions=%d)",
                        EXPECTED_TOTAL,
                        r.attackCount(), r.trainerCount(), r.abilityCount(),
                        r.passiveCount(), r.stadiumActionCount())
                .isEqualTo(EXPECTED_TOTAL);
    }
}
