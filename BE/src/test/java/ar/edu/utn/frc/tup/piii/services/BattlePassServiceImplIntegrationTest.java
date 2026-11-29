package ar.edu.utn.frc.tup.piii.services;

import ar.edu.utn.frc.tup.piii.dtos.battlepass.BattlePassStateResponse;
import ar.edu.utn.frc.tup.piii.entities.BattlePassProgressEntity;
import ar.edu.utn.frc.tup.piii.entities.PlayerEntity;
import ar.edu.utn.frc.tup.piii.repositories.BattlePassProgressRepository;
import ar.edu.utn.frc.tup.piii.repositories.BattlePassQuestRepository;
import ar.edu.utn.frc.tup.piii.repositories.PlayerRepository;
import ar.edu.utn.frc.tup.piii.support.AbstractPostgresIntegrationTest;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

import java.time.Instant;
import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * Reproduces the production 409 ({@code battle_pass_quests_progress_id_quest_code_key}
 * unique violation) reported against {@code GET /battle-pass/{playerId}} once a player's
 * {@code dailyResetAt} is in the past: {@code resetDailyQuests} deletes the old quest rows
 * via a derived {@code deleteByProgress}, which Hibernate defers, then immediately re-inserts
 * quests with the same {@code quest_code}. Needs a real Postgres + Hibernate flush to surface,
 * so it can't be caught by the Mockito-based {@code BattlePassServiceImplTest}.
 *
 * <p>Skipped automatically when Docker is not running (via {@link DockerAvailableCondition}).
 */
@SpringBootTest(properties = {
        "spring.jpa.hibernate.ddl-auto=none",
        "spring.flyway.enabled=true",
        "pokemon.tcg.sync.enabled=false"
})
class BattlePassServiceImplIntegrationTest extends AbstractPostgresIntegrationTest {

    @Autowired
    BattlePassService battlePassService;

    @Autowired
    PlayerRepository playerRepository;

    @Autowired
    BattlePassProgressRepository progressRepository;

    @Autowired
    BattlePassQuestRepository questRepository;

    @Test
    void getState_dailyResetAtInThePast_resetsQuestsWithoutUniqueConstraintViolation() {
        PlayerEntity player = playerRepository.save(
                new PlayerEntity(null, "Misty-bp-test", "misty-bp-test@pokemon.com", LocalDateTime.now()));

        Instant now = Instant.now();
        BattlePassProgressEntity progress = new BattlePassProgressEntity();
        progress.setPlayer(player);
        progress.setSeasonId("season-existing");
        progress.setLevel(1);
        progress.setXp(0);
        progress.setEndsAt(now.plus(30, ChronoUnit.DAYS));
        // Already past: forces ensureProgress() into resetDailyQuests() on the very first call.
        progress.setDailyResetAt(now.minus(1, ChronoUnit.HOURS));
        progress.setUpdatedAt(now);
        progressRepository.save(progress);

        // First call creates the initial (now-stale) daily quests for this progress row.
        battlePassService.getState(player.getId());

        // Re-mark the reset window as past again so the second call re-triggers resetDailyQuests(),
        // which deletes and immediately re-inserts quest rows with the same quest_code values —
        // this is exactly what raised the 409 in production.
        BattlePassProgressEntity reloaded = progressRepository.findByPlayerId(player.getId()).orElseThrow();
        reloaded.setDailyResetAt(Instant.now().minus(1, ChronoUnit.HOURS));
        progressRepository.save(reloaded);
        progressRepository.flush();

        BattlePassStateResponse state = assertDoesNotThrow(() -> battlePassService.getState(player.getId()));

        BattlePassProgressEntity finalProgress = progressRepository.findByPlayerId(player.getId()).orElseThrow();
        assertEquals(3, questRepository.findByProgressOrderByIdAsc(finalProgress).size());
        assertEquals(state.quests().size(), questRepository.findByProgressOrderByIdAsc(finalProgress).size());
    }
}
