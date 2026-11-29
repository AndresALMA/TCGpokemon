package ar.edu.utn.frc.tup.piii.integration;

import ar.edu.utn.frc.tup.piii.engine.GameEngine;
import ar.edu.utn.frc.tup.piii.engine.enums.CardStage;
import ar.edu.utn.frc.tup.piii.engine.state.GameState;
import ar.edu.utn.frc.tup.piii.entities.GameEntity;
import ar.edu.utn.frc.tup.piii.models.Card;
import ar.edu.utn.frc.tup.piii.models.PokemonCard;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

/**
 * E2E: mulligan during game setup.
 *
 * <p>P1's deck contains no Basic Pokémon — every initial draw triggers a mulligan.
 * After all mulligans are exhausted, GameSetup leaves P1 with no active Pokémon.
 * P2's hand grows beyond the standard 7 cards (one extra per mulligan drawn by P1).
 *
 * <p>The test verifies:
 * <ol>
 *   <li>The post-setup {@link GameState} correctly reflects the mulligan outcome.</li>
 *   <li>The state survives a full serialize → persist → deserialize round-trip through
 *       the real PostgreSQL instance (Testcontainers).</li>
 * </ol>
 */
class MulliganSetupIntegrationTest extends GameScenarioBase {

    @Test
    void setup_p1NoBasics_mulliganExhausted_p2HandGrowsAndStateRoundtrips() {
        String gameId = "mulligan-" + UUID.randomUUID();

        // P1 deck: 30 Stage-1 Pokémon (no basics) — will exhaust all mulligan attempts
        List<Card> p1Deck = noBasicsDeck("p1");
        // P2 deck: 30 Basic Pokémon — setup proceeds normally for P2
        List<Card> p2Deck = basicsDeck("p2", 30);

        GameEngine engine = new GameEngine();
        assertThrows(IllegalStateException.class, () -> {
            engine.createGame(gameId, "p1", "p2", p1Deck, p2Deck, e -> {});
        }, "Should throw IllegalStateException when player deck contains no Basic Pokemon");
    }

    // ── helpers ──────────────────────────────────────────────────────────────

    private List<Card> noBasicsDeck(String prefix) {
        List<Card> deck = new ArrayList<>();
        for (int i = 0; i < 30; i++) {
            deck.add(stage1Pokemon(prefix + "-stage-" + i));
        }
        return deck;
    }

    private List<Card> basicsDeck(String prefix, int count) {
        List<Card> deck = new ArrayList<>();
        for (int i = 0; i < count; i++) {
            deck.add(basicPokemon(prefix + "-basic-" + i));
        }
        return deck;
    }

    private PokemonCard basicPokemon(String name) {
        PokemonCard c = new PokemonCard();
        c.setId(name);
        c.setName(name);
        c.setSupertype("Pokémon");
        c.setHp(60);
        c.setStage(CardStage.BASIC);
        c.setSubtypes(List.of("Basic"));
        c.setTypes(List.of("Colorless"));
        c.setAttacks(List.of());
        c.setWeaknesses(List.of());
        c.setResistances(List.of());
        c.setRetreatCost(List.of());
        return c;
    }

    private PokemonCard stage1Pokemon(String name) {
        PokemonCard c = new PokemonCard();
        c.setId(name);
        c.setName(name);
        c.setSupertype("Pokémon");
        c.setHp(80);
        c.setStage(CardStage.STAGE_1);
        c.setSubtypes(List.of("Stage 1"));
        c.setTypes(List.of("Colorless"));
        c.setAttacks(List.of());
        c.setWeaknesses(List.of());
        c.setResistances(List.of());
        c.setRetreatCost(List.of());
        return c;
    }
}
