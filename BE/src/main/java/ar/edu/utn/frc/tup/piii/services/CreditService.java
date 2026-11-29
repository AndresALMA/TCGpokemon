package ar.edu.utn.frc.tup.piii.services;

public interface CreditService {
    int getBalance(Long playerId);

    int awardCredits(Long playerId, int amount);

    /**
     * Deducts {@code amount} credits from the player. Throws if the balance is insufficient.
     *
     * @return the player's remaining balance after the deduction
     */
    int spendCredits(Long playerId, int amount);

    /**
     * Applies {@code delta} to the player's credits without the insufficient-balance guard,
     * allowing the result to go negative. Used only to mirror a transaction that already
     * happened on the external site (pokemon.lmstores.com) — the TPI cannot veto it after
     * the fact, it can only reflect it (Canal E, ver docs/INTEGRACION_SITIO_EXTERNO_CONTRATO.md).
     *
     * @return the player's credit balance after applying the delta
     */
    int adjustCreditsUnchecked(Long playerId, int delta);
}
