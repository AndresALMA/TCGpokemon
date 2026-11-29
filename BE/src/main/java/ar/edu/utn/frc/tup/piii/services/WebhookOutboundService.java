package ar.edu.utn.frc.tup.piii.services;

import ar.edu.utn.frc.tup.piii.dtos.battlepass.BattlePassCardRewardResponse;
import ar.edu.utn.frc.tup.piii.dtos.pets.AchievementDto;

import java.util.List;

public interface WebhookOutboundService {
    void notifyGameEnded(Long playerId, int coinsEarned, List<AchievementDto> achievements);

    /**
     * Notifies pokemon.lmstores.com that a booster pack was opened, sending the list of
     * cards obtained (Canal B). Skipped when the player is not linked to an external account.
     */
    void notifyPackOpened(Long playerId, List<BattlePassCardRewardResponse> cards);

    /**
     * Reports a fresh in-game registration to pokemon.lmstores.com so it can create or link
     * the counterpart account (Fase 2 — Canal "TPI -> sitio", ver
     * docs/INTEGRACION_SITIO_EXTERNO_CONTRATO.md). Skipped when the player already arrived
     * linked (registered from the site via {@code ?uid=}).
     */
    void syncNewPlayerAccount(Long playerId, String username, String email, int currentCoins);

    /**
     * Mirrors a coin deduction to the linked account's balance on pokemon.lmstores.com
     * (Canal D, ver docs/INTEGRACION_SITIO_EXTERNO_CONTRATO.md). Skipped when the player is
     * not linked to an external account.
     */
    void notifyCoinsSpent(Long playerId, int amount);
}
